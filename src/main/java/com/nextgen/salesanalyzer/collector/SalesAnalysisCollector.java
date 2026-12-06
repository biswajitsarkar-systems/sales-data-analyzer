package com.nextgen.salesanalyzer.collector;

import com.nextgen.salesanalyzer.model.AnomalyTransaction;
import com.nextgen.salesanalyzer.model.CategorySalesSummary;
import com.nextgen.salesanalyzer.model.ParetoSummary;
import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.ProductSalesSummary;
import com.nextgen.salesanalyzer.model.SaleTransaction;
import com.nextgen.salesanalyzer.model.SalesAnalysisReport;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collector;

public final class SalesAnalysisCollector
        implements Collector<SaleTransaction, SalesAnalysisCollector.Accumulator, SalesAnalysisReport> {

    public static final BigDecimal DEFAULT_ANOMALY_Z_THRESHOLD = new BigDecimal("2.00");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal PARETO_THRESHOLD_PERCENT = new BigDecimal("80.00");
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private static final Comparator<SaleTransaction> HIGHEST_COMPARATOR = Comparator
            .comparing(SaleTransaction::totalAmount)
            .thenComparing(SaleTransaction::transactionId, Comparator.reverseOrder());

    private static final Comparator<SaleTransaction> LOWEST_COMPARATOR = Comparator
            .comparing(SaleTransaction::totalAmount)
            .thenComparing(SaleTransaction::transactionId);

    private static final Comparator<ProductSalesSummary> TOP_PRODUCT_COMPARATOR = Comparator
            .comparing(ProductSalesSummary::totalRevenue, Comparator.reverseOrder())
            .thenComparing(ProductSalesSummary::totalUnitsSold, Comparator.reverseOrder())
            .thenComparing(ProductSalesSummary::productName)
            .thenComparing(ProductSalesSummary::productId);

    private final int topProductsLimit;
    private final BigDecimal anomalyZThreshold;

    private SalesAnalysisCollector(int topProductsLimit, BigDecimal anomalyZThreshold) {
        if (topProductsLimit < 0) {
            throw new IllegalArgumentException("Top products limit must not be negative");
        }
        Objects.requireNonNull(anomalyZThreshold, "Anomaly Z-score threshold must not be null");
        if (anomalyZThreshold.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Anomaly Z-score threshold must be greater than zero");
        }
        this.topProductsLimit = topProductsLimit;
        this.anomalyZThreshold = anomalyZThreshold;
    }

    public static SalesAnalysisCollector of(int topProductsLimit) {
        return new SalesAnalysisCollector(topProductsLimit, DEFAULT_ANOMALY_Z_THRESHOLD);
    }

    public static SalesAnalysisCollector of(int topProductsLimit, BigDecimal anomalyZThreshold) {
        return new SalesAnalysisCollector(topProductsLimit, anomalyZThreshold);
    }

    @Override
    public Supplier<Accumulator> supplier() {
        return Accumulator::new;
    }

    @Override
    public BiConsumer<Accumulator, SaleTransaction> accumulator() {
        return Accumulator::add;
    }

    @Override
    public BinaryOperator<Accumulator> combiner() {
        return Accumulator::merge;
    }

    @Override
    public Function<Accumulator, SalesAnalysisReport> finisher() {
        return acc -> acc.toReport(topProductsLimit, anomalyZThreshold);
    }

    @Override
    public Set<Characteristics> characteristics() {
        return Set.of(Characteristics.UNORDERED);
    }

    public static final class Accumulator {

        private long count = 0;
        private BigDecimal totalSales = ZERO;
        private SaleTransaction highest;
        private SaleTransaction lowest;
        private final Map<String, ProductAccumulator> productStats = new HashMap<>();
        private final Map<ProductCategory, CategoryAccumulator> categoryStats = new EnumMap<>(ProductCategory.class);
        private final List<SaleTransaction> transactions = new ArrayList<>();

        void add(SaleTransaction tx) {
            Objects.requireNonNull(tx, "Sale transaction must not be null");
            BigDecimal amount = tx.totalAmount();

            count++;
            totalSales = totalSales.add(amount);
            transactions.add(tx);

            if (highest == null || HIGHEST_COMPARATOR.compare(tx, highest) > 0) {
                highest = tx;
            }
            if (lowest == null || LOWEST_COMPARATOR.compare(tx, lowest) < 0) {
                lowest = tx;
            }

            productStats.computeIfAbsent(tx.productId(), id -> new ProductAccumulator(tx))
                    .add(tx, amount);

            categoryStats.computeIfAbsent(tx.category(), CategoryAccumulator::new)
                    .add(tx.quantity(), amount);
        }

        Accumulator merge(Accumulator other) {
            if (other.count == 0) {
                return this;
            }
            if (this.count == 0) {
                return other;
            }

            this.count += other.count;
            this.totalSales = this.totalSales.add(other.totalSales);
            this.transactions.addAll(other.transactions);

            if (HIGHEST_COMPARATOR.compare(other.highest, this.highest) > 0) {
                this.highest = other.highest;
            }
            if (LOWEST_COMPARATOR.compare(other.lowest, this.lowest) < 0) {
                this.lowest = other.lowest;
            }

            for (Map.Entry<String, ProductAccumulator> entry : other.productStats.entrySet()) {
                this.productStats.merge(entry.getKey(), entry.getValue(), ProductAccumulator::merge);
            }

            for (Map.Entry<ProductCategory, CategoryAccumulator> entry : other.categoryStats.entrySet()) {
                this.categoryStats.merge(entry.getKey(), entry.getValue(), CategoryAccumulator::merge);
            }

            return this;
        }

        SalesAnalysisReport toReport(int topProductsLimit, BigDecimal anomalyZThreshold) {
            if (count == 0) {
                return new SalesAnalysisReport(
                        0,
                        ZERO,
                        ZERO,
                        ZERO,
                        Optional.empty(),
                        Optional.empty(),
                        List.of(),
                        Map.of(),
                        ParetoSummary.empty(),
                        List.of()
                );
            }

            BigDecimal scaledTotal = totalSales.setScale(2, RoundingMode.HALF_UP);
            BigDecimal average = scaledTotal.divide(BigDecimal.valueOf(count), 2, RoundingMode.HALF_UP);
            BigDecimal exactMean = scaledTotal.divide(BigDecimal.valueOf(count), 8, RoundingMode.HALF_UP);

            double sumSquaredDiffs = 0.0;
            for (SaleTransaction tx : transactions) {
                double diff = tx.totalAmount().subtract(exactMean).doubleValue();
                sumSquaredDiffs += diff * diff;
            }
            double stdDevDouble = Math.sqrt(sumSquaredDiffs / count);
            BigDecimal stdDev = BigDecimal.valueOf(stdDevDouble).setScale(2, RoundingMode.HALF_UP);

            List<ProductSalesSummary> allProductsSorted = productStats.values().stream()
                    .map(ProductAccumulator::toSummary)
                    .sorted(TOP_PRODUCT_COMPARATOR)
                    .toList();

            List<ProductSalesSummary> topProducts = topProductsLimit == 0
                    ? List.of()
                    : allProductsSorted.stream().limit(topProductsLimit).toList();

            Map<ProductCategory, CategorySalesSummary> categoryWise = categoryStats.values().stream()
                    .map(catAcc -> catAcc.toSummary(scaledTotal))
                    .sorted(Comparator
                            .comparing(CategorySalesSummary::totalRevenue, Comparator.reverseOrder())
                            .thenComparing(summary -> summary.category().name()))
                    .collect(LinkedHashMap::new,
                            (map, summary) -> map.put(summary.category(), summary),
                            Map::putAll);

            ParetoSummary pareto = buildParetoSummary(allProductsSorted, scaledTotal);
            List<AnomalyTransaction> anomalies = detectAnomalies(exactMean, stdDevDouble, anomalyZThreshold);

            return new SalesAnalysisReport(
                    count,
                    scaledTotal,
                    average,
                    stdDev,
                    Optional.ofNullable(highest),
                    Optional.ofNullable(lowest),
                    topProducts,
                    Collections.unmodifiableMap(categoryWise),
                    pareto,
                    anomalies
            );
        }

        private ParetoSummary buildParetoSummary(List<ProductSalesSummary> sortedProducts, BigDecimal grandTotal) {
            if (sortedProducts.isEmpty() || grandTotal.compareTo(BigDecimal.ZERO) == 0) {
                return ParetoSummary.empty();
            }

            List<ProductSalesSummary> vitalFew = new ArrayList<>();
            BigDecimal cumulativeRevenue = ZERO;
            BigDecimal cumulativePercent = ZERO;

            for (ProductSalesSummary product : sortedProducts) {
                vitalFew.add(product);
                cumulativeRevenue = cumulativeRevenue.add(product.totalRevenue());
                cumulativePercent = cumulativeRevenue.multiply(HUNDRED)
                        .divide(grandTotal, 2, RoundingMode.HALF_UP);
                if (cumulativePercent.compareTo(PARETO_THRESHOLD_PERCENT) >= 0) {
                    break;
                }
            }

            BigDecimal vitalProductPercent = BigDecimal.valueOf(vitalFew.size())
                    .multiply(HUNDRED)
                    .divide(BigDecimal.valueOf(sortedProducts.size()), 2, RoundingMode.HALF_UP);

            return new ParetoSummary(
                    sortedProducts.size(),
                    vitalFew.size(),
                    vitalProductPercent,
                    cumulativeRevenue,
                    cumulativePercent,
                    vitalFew
            );
        }

        private List<AnomalyTransaction> detectAnomalies(
                BigDecimal exactMean,
                double stdDevDouble,
                BigDecimal threshold
        ) {
            if (count < 3 || stdDevDouble == 0.0) {
                return List.of();
            }

            double thresholdDouble = threshold.doubleValue();
            List<AnomalyTransaction> detected = new ArrayList<>();

            for (SaleTransaction tx : transactions) {
                double z = tx.totalAmount().subtract(exactMean).doubleValue() / stdDevDouble;
                if (Math.abs(z) >= thresholdDouble) {
                    String direction = z > 0 ? "HIGH_OUTLIER" : "LOW_OUTLIER";
                    detected.add(new AnomalyTransaction(
                            tx,
                            BigDecimal.valueOf(z).setScale(2, RoundingMode.HALF_UP),
                            direction
                    ));
                }
            }

            detected.sort(Comparator
                    .comparing((AnomalyTransaction a) -> a.zScore().abs(), Comparator.reverseOrder())
                    .thenComparing(a -> a.transaction().transactionId()));

            return Collections.unmodifiableList(detected);
        }
    }

    private static final class ProductAccumulator {
        private final String productId;
        private String productName;
        private ProductCategory category;
        private String earliestTransactionId;
        private int totalUnits = 0;
        private long transactionCount = 0;
        private BigDecimal totalRevenue = ZERO;

        private ProductAccumulator(SaleTransaction initial) {
            this.productId = initial.productId();
            this.productName = initial.productName();
            this.category = initial.category();
            this.earliestTransactionId = initial.transactionId();
        }

        private void add(SaleTransaction tx, BigDecimal amount) {
            if (tx.transactionId().compareTo(this.earliestTransactionId) < 0) {
                this.earliestTransactionId = tx.transactionId();
                this.productName = tx.productName();
                this.category = tx.category();
            }
            this.totalUnits += tx.quantity();
            this.transactionCount++;
            this.totalRevenue = this.totalRevenue.add(amount);
        }

        private ProductAccumulator merge(ProductAccumulator other) {
            if (other.earliestTransactionId.compareTo(this.earliestTransactionId) < 0) {
                this.earliestTransactionId = other.earliestTransactionId;
                this.productName = other.productName;
                this.category = other.category;
            }
            this.totalUnits += other.totalUnits;
            this.transactionCount += other.transactionCount;
            this.totalRevenue = this.totalRevenue.add(other.totalRevenue);
            return this;
        }

        private ProductSalesSummary toSummary() {
            return new ProductSalesSummary(
                    productId,
                    productName,
                    category,
                    totalUnits,
                    transactionCount,
                    totalRevenue
            );
        }
    }

    private static final class CategoryAccumulator {
        private final ProductCategory category;
        private long transactionCount = 0;
        private int totalUnits = 0;
        private BigDecimal totalRevenue = ZERO;

        private CategoryAccumulator(ProductCategory category) {
            this.category = category;
        }

        private void add(int units, BigDecimal amount) {
            this.transactionCount++;
            this.totalUnits += units;
            this.totalRevenue = this.totalRevenue.add(amount);
        }

        private CategoryAccumulator merge(CategoryAccumulator other) {
            this.transactionCount += other.transactionCount;
            this.totalUnits += other.totalUnits;
            this.totalRevenue = this.totalRevenue.add(other.totalRevenue);
            return this;
        }

        private CategorySalesSummary toSummary(BigDecimal grandTotal) {
            BigDecimal average = transactionCount == 0
                    ? ZERO
                    : totalRevenue.divide(BigDecimal.valueOf(transactionCount), 2, RoundingMode.HALF_UP);
            BigDecimal sharePercent = grandTotal.compareTo(BigDecimal.ZERO) == 0
                    ? ZERO
                    : totalRevenue.multiply(HUNDRED).divide(grandTotal, 2, RoundingMode.HALF_UP);
            return new CategorySalesSummary(
                    category,
                    transactionCount,
                    totalUnits,
                    totalRevenue,
                    average,
                    sharePercent
            );
        }
    }
}