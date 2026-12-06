package com.nextgen.salesanalyzer.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;

public record ParetoSummary(
        int totalUniqueProducts,
        int vitalFewProductCount,
        BigDecimal vitalFewProductPercent,
        BigDecimal vitalFewRevenue,
        BigDecimal vitalFewRevenuePercent,
        List<ProductSalesSummary> vitalFewProducts
) {
    public ParetoSummary {
        if (totalUniqueProducts < 0) {
            throw new IllegalArgumentException("Total unique products must not be negative");
        }
        if (vitalFewProductCount < 0) {
            throw new IllegalArgumentException("Vital few product count must not be negative");
        }
        Objects.requireNonNull(vitalFewProductPercent, "Vital few product percent must not be null");
        Objects.requireNonNull(vitalFewRevenue, "Vital few revenue must not be null");
        Objects.requireNonNull(vitalFewRevenuePercent, "Vital few revenue percent must not be null");
        Objects.requireNonNull(vitalFewProducts, "Vital few products must not be null");

        vitalFewProductPercent = vitalFewProductPercent.setScale(2, RoundingMode.HALF_UP);
        vitalFewRevenue = vitalFewRevenue.setScale(2, RoundingMode.HALF_UP);
        vitalFewRevenuePercent = vitalFewRevenuePercent.setScale(2, RoundingMode.HALF_UP);
        vitalFewProducts = List.copyOf(vitalFewProducts);
    }

    public static ParetoSummary empty() {
        BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return new ParetoSummary(0, 0, zero, zero, zero, List.of());
    }
}