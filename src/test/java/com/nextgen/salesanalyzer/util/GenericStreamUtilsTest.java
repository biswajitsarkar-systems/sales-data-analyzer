package com.nextgen.salesanalyzer.util;

import com.nextgen.salesanalyzer.functional.DataFilter;
import com.nextgen.salesanalyzer.functional.MetricExtractor;
import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GenericStreamUtilsTest {

    @Test
    void filter_supportsCompositeAndOrNegateFunctionalFilters() {
        List<Integer> numbers = List.of(1, 2, 3, 4, 5, 6, 7, 8);
        DataFilter<Integer> isEven = n -> n % 2 == 0;
        DataFilter<Integer> greaterThanFour = n -> n > 4;

        assertEquals(List.of(6, 8), GenericStreamUtils.filter(numbers, isEven.and(greaterThanFour)));
        assertEquals(List.of(2, 4, 5, 6, 7, 8), GenericStreamUtils.filter(numbers, isEven.or(greaterThanFour)));
        assertEquals(List.of(1, 3, 5, 7), GenericStreamUtils.filter(numbers, isEven.negate()));
    }

    @Test
    void map_andSort_transformAndOrderGenericCollections() {
        List<String> words = List.of("stream", "api", "generics");

        List<Integer> lengths = GenericStreamUtils.map(words, String::length);
        assertEquals(List.of(6, 3, 8), lengths);

        List<String> sortedByLength = GenericStreamUtils.sort(words, Comparator.comparingInt(String::length));
        assertEquals(List.of("api", "stream", "generics"), sortedByLength);
    }

    @Test
    void topN_handlesNormalZeroOverflowAndNegativeLimit() {
        List<Integer> scores = List.of(40, 95, 70, 88);

        assertEquals(List.of(95, 88), GenericStreamUtils.topN(scores, Comparator.reverseOrder(), 2));
        assertEquals(List.of(), GenericStreamUtils.topN(scores, Comparator.reverseOrder(), 0));
        assertEquals(List.of(95, 88, 70, 40), GenericStreamUtils.topN(scores, Comparator.reverseOrder(), 10));
        assertThrows(IllegalArgumentException.class,
                () -> GenericStreamUtils.topN(scores, Comparator.reverseOrder(), -1));
    }

    @Test
    void findMaxAndFindMin_handlePopulatedAndEmptyCollections() {
        List<Integer> values = List.of(12, 45, 7, 29);

        assertEquals(Optional.of(45), GenericStreamUtils.findMax(values, Comparator.naturalOrder()));
        assertEquals(Optional.of(7), GenericStreamUtils.findMin(values, Comparator.naturalOrder()));
        assertTrue(GenericStreamUtils.findMax(List.<Integer>of(), Comparator.naturalOrder()).isEmpty());
        assertTrue(GenericStreamUtils.findMin(List.<Integer>of(), Comparator.naturalOrder()).isEmpty());
    }

    @Test
    void groupBy_groupsElementsPreservingKeyEncounterOrder() {
        List<String> names = List.of("Alice", "Bob", "Arjun", "Bhavna");

        Map<Character, List<String>> grouped = GenericStreamUtils.groupBy(names, s -> s.charAt(0));
        assertEquals(List.of('A', 'B'), List.copyOf(grouped.keySet()));
        assertEquals(List.of("Alice", "Arjun"), grouped.get('A'));
        assertEquals(List.of("Bob", "Bhavna"), grouped.get('B'));
    }

    @Test
    void pecsWildcards_acceptSubtypeCollectionsAndSupertypeConsumers() {
        List<Integer> integers = List.of(10, 25, 40, 15);
        DataFilter<Number> atLeastTwenty = n -> n.doubleValue() >= 20.0;
        DataFilter<Integer> isEven = n -> n % 2 == 0;
        Comparator<Number> byDoubleValue = Comparator.comparingDouble(Number::doubleValue);
        MetricExtractor<Number, Double> halved = n -> n.doubleValue() / 2.0;

        assertEquals(List.of(40), GenericStreamUtils.filter(integers, isEven.and(atLeastTwenty)));
        assertEquals(List.of(10, 15, 25, 40), GenericStreamUtils.sort(integers, byDoubleValue));
        assertEquals(Optional.of(40), GenericStreamUtils.findMax(integers, byDoubleValue));

        List<Number> mapped = GenericStreamUtils.<Integer, Number>map(integers, halved);
        assertEquals(List.of(5.0, 12.5, 20.0, 7.5), mapped);
    }
}