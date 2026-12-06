package com.nextgen.salesanalyzer.io;

import com.nextgen.salesanalyzer.functional.RowParser;
import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.SaleTransaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

public class SaleTransactionCsvParser implements RowParser<SaleTransaction> {

    private static final int EXPECTED_COLUMNS = 7;

    @Override
    public SaleTransaction parse(String rawLine) {
        if (rawLine == null || rawLine.isBlank()) {
            throw new IllegalArgumentException("CSV row must not be blank");
        }

        String[] columns = rawLine.split(",", -1);
        if (columns.length != EXPECTED_COLUMNS) {
            throw new IllegalArgumentException(
                    "Expected " + EXPECTED_COLUMNS + " columns but found " + columns.length);
        }

        String transactionId = columns[0].trim();
        String productId = columns[1].trim();
        String productName = columns[2].trim();
        ProductCategory category = parseCategory(columns[3].trim());
        int quantity = parseQuantity(columns[4].trim());
        BigDecimal unitPrice = parseUnitPrice(columns[5].trim());
        LocalDate transactionDate = parseDate(columns[6].trim());

        return new SaleTransaction(
                transactionId,
                productId,
                productName,
                category,
                quantity,
                unitPrice,
                transactionDate
        );
    }

    private ProductCategory parseCategory(String rawCategory) {
        if (rawCategory.isEmpty()) {
            throw new IllegalArgumentException("Category must not be blank");
        }
        String normalized = rawCategory.toUpperCase().replace(' ', '_').replace('-', '_');
        try {
            return ProductCategory.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Unknown product category: '" + rawCategory + "'");
        }
    }

    private int parseQuantity(String rawQuantity) {
        try {
            return Integer.parseInt(rawQuantity);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid integer quantity: '" + rawQuantity + "'");
        }
    }

    private BigDecimal parseUnitPrice(String rawPrice) {
        try {
            return new BigDecimal(rawPrice);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Invalid decimal unit price: '" + rawPrice + "'");
        }
    }

    private LocalDate parseDate(String rawDate) {
        try {
            return LocalDate.parse(rawDate);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid date '" + rawDate + "' (expected YYYY-MM-DD)");
        }
    }
}