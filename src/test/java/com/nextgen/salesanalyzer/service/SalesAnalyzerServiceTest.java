package com.nextgen.salesanalyzer.service;

import com.nextgen.salesanalyzer.model.CategorySalesSummary;
import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.ProductSalesSummary;
import com.nextgen.salesanalyzer.model.SaleTransaction;
import com.nextgen.salesanalyzer.model.SalesAnalysisReport;
import com.nextgen.salesanalyzer.repository.InMemoryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SalesAnalyzerServiceTest {

    private InMemoryRepository<SaleTransaction, String> repository;
    private SalesAnalyzerService analyzer;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        repository = new InMemoryRepository<>(SaleTransaction::transactionId);
        analyzer = new SalesAnalyzerService(repository);
        today = LocalDate.now();
    }

    @Test
    void allAnalyticsMethods_computeAccurateMetricsOnPopulatedDataset() {
        seedStandardDataset();

        assertEquals(new BigDecimal("105000.00"), analyzer.calculateTotalSales());
        assertEquals(new BigDecimal("26250.00"), analyzer.calculateAverageSales());
        // Tie between TXN-1 and TXN-3 (both 50000.00) resolves deterministically to TXN-1
        assertEquals("TXN-1", analyzer.findHighestTransaction().orElseThrow().transactionId());
        assertEquals("TXN-4", analyzer.findLowestTransaction().orElseThrow().transactionId());

        List<ProductSalesSummary> topTwo = analyzer.getTopProducts(2);
        assertEquals(2, topTwo.size());
        assertEquals("P-1", topTwo.get(0).productId());
        assertEquals(2, topTwo.get(0).totalUnitsSold());
        assertEquals(new BigDecimal("100000.00"), topTwo.get(0).totalRevenue());
        assertEquals("P-2", topTwo.get(1).productId());

        Map<ProductCategory, CategorySalesSummary> categorySales = analyzer.getCategoryWiseSales();
        assertEquals(List.of(ProductCategory.ELECTRONICS, ProductCategory.BOOKS),
                List.copyOf(categorySales.keySet()));
        assertEquals(new BigDecimal("103000.00"),
                categorySales.get(ProductCategory.ELECTRONICS).totalRevenue());
        assertEquals(new BigDecimal("34333.33"),
                categorySales.get(ProductCategory.ELECTRONICS).averageSaleAmount());
        assertEquals(new BigDecimal("98.10"),
                categorySales.get(ProductCategory.ELECTRONICS).revenueSharePercent());
        assertEquals(new BigDecimal("1.90"),
                categorySales.get(ProductCategory.BOOKS).revenueSharePercent());
    }

    @Test
    void emptyRepository_returnsSafeDefaultsWithoutExceptions() {
        assertEquals(new BigDecimal("0.00"), analyzer.calculateTotalSales());
        assertEquals(new BigDecimal("0.00"), analyzer.calculateAverageSales());
        assertTrue(analyzer.findHighestTransaction().isEmpty());
        assertTrue(analyzer.findLowestTransaction().isEmpty());
        assertTrue(analyzer.getTopProducts(5).isEmpty());
        assertTrue(analyzer.getCategoryWiseSales().isEmpty());

        SalesAnalysisReport report = analyzer.generateReport(5);
        assertEquals(0, report.totalTransactions());
        assertEquals(new BigDecimal("0.00"), report.totalSales());
    }

    @Test
    void filterSortAndExtractMethods_workWithLambdasAndRelativeDates() {
        seedStandardDataset();

        List<SaleTransaction> books = analyzer.findTransactionsByCategory(ProductCategory.BOOKS);
        assertEquals(1, books.size());
        assertEquals("TXN-4", books.get(0).transactionId());

        List<SaleTransaction> highValue = analyzer.findTransactionsWithMinAmount(new BigDecimal("10000.00"));
        assertEquals(2, highValue.size());

        List<SaleTransaction> lastFiveDays =
                analyzer.findTransactionsInDateRange(today.minusDays(5), today);
        assertEquals(3, lastFiveDays.size());

        List<SaleTransaction> sortedAsc = analyzer.sortTransactions(
                Comparator.comparing(SaleTransaction::totalAmount)
                        .thenComparing(SaleTransaction::transactionId)
        );
        assertEquals("TXN-4", sortedAsc.get(0).transactionId());
        assertEquals("TXN-2", sortedAsc.get(1).transactionId());

        List<String> productNames = analyzer.extractMetrics(SaleTransaction::productName);
        assertEquals(4, productNames.size());
    }

    @Test
    void generateReportParallel_matchesSequentialReportExactly() {
        seedStandardDataset();

        SalesAnalysisReport sequential = analyzer.generateReport(3);
        SalesAnalysisReport parallel = analyzer.generateReportParallel(3);

        assertEquals(sequential, parallel);
    }

    @Test
    void serviceAndCollector_produceIdenticalResultsEvenWithConflictingProductNames() {
        // Insert TXN-20 before TXN-10 with different product names for the same productId (P-1)
        repository.saveAll(List.of(
                new SaleTransaction("TXN-20", "P-1", "Monitor Legacy Name", ProductCategory.ELECTRONICS,
                        2, new BigDecimal("20000.00"), today.minusDays(1)),
                new SaleTransaction("TXN-10", "P-1", "Monitor Canonical Name", ProductCategory.ELECTRONICS,
                        1, new BigDecimal("20000.00"), today.minusDays(2)),
                new SaleTransaction("TXN-15", "P-2", "Keyboard", ProductCategory.ELECTRONICS,
                        4, new BigDecimal("2500.00"), today.minusDays(3)),
                new SaleTransaction("TXN-05", "P-3", "Clean Code", ProductCategory.BOOKS,
                        2, new BigDecimal("1000.00"), today.minusDays(4))
        ));

        SalesAnalysisReport report = analyzer.generateReport(5);

        assertEquals(analyzer.calculateTotalSales(), report.totalSales());
        assertEquals(analyzer.calculateAverageSales(), report.averageSales());
        assertEquals(analyzer.findHighestTransaction(), report.highestTransaction());
        assertEquals(analyzer.findLowestTransaction(), report.lowestTransaction());
        assertEquals(analyzer.getTopProducts(5), report.topProducts());
        assertEquals(analyzer.getCategoryWiseSales(), report.categoryWiseSales());
        assertEquals(
                List.copyOf(analyzer.getCategoryWiseSales().keySet()),
                List.copyOf(report.categoryWiseSales().keySet())
        );

        // Both paths must pick canonical metadata from TXN-10 (smallest transactionId)
        assertEquals("Monitor Canonical Name", analyzer.getTopProducts(5).get(0).productName());
        assertEquals("Monitor Canonical Name", report.topProducts().get(0).productName());
    }

    @Test
    void invalidInputs_throwMeaningfulExceptions() {
        assertThrows(NullPointerException.class, () -> new SalesAnalyzerService(null));
        assertThrows(IllegalArgumentException.class, () -> analyzer.getTopProducts(-1));
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.findTransactionsWithMinAmount(new BigDecimal("-1.00")));
        assertThrows(IllegalArgumentException.class,
                () -> analyzer.findTransactionsInDateRange(today, today.minusDays(2)));
        assertThrows(IllegalArgumentException.class,
                () -> new SaleTransaction(" ", "P-1", "Item", ProductCategory.BOOKS,
                        1, new BigDecimal("10.00"), today));
        assertThrows(IllegalArgumentException.class,
                () -> new SaleTransaction("TXN-1", "P-1", "Item", ProductCategory.BOOKS,
                        0, new BigDecimal("10.00"), today));
        assertThrows(IllegalArgumentException.class,
                () -> new SaleTransaction("TXN-1", "P-1", "Item", ProductCategory.BOOKS,
                        1, new BigDecimal("-5.00"), today));
    }

    private void seedStandardDataset() {
        repository.saveAll(List.of(
                new SaleTransaction("TXN-1", "P-1", "Laptop", ProductCategory.ELECTRONICS,
                        1, new BigDecimal("50000.00"), today.minusDays(1)),
                new SaleTransaction("TXN-2", "P-2", "Mouse", ProductCategory.ELECTRONICS,
                        2, new BigDecimal("1500.00"), today.minusDays(2)),
                new SaleTransaction("TXN-3", "P-1", "Laptop", ProductCategory.ELECTRONICS,
                        1, new BigDecimal("50000.00"), today.minusDays(3)),
                new SaleTransaction("TXN-4", "P-3", "Clean Code", ProductCategory.BOOKS,
                        2, new BigDecimal("1000.00"), today.minusDays(10))
        ));
    }
}