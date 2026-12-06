package com.nextgen.salesanalyzer.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record CategorySalesSummary(
        ProductCategory category,
        long transactionCount,
        int totalUnitsSold,
        BigDecimal totalRevenue,
        BigDecimal averageSaleAmount,
        BigDecimal revenueSharePercent
) {
    public CategorySalesSummary {
        Objects.requireNonNull(category, "Category must not be null");
        if (transactionCount < 0) {
            throw new IllegalArgumentException("Transaction count must not be negative");
        }
        if (totalUnitsSold < 0) {
            throw new IllegalArgumentException("Total units sold must not be negative");
        }
        Objects.requireNonNull(totalRevenue, "Total revenue must not be null");
        Objects.requireNonNull(averageSaleAmount, "Average sale amount must not be null");
        Objects.requireNonNull(revenueSharePercent, "Revenue share percent must not be null");

        totalRevenue = totalRevenue.setScale(2, RoundingMode.HALF_UP);
        averageSaleAmount = averageSaleAmount.setScale(2, RoundingMode.HALF_UP);
        revenueSharePercent = revenueSharePercent.setScale(2, RoundingMode.HALF_UP);
    }
}