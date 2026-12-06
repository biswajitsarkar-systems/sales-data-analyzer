package com.nextgen.salesanalyzer.app;

import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.SaleTransaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class SampleSalesDataFactory {

    private SampleSalesDataFactory() {
        // Utility factory class
    }

    public static List<SaleTransaction> createDefaultTransactions() {
        return createDefaultTransactions(LocalDate.now());
    }

    public static List<SaleTransaction> createDefaultTransactions(LocalDate referenceDate) {
        return List.of(
                new SaleTransaction("TXN-1001", "P-101", "27-Inch 4K Monitor", ProductCategory.ELECTRONICS,
                        2, new BigDecimal("24500.00"), referenceDate.minusDays(1)),
                new SaleTransaction("TXN-1002", "P-102", "Mechanical Keyboard", ProductCategory.ELECTRONICS,
                        3, new BigDecimal("4200.00"), referenceDate.minusDays(2)),
                new SaleTransaction("TXN-1003", "P-201", "Cotton Linen Kurta", ProductCategory.CLOTHING,
                        4, new BigDecimal("1499.00"), referenceDate.minusDays(3)),
                new SaleTransaction("TXN-1004", "P-301", "Digital Air Fryer 4.5L", ProductCategory.HOME_APPLIANCES,
                        2, new BigDecimal("6800.00"), referenceDate.minusDays(4)),
                new SaleTransaction("TXN-1005", "P-101", "27-Inch 4K Monitor", ProductCategory.ELECTRONICS,
                        1, new BigDecimal("24500.00"), referenceDate.minusDays(5)),
                new SaleTransaction("TXN-1006", "P-401", "Effective Java 3rd Ed", ProductCategory.BOOKS,
                        5, new BigDecimal("850.00"), referenceDate.minusDays(6)),
                new SaleTransaction("TXN-1007", "P-501", "Organic Basmati Rice 5kg", ProductCategory.GROCERIES,
                        3, new BigDecimal("720.00"), referenceDate.minusDays(7)),
                new SaleTransaction("TXN-1008", "P-601", "Adjustable Dumbbell Set", ProductCategory.FITNESS,
                        2, new BigDecimal("5400.00"), referenceDate.minusDays(8)),
                new SaleTransaction("TXN-1009", "P-103", "ANC Wireless Earbuds", ProductCategory.ELECTRONICS,
                        3, new BigDecimal("3299.00"), referenceDate.minusDays(10)),
                new SaleTransaction("TXN-1010", "P-201", "Cotton Linen Kurta", ProductCategory.CLOTHING,
                        2, new BigDecimal("1499.00"), referenceDate.minusDays(12)),
                new SaleTransaction("TXN-1011", "P-301", "Digital Air Fryer 4.5L", ProductCategory.HOME_APPLIANCES,
                        1, new BigDecimal("6800.00"), referenceDate.minusDays(14)),
                new SaleTransaction("TXN-1012", "P-102", "Mechanical Keyboard", ProductCategory.ELECTRONICS,
                        2, new BigDecimal("4200.00"), referenceDate.minusDays(15))
        );
    }
}