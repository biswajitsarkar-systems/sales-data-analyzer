package com.nextgen.salesanalyzer.util;

import com.nextgen.salesanalyzer.functional.DataFilter;
import com.nextgen.salesanalyzer.functional.MetricExtractor;

import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public final class GenericStreamUtils {

    private GenericStreamUtils() {
        // Utility class - prevent instantiation
    }

    public static <T> List<T> filter(Collection<T> source, DataFilter<T> filter) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(filter, "Filter must not be null");
        return source.stream()
                .filter(filter::test)
                .collect(Collectors.toUnmodifiableList());
    }

    public static <T, R> List<R> map(Collection<T> source, MetricExtractor<T, R> extractor) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(extractor, "Extractor must not be null");
        return source.stream()
                .map(extractor::extract)
                .collect(Collectors.toUnmodifiableList());
    }

    public static <T> List<T> sort(Collection<T> source, Comparator<T> comparator) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(comparator, "Comparator must not be null");
        return source.stream()
                .sorted(comparator)
                .collect(Collectors.toUnmodifiableList());
    }

    public static <T> List<T> topN(Collection<T> source, Comparator<T> comparator, int limit) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(comparator, "Comparator must not be null");
        if (limit < 0) {
            throw new IllegalArgumentException("Limit must not be negative");
        }
        if (limit == 0) {
            return List.of();
        }
        return source.stream()
                .sorted(comparator)
                .limit(limit)
                .collect(Collectors.toUnmodifiableList());
    }

    public static <T> Optional<T> findMax(Collection<T> source, Comparator<T> comparator) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(comparator, "Comparator must not be null");
        return source.stream().max(comparator);
    }

    public static <T> Optional<T> findMin(Collection<T> source, Comparator<T> comparator) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(comparator, "Comparator must not be null");
        return source.stream().min(comparator);
    }

    public static <T, K> Map<K, List<T>> groupBy(Collection<T> source, MetricExtractor<T, K> keyExtractor) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(keyExtractor, "Key extractor must not be null");
        Map<K, List<T>> grouped = source.stream()
                .collect(Collectors.groupingBy(
                        keyExtractor::extract,
                        LinkedHashMap::new,
                        Collectors.toUnmodifiableList()
                ));
        return Collections.unmodifiableMap(grouped);
    }
}