package com.nextgen.salesanalyzer.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record ProductSalesSummary(
        String productId,
        String productName,
        ProductCategory category,
        int totalUnitsSold,
        long transactionCount,
        BigDecimal totalRevenue
) {
    public ProductSalesSummary {
        if (productId == null || productId.isBlank()) {
            throw new IllegalArgumentException("Product ID must not be blank");
        }
        if (productName == null || productName.isBlank()) {
            throw new IllegalArgumentException("Product name must not be blank");
        }
        Objects.requireNonNull(category, "Category must not be null");
        if (totalUnitsSold < 0) {
            throw new IllegalArgumentException("Total units sold must not be negative");
        }
        if (transactionCount < 0) {
            throw new IllegalArgumentException("Transaction count must not be negative");
        }
        Objects.requireNonNull(totalRevenue, "Total revenue must not be null");
        if (totalRevenue.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Total revenue must not be negative");
        }
        totalRevenue = totalRevenue.setScale(2, RoundingMode.HALF_UP);
    }
}