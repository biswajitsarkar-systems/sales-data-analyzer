package com.nextgen.salesanalyzer.io;

import java.util.Objects;

public record RejectedRecord(
        long lineNumber,
        String rawLine,
        String reason
) {
    public RejectedRecord {
        if (lineNumber <= 0) {
            throw new IllegalArgumentException("Line number must be positive");
        }
        Objects.requireNonNull(rawLine, "Raw line must not be null");
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Rejection reason must not be blank");
        }
        reason = reason.trim();
    }
}