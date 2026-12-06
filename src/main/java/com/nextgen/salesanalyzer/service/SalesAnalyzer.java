package com.nextgen.salesanalyzer.service;

import com.nextgen.salesanalyzer.functional.DataFilter;
import com.nextgen.salesanalyzer.functional.MetricExtractor;
import com.nextgen.salesanalyzer.model.CategorySalesSummary;
import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.ProductSalesSummary;
import com.nextgen.salesanalyzer.model.SaleTransaction;
import com.nextgen.salesanalyzer.model.SalesAnalysisReport;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface SalesAnalyzer {

    BigDecimal calculateTotalSales();

    BigDecimal calculateAverageSales();

    Optional<SaleTransaction> findHighestTransaction();

    Optional<SaleTransaction> findLowestTransaction();

    List<ProductSalesSummary> getTopProducts(int limit);

    Map<ProductCategory, CategorySalesSummary> getCategoryWiseSales();

    List<SaleTransaction> filterTransactions(DataFilter<SaleTransaction> filter);

    List<SaleTransaction> sortTransactions(Comparator<SaleTransaction> comparator);

    <R> List<R> extractMetrics(MetricExtractor<SaleTransaction, R> extractor);

    List<SaleTransaction> findTransactionsByCategory(ProductCategory category);

    List<SaleTransaction> findTransactionsWithMinAmount(BigDecimal minAmount);

    List<SaleTransaction> findTransactionsInDateRange(LocalDate startDate, LocalDate endDate);

    SalesAnalysisReport generateReport(int topProductsLimit);

    SalesAnalysisReport generateReportParallel(int topProductsLimit);
}