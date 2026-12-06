package com.nextgen.salesanalyzer.functional;

@FunctionalInterface
public interface MetricExtractor<T, R> {
    R extract(T item);
}