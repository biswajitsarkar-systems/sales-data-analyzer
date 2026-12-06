package com.nextgen.salesanalyzer.collector;

import com.nextgen.salesanalyzer.model.AnomalyTransaction;
import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.SaleTransaction;
import com.nextgen.salesanalyzer.model.SalesAnalysisReport;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SalesAnalysisCollectorTest {

    private final LocalDate today = LocalDate.now();

    @Test
    void collect_emptyStream_returnsZeroedEmptyReport() {
        SalesAnalysisReport report = Stream.<SaleTransaction>empty()
                .collect(SalesAnalysisCollector.of(5));

        assertEquals(0, report.totalTransactions());
        assertEquals(new BigDecimal("0.00"), report.totalSales());
        assertEquals(new BigDecimal("0.00"), report.averageSales());
        assertEquals(new BigDecimal("0.00"), report.standardDeviation());
        assertTrue(report.highestTransaction().isEmpty());
        assertTrue(report.lowestTransaction().isEmpty());
        assertTrue(report.topProducts().isEmpty());
        assertTrue(report.categoryWiseSales().isEmpty());
        assertEquals(0, report.paretoSummary().totalUniqueProducts());
        assertTrue(report.anomalies().isEmpty());
    }

    @Test
    void collect_singleTransaction_setsHighestLowestAndZeroStdDev() {
        SaleTransaction tx = new SaleTransaction(
                "TXN-1", "P-1", "Monitor", ProductCategory.ELECTRONICS,
                2, new BigDecimal("15000.00"), today.minusDays(1)
        );

        SalesAnalysisReport report = Stream.of(tx).collect(SalesAnalysisCollector.of(3));

        assertEquals(1, report.totalTransactions());
        assertEquals(new BigDecimal("30000.00"), report.totalSales());
        assertEquals(new BigDecimal("30000.00"), report.averageSales());
        assertEquals(new BigDecimal("0.00"), report.standardDeviation());
        assertEquals(tx, report.highestTransaction().orElseThrow());
        assertEquals(tx, report.lowestTransaction().orElseThrow());
        assertEquals(new BigDecimal("100.00"),
                report.categoryWiseSales().get(ProductCategory.ELECTRONICS).revenueSharePercent());
        assertEquals(1, report.paretoSummary().vitalFewProductCount());
        assertEquals(new BigDecimal("100.00"), report.paretoSummary().vitalFewRevenuePercent());
        assertTrue(report.anomalies().isEmpty());
    }

    @Test
    void collect_detectsHighOutlierWithExactZScore() {
        List<SaleTransaction> dataset = new ArrayList<>();
        for (int i = 1; i <= 9; i++) {
            dataset.add(new SaleTransaction(
                    "TXN-" + i, "P-1", "Standard Item", ProductCategory.BOOKS,
                    1, new BigDecimal("1000.00"), today.minusDays(i)
            ));
        }
        dataset.add(new SaleTransaction(
                "TXN-10", "P-2", "Enterprise Server", ProductCategory.ELECTRONICS,
                1, new BigDecimal("10000.00"), today
        ));

        SalesAnalysisReport report = dataset.stream().collect(SalesAnalysisCollector.of(5));

        assertEquals(new BigDecimal("1900.00"), report.averageSales());
        assertEquals(new BigDecimal("2700.00"), report.standardDeviation());
        assertEquals(1, report.anomalies().size());

        AnomalyTransaction anomaly = report.anomalies().get(0);
        assertEquals("TXN-10", anomaly.transaction().transactionId());
        assertEquals(new BigDecimal("3.00"), anomaly.zScore());
        assertEquals("HIGH_OUTLIER", anomaly.direction());
    }

    @Test
    void collect_detectsLowOutlierWithExactZScore() {
        List<SaleTransaction> dataset = new ArrayList<>();
        for (int i = 1; i <= 9; i++) {
            dataset.add(new SaleTransaction(
                    "TXN-" + i, "P-1", "Premium Item", ProductCategory.ELECTRONICS,
                    1, new BigDecimal("10000.00"), today.minusDays(i)
            ));
        }
        dataset.add(new SaleTransaction(
                "TXN-10", "P-2", "Clearance Cable", ProductCategory.ELECTRONICS,
                1, new BigDecimal("1000.00"), today
        ));

        SalesAnalysisReport report = dataset.stream().collect(SalesAnalysisCollector.of(5));

        assertEquals(1, report.anomalies().size());
        AnomalyTransaction anomaly = report.anomalies().get(0);
        assertEquals("TXN-10", anomaly.transaction().transactionId());
        assertEquals(new BigDecimal("-3.00"), anomaly.zScore());
        assertEquals("LOW_OUTLIER", anomaly.direction());
    }

    @Test
    void collect_allEqualAmounts_producesZeroStdDevAndNoAnomalies() {
        List<SaleTransaction> uniform = List.of(
                new SaleTransaction("TXN-1", "P-1", "Item A", ProductCategory.BOOKS, 1, new BigDecimal("500.00"), today),
                new SaleTransaction("TXN-2", "P-2", "Item B", ProductCategory.BOOKS, 1, new BigDecimal("500.00"), today),
                new SaleTransaction("TXN-3", "P-3", "Item C", ProductCategory.BOOKS, 1, new BigDecimal("500.00"), today)
        );

        SalesAnalysisReport report = uniform.stream().collect(SalesAnalysisCollector.of(3));

        assertEquals(new BigDecimal("0.00"), report.standardDeviation());
        assertTrue(report.anomalies().isEmpty());
        // Deterministic tie-breaking selects TXN-1 for both highest and lowest
        assertEquals("TXN-1", report.highestTransaction().orElseThrow().transactionId());
        assertEquals("TXN-1", report.lowestTransaction().orElseThrow().transactionId());
    }

    @Test
    void collect_sequentialAndParallelStreams_produceIdenticalReports() {
        ProductCategory[] categories = ProductCategory.values();
        List<SaleTransaction> largeDataset = new ArrayList<>();
        for (int i = 1; i <= 240; i++) {
            ProductCategory category = categories[i % categories.length];
            String productId = "P-" + (100 + (i % 15));
            String productName = "Product " + (i % 15);
            int quantity = (i % 4) + 1;
            BigDecimal unitPrice = BigDecimal.valueOf(500L + ((i % 10) * 750L));
            largeDataset.add(new SaleTransaction(
                    String.format("TXN-%04d", i),
                    productId,
                    productName,
                    category,
                    quantity,
                    unitPrice,
                    today.minusDays(i % 30)
            ));
        }

        SalesAnalysisReport sequential = largeDataset.stream()
                .collect(SalesAnalysisCollector.of(5));
        SalesAnalysisReport parallel = largeDataset.parallelStream()
                .collect(SalesAnalysisCollector.of(5));

        assertEquals(sequential, parallel);
        assertEquals(
                List.copyOf(sequential.categoryWiseSales().keySet()),
                List.copyOf(parallel.categoryWiseSales().keySet())
        );
    }

    @Test
    void factory_rejectsInvalidCollectorParameters() {
        assertThrows(IllegalArgumentException.class, () -> SalesAnalysisCollector.of(-1));
        assertThrows(NullPointerException.class, () -> SalesAnalysisCollector.of(5, null));
        assertThrows(IllegalArgumentException.class,
                () -> SalesAnalysisCollector.of(5, BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class,
                () -> SalesAnalysisCollector.of(5, new BigDecimal("-1.50")));
    }
}