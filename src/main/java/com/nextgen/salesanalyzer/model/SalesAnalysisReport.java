package com.nextgen.salesanalyzer.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public record SalesAnalysisReport(
        long totalTransactions,
        BigDecimal totalSales,
        BigDecimal averageSales,
        BigDecimal standardDeviation,
        Optional<SaleTransaction> highestTransaction,
        Optional<SaleTransaction> lowestTransaction,
        List<ProductSalesSummary> topProducts,
        Map<ProductCategory, CategorySalesSummary> categoryWiseSales,
        ParetoSummary paretoSummary,
        List<AnomalyTransaction> anomalies
) {
    public SalesAnalysisReport {
        if (totalTransactions < 0) {
            throw new IllegalArgumentException("Total transactions must not be negative");
        }
        Objects.requireNonNull(totalSales, "Total sales must not be null");
        Objects.requireNonNull(averageSales, "Average sales must not be null");
        Objects.requireNonNull(standardDeviation, "Standard deviation must not be null");
        Objects.requireNonNull(highestTransaction, "Highest transaction must not be null");
        Objects.requireNonNull(lowestTransaction, "Lowest transaction must not be null");
        Objects.requireNonNull(topProducts, "Top products list must not be null");
        Objects.requireNonNull(categoryWiseSales, "Category-wise sales map must not be null");
        Objects.requireNonNull(paretoSummary, "Pareto summary must not be null");
        Objects.requireNonNull(anomalies, "Anomalies list must not be null");

        totalSales = totalSales.setScale(2, RoundingMode.HALF_UP);
        averageSales = averageSales.setScale(2, RoundingMode.HALF_UP);
        standardDeviation = standardDeviation.setScale(2, RoundingMode.HALF_UP);
        topProducts = List.copyOf(topProducts);
        categoryWiseSales = Collections.unmodifiableMap(new LinkedHashMap<>(categoryWiseSales));
        anomalies = List.copyOf(anomalies);
    }
}