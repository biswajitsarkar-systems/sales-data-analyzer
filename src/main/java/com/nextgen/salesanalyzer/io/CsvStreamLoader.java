package com.nextgen.salesanalyzer.io;

import com.nextgen.salesanalyzer.functional.RowParser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;

public class CsvStreamLoader<T> {

    private final RowParser<T> rowParser;
    private final boolean hasHeader;

    public CsvStreamLoader(RowParser<T> rowParser) {
        this(rowParser, true);
    }

    public CsvStreamLoader(RowParser<T> rowParser, boolean hasHeader) {
        this.rowParser = Objects.requireNonNull(rowParser, "Row parser must not be null");
        this.hasHeader = hasHeader;
    }

    public LoadResult<T> load(Path csvPath) throws IOException {
        Objects.requireNonNull(csvPath, "CSV path must not be null");
        try (Stream<String> lines = Files.lines(csvPath, StandardCharsets.UTF_8)) {
            return loadFromStream(lines);
        }
    }

    public LoadResult<T> loadFromInputStream(InputStream inputStream) throws IOException {
        Objects.requireNonNull(inputStream, "Input stream must not be null");
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            return loadFromStream(reader.lines());
        }
    }

    public LoadResult<T> loadFromStream(Stream<String> lines) {
        Objects.requireNonNull(lines, "Lines stream must not be null");
        List<T> validRecords = new ArrayList<>();
        List<RejectedRecord> rejectedRecords = new ArrayList<>();
        AtomicLong lineCounter = new AtomicLong(0);

        lines.forEachOrdered(rawLine -> {
            long lineNumber = lineCounter.incrementAndGet();
            if (hasHeader && lineNumber == 1) {
                return;
            }
            if (rawLine == null || rawLine.isBlank()) {
                return;
            }
            try {
                T parsed = Objects.requireNonNull(rowParser.parse(rawLine), "Parsed record must not be null");
                validRecords.add(parsed);
            } catch (RuntimeException ex) {
                String reason = (ex.getMessage() == null || ex.getMessage().isBlank())
                        ? ex.getClass().getSimpleName()
                        : ex.getMessage();
                rejectedRecords.add(new RejectedRecord(lineNumber, rawLine, reason));
            }
        });

        return new LoadResult<>(validRecords, rejectedRecords);
    }
}