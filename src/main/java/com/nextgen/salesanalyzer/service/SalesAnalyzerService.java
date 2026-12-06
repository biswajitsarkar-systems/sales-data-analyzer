package com.nextgen.salesanalyzer.service;

import com.nextgen.salesanalyzer.collector.SalesAnalysisCollector;
import com.nextgen.salesanalyzer.functional.DataFilter;
import com.nextgen.salesanalyzer.functional.MetricExtractor;
import com.nextgen.salesanalyzer.model.CategorySalesSummary;
import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.ProductSalesSummary;
import com.nextgen.salesanalyzer.model.SaleTransaction;
import com.nextgen.salesanalyzer.model.SalesAnalysisReport;
import com.nextgen.salesanalyzer.repository.DataRepository;
import com.nextgen.salesanalyzer.util.GenericStreamUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public class SalesAnalyzerService implements SalesAnalyzer {

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal ZERO_AMOUNT = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final DataRepository<SaleTransaction, String> repository;

    public SalesAnalyzerService(DataRepository<SaleTransaction, String> repository) {
        this.repository = Objects.requireNonNull(repository, "Repository must not be null");
    }

    @Override
    public BigDecimal calculateTotalSales() {
        return calculateTotalSales(repository.findAll());
    }

    @Override
    public BigDecimal calculateAverageSales() {
        return calculateAverageSales(repository.findAll());
    }

    @Override
    public Optional<SaleTransaction> findHighestTransaction() {
        Comparator<SaleTransaction> highestComparator = Comparator
                .comparing(SaleTransaction::totalAmount)
                .thenComparing(SaleTransaction::transactionId, Comparator.reverseOrder());
        return GenericStreamUtils.findMax(repository.findAll(), highestComparator);
    }

    @Override
    public Optional<SaleTransaction> findLowestTransaction() {
        Comparator<SaleTransaction> lowestComparator = Comparator
                .comparing(SaleTransaction::totalAmount)
                .thenComparing(SaleTransaction::transactionId);
        return GenericStreamUtils.findMin(repository.findAll(), lowestComparator);
    }

    @Override
    public List<ProductSalesSummary> getTopProducts(int limit) {
        if (limit < 0) {
            throw new IllegalArgumentException("Top products limit must not be negative");
        }
        List<SaleTransaction> transactions = repository.findAll();
        if (transactions.isEmpty() || limit == 0) {
            return List.of();
        }

        Map<String, List<SaleTransaction>> groupedByProduct =
                GenericStreamUtils.groupBy(transactions, SaleTransaction::productId);

        List<ProductSalesSummary> summaries = groupedByProduct.entrySet().stream()
                .map(entry -> buildProductSummary(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());

        Comparator<ProductSalesSummary> topProductComparator = Comparator
                .comparing(ProductSalesSummary::totalRevenue, Comparator.reverseOrder())
                .thenComparing(ProductSalesSummary::totalUnitsSold, Comparator.reverseOrder())
                .thenComparing(ProductSalesSummary::productName)
                .thenComparing(ProductSalesSummary::productId);

        return GenericStreamUtils.topN(summaries, topProductComparator, limit);
    }

    @Override
    public Map<ProductCategory, CategorySalesSummary> getCategoryWiseSales() {
        List<SaleTransaction> transactions = repository.findAll();
        if (transactions.isEmpty()) {
            return Map.of();
        }

        BigDecimal grandTotal = calculateTotalSales(transactions);
        Map<ProductCategory, List<SaleTransaction>> groupedByCategory =
                GenericStreamUtils.groupBy(transactions, SaleTransaction::category);

        Map<ProductCategory, CategorySalesSummary> sortedResult = groupedByCategory.entrySet().stream()
                .map(entry -> buildCategorySummary(entry.getKey(), entry.getValue(), grandTotal))
                .sorted(Comparator
                        .comparing(CategorySalesSummary::totalRevenue, Comparator.reverseOrder())
                        .thenComparing(summary -> summary.category().name()))
                .collect(Collectors.toMap(
                        CategorySalesSummary::category,
                        summary -> summary,
                        (existing, replacement) -> existing,
                        LinkedHashMap::new
                ));

        return Collections.unmodifiableMap(sortedResult);
    }

    @Override
    public List<SaleTransaction> filterTransactions(DataFilter<SaleTransaction> filter) {
        Objects.requireNonNull(filter, "Filter must not be null");
        return GenericStreamUtils.filter(repository.findAll(), filter);
    }

    @Override
    public List<SaleTransaction> sortTransactions(Comparator<SaleTransaction> comparator) {
        Objects.requireNonNull(comparator, "Comparator must not be null");
        return GenericStreamUtils.sort(repository.findAll(), comparator);
    }

    @Override
    public <R> List<R> extractMetrics(MetricExtractor<SaleTransaction, R> extractor) {
        Objects.requireNonNull(extractor, "Extractor must not be null");
        return GenericStreamUtils.map(repository.findAll(), extractor);
    }

    @Override
    public List<SaleTransaction> findTransactionsByCategory(ProductCategory category) {
        Objects.requireNonNull(category, "Category must not be null");
        return filterTransactions(tx -> tx.category() == category);
    }

    @Override
    public List<SaleTransaction> findTransactionsWithMinAmount(BigDecimal minAmount) {
        Objects.requireNonNull(minAmount, "Minimum amount must not be null");
        if (minAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Minimum amount must not be negative");
        }
        return filterTransactions(tx -> tx.totalAmount().compareTo(minAmount) >= 0);
    }

    @Override
    public List<SaleTransaction> findTransactionsInDateRange(LocalDate startDate, LocalDate endDate) {
        Objects.requireNonNull(startDate, "Start date must not be null");
        Objects.requireNonNull(endDate, "End date must not be null");
        if (startDate.isAfter(endDate)) {
            throw new IllegalArgumentException("Start date must not be after end date");
        }
        DataFilter<SaleTransaction> onOrAfterStart = tx -> !tx.transactionDate().isBefore(startDate);
        DataFilter<SaleTransaction> onOrBeforeEnd = tx -> !tx.transactionDate().isAfter(endDate);
        return filterTransactions(onOrAfterStart.and(onOrBeforeEnd));
    }

    @Override
    public SalesAnalysisReport generateReport(int topProductsLimit) {
        return repository.findAll().stream()
                .collect(SalesAnalysisCollector.of(topProductsLimit));
    }

    @Override
    public SalesAnalysisReport generateReportParallel(int topProductsLimit) {
        return repository.findAll().parallelStream()
                .collect(SalesAnalysisCollector.of(topProductsLimit));
    }

    private BigDecimal calculateTotalSales(List<SaleTransaction> transactions) {
        return GenericStreamUtils.map(transactions, SaleTransaction::totalAmount)
                .stream()
                .reduce(ZERO_AMOUNT, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal calculateAverageSales(List<SaleTransaction> transactions) {
        if (transactions.isEmpty()) {
            return ZERO_AMOUNT;
        }
        BigDecimal total = calculateTotalSales(transactions);
        return total.divide(BigDecimal.valueOf(transactions.size()), 2, RoundingMode.HALF_UP);
    }

    private ProductSalesSummary buildProductSummary(String productId, List<SaleTransaction> productTransactions) {
        SaleTransaction sample = productTransactions.get(0);
        int totalUnits = productTransactions.stream()
                .mapToInt(SaleTransaction::quantity)
                .sum();
        BigDecimal totalRevenue = calculateTotalSales(productTransactions);
        return new ProductSalesSummary(
                productId,
                sample.productName(),
                sample.category(),
                totalUnits,
                productTransactions.size(),
                totalRevenue
        );
    }

    private CategorySalesSummary buildCategorySummary(
            ProductCategory category,
            List<SaleTransaction> categoryTransactions,
            BigDecimal grandTotal
    ) {
        int totalUnits = categoryTransactions.stream()
                .mapToInt(SaleTransaction::quantity)
                .sum();
        BigDecimal totalRevenue = calculateTotalSales(categoryTransactions);
        BigDecimal averageSale = calculateAverageSales(categoryTransactions);
        BigDecimal sharePercent = grandTotal.compareTo(BigDecimal.ZERO) == 0
                ? ZERO_AMOUNT
                : totalRevenue.multiply(HUNDRED).divide(grandTotal, 2, RoundingMode.HALF_UP);
        return new CategorySalesSummary(
                category,
                categoryTransactions.size(),
                totalUnits,
                totalRevenue,
                averageSale,
                sharePercent
        );
    }
}