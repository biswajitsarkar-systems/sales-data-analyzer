package com.nextgen.salesanalyzer.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record AnomalyTransaction(
        SaleTransaction transaction,
        BigDecimal zScore,
        String direction
) {
    public AnomalyTransaction {
        Objects.requireNonNull(transaction, "Transaction must not be null");
        Objects.requireNonNull(zScore, "Z-score must not be null");
        if (direction == null || direction.isBlank()) {
            throw new IllegalArgumentException("Direction must not be blank");
        }
        zScore = zScore.setScale(2, RoundingMode.HALF_UP);
        direction = direction.trim();
    }
}