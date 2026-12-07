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
import java.util.function.Function;
import java.util.stream.Collectors;

public final class GenericStreamUtils {

    private GenericStreamUtils() {
        // Utility class - prevent instantiation
    }

    public static <T> List<T> filter(Collection<? extends T> source, DataFilter<? super T> filter) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(filter, "Filter must not be null");
        return source.stream()
                .map(Function.<T>identity())
                .filter(filter::test)
                .collect(Collectors.toUnmodifiableList());
    }

    public static <T, R> List<R> map(
            Collection<? extends T> source,
            MetricExtractor<? super T, ? extends R> extractor
    ) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(extractor, "Extractor must not be null");
        Function<T, R> mapper = extractor::extract;
        return source.stream()
                .map(Function.<T>identity())
                .map(mapper)
                .collect(Collectors.toUnmodifiableList());
    }

    public static <T> List<T> sort(Collection<? extends T> source, Comparator<? super T> comparator) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(comparator, "Comparator must not be null");
        return source.stream()
                .map(Function.<T>identity())
                .sorted(comparator)
                .collect(Collectors.toUnmodifiableList());
    }

    public static <T> List<T> topN(
            Collection<? extends T> source,
            Comparator<? super T> comparator,
            int limit
    ) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(comparator, "Comparator must not be null");
        if (limit < 0) {
            throw new IllegalArgumentException("Limit must not be negative");
        }
        if (limit == 0) {
            return List.of();
        }
        return source.stream()
                .map(Function.<T>identity())
                .sorted(comparator)
                .limit(limit)
                .collect(Collectors.toUnmodifiableList());
    }

    public static <T> Optional<T> findMax(Collection<? extends T> source, Comparator<? super T> comparator) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(comparator, "Comparator must not be null");
        return source.stream()
                .map(Function.<T>identity())
                .max(comparator);
    }

    public static <T> Optional<T> findMin(Collection<? extends T> source, Comparator<? super T> comparator) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(comparator, "Comparator must not be null");
        return source.stream()
                .map(Function.<T>identity())
                .min(comparator);
    }

    public static <T, K> Map<K, List<T>> groupBy(
            Collection<? extends T> source,
            MetricExtractor<? super T, ? extends K> keyExtractor
    ) {
        Objects.requireNonNull(source, "Source collection must not be null");
        Objects.requireNonNull(keyExtractor, "Key extractor must not be null");
        Function<T, K> classifier = keyExtractor::extract;
        Map<K, List<T>> grouped = source.stream()
                .map(Function.<T>identity())
                .collect(Collectors.groupingBy(
                        classifier,
                        LinkedHashMap::new,
                        Collectors.toUnmodifiableList()
                ));
        return Collections.unmodifiableMap(grouped);
    }
}