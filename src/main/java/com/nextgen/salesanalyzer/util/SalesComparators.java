package com.nextgen.salesanalyzer.util;

import com.nextgen.salesanalyzer.model.CategorySalesSummary;
import com.nextgen.salesanalyzer.model.ProductSalesSummary;
import com.nextgen.salesanalyzer.model.SaleTransaction;

import java.util.Comparator;

public final class SalesComparators {

    private SalesComparators() {
        // Shared comparator constants
    }

    public static final Comparator<SaleTransaction> HIGHEST_TRANSACTION = Comparator
            .comparing(SaleTransaction::totalAmount)
            .thenComparing(SaleTransaction::transactionId, Comparator.reverseOrder());

    public static final Comparator<SaleTransaction> LOWEST_TRANSACTION = Comparator
            .comparing(SaleTransaction::totalAmount)
            .thenComparing(SaleTransaction::transactionId);

    public static final Comparator<ProductSalesSummary> TOP_PRODUCT = Comparator
            .comparing(ProductSalesSummary::totalRevenue, Comparator.reverseOrder())
            .thenComparing(ProductSalesSummary::totalUnitsSold, Comparator.reverseOrder())
            .thenComparing(ProductSalesSummary::productName)
            .thenComparing(ProductSalesSummary::productId);

    public static final Comparator<CategorySalesSummary> CATEGORY_BY_REVENUE = Comparator
            .comparing(CategorySalesSummary::totalRevenue, Comparator.reverseOrder())
            .thenComparing(summary -> summary.category().name());
}