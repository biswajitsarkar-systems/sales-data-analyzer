package com.nextgen.salesanalyzer.io;

import java.util.List;
import java.util.Objects;

public record LoadResult<T>(
        List<T> validRecords,
        List<RejectedRecord> rejectedRecords
) {
    public LoadResult {
        Objects.requireNonNull(validRecords, "Valid records must not be null");
        Objects.requireNonNull(rejectedRecords, "Rejected records must not be null");
        validRecords = List.copyOf(validRecords);
        rejectedRecords = List.copyOf(rejectedRecords);
    }

    public int validCount() {
        return validRecords.size();
    }

    public int rejectedCount() {
        return rejectedRecords.size();
    }

    public int totalProcessed() {
        return validRecords.size() + rejectedRecords.size();
    }

    public boolean hasRejections() {
        return !rejectedRecords.isEmpty();
    }
}