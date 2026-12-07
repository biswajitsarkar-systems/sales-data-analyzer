package com.nextgen.salesanalyzer.functional;

import java.util.Objects;

@FunctionalInterface
public interface DataFilter<T> {

    boolean test(T item);

    default DataFilter<T> and(DataFilter<? super T> other) {
        Objects.requireNonNull(other, "Other filter must not be null");
        return item -> this.test(item) && other.test(item);
    }

    default DataFilter<T> or(DataFilter<? super T> other) {
        Objects.requireNonNull(other, "Other filter must not be null");
        return item -> this.test(item) || other.test(item);
    }

    default DataFilter<T> negate() {
        return item -> !this.test(item);
    }
}