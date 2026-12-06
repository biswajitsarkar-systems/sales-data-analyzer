package com.nextgen.salesanalyzer.functional;

@FunctionalInterface
public interface RowParser<T> {
    T parse(String rawLine);
}