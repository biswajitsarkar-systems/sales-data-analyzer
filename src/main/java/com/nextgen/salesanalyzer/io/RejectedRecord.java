package com.nextgen.salesanalyzer.io;

import java.util.Objects;

public record RejectedRecord(
        long lineNumber,
        String rawLine,
        String reason
) {
    public static final long UNKNOWN_LINE = -1L;

    public RejectedRecord {
        if (lineNumber != UNKNOWN_LINE && lineNumber <= 0) {
            throw new IllegalArgumentException("Line number must be positive or UNKNOWN_LINE (-1)");
        }
        Objects.requireNonNull(rawLine, "Raw line must not be null");
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Rejection reason must not be blank");
        }
        reason = reason.trim();
    }

    public boolean hasKnownLineNumber() {
        return lineNumber > 0;
    }

    public static RejectedRecord withoutLineNumber(String rawLine, String reason) {
        return new RejectedRecord(UNKNOWN_LINE, rawLine, reason);
    }
}