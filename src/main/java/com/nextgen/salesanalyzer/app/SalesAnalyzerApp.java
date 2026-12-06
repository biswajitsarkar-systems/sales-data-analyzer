package com.nextgen.salesanalyzer.app;

import com.nextgen.salesanalyzer.functional.DataFilter;
import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.SaleTransaction;
import com.nextgen.salesanalyzer.model.SalesAnalysisReport;
import com.nextgen.salesanalyzer.report.SalesReportFormatter;
import com.nextgen.salesanalyzer.repository.DataRepository;
import com.nextgen.salesanalyzer.repository.InMemoryRepository;
import com.nextgen.salesanalyzer.service.SalesAnalyzer;
import com.nextgen.salesanalyzer.service.SalesAnalyzerService;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public class SalesAnalyzerApp {

    private static final int DEFAULT_TOP_PRODUCTS_LIMIT = 5;
    private static final Path DEFAULT_REPORT_PATH = Path.of("reports", "sales-analysis-report.md");

    public static void main(String[] args) {
        DataRepository<SaleTransaction, String> repository =
                new InMemoryRepository<>(SaleTransaction::transactionId);
        repository.saveAll(SampleSalesDataFactory.createDefaultTransactions());

        SalesAnalyzer analyzer = new SalesAnalyzerService(repository);
        SalesReportFormatter formatter = new SalesReportFormatter();

        SalesAnalysisReport report = analyzer.generateReport(DEFAULT_TOP_PRODUCTS_LIMIT);
        System.out.println(formatter.formatConsoleReport(report));

        printStreamHighlights(analyzer, formatter);
        exportReport(formatter, report);
    }

    private static void printStreamHighlights(SalesAnalyzer analyzer, SalesReportFormatter formatter) {
        System.out.println("--------------------- LAMBDA & STREAM QUERY HIGHLIGHTS -------------------------");

        // 1. Composite functional filter: Electronics orders >= INR 10,000
        DataFilter<SaleTransaction> isElectronics = tx -> tx.category() == ProductCategory.ELECTRONICS;
        DataFilter<SaleTransaction> highValue = tx -> tx.totalAmount().compareTo(new BigDecimal("10000.00")) >= 0;
        List<SaleTransaction> highValueElectronics = analyzer.filterTransactions(isElectronics.and(highValue));

        System.out.println("High-Value Electronics Transactions (>= INR 10,000.00): " + highValueElectronics.size());
        highValueElectronics.forEach(tx -> System.out.printf("  - %s | %s | %s%n",
                tx.transactionId(), tx.productName(), formatter.formatCurrency(tx.totalAmount())));

        // 2. Date range filter: Last 7 days (relative to current date)
        LocalDate today = LocalDate.now();
        List<SaleTransaction> recentTransactions = analyzer.findTransactionsInDateRange(today.minusDays(7), today);
        System.out.println("\nTransactions in Last 7 Days: " + recentTransactions.size());

        // 3. Sorted transactions: Top 3 single transactions by amount descending
        List<SaleTransaction> topThreeOrders = analyzer.sortTransactions(
                Comparator.comparing(SaleTransaction::totalAmount, Comparator.reverseOrder())
                        .thenComparing(SaleTransaction::transactionId)
        ).stream().limit(3).toList();

        System.out.println("\nTop 3 Highest Value Single Orders:");
        topThreeOrders.forEach(tx -> System.out.printf("  - %s | %s | Qty: %d | %s%n",
                tx.transactionId(), tx.productName(), tx.quantity(), formatter.formatCurrency(tx.totalAmount())));
        System.out.println("--------------------------------------------------------------------------------");
    }

    private static void exportReport(SalesReportFormatter formatter, SalesAnalysisReport report) {
        try {
            Path exportedPath = formatter.exportMarkdownReport(report, DEFAULT_REPORT_PATH);
            System.out.println("Markdown analysis report exported to: " + exportedPath.toAbsolutePath());
        } catch (IOException ex) {
            System.err.println("Failed to export Markdown analysis report: " + ex.getMessage());
        }
    }
}