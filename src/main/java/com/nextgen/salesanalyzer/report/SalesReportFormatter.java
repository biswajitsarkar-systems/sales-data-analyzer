package com.nextgen.salesanalyzer.report;

import com.nextgen.salesanalyzer.io.RejectedRecord;
import com.nextgen.salesanalyzer.model.AnomalyTransaction;
import com.nextgen.salesanalyzer.model.CategorySalesSummary;
import com.nextgen.salesanalyzer.model.ParetoSummary;
import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.ProductSalesSummary;
import com.nextgen.salesanalyzer.model.SaleTransaction;
import com.nextgen.salesanalyzer.model.SalesAnalysisReport;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class SalesReportFormatter {

    private static final Locale INDIA_LOCALE = Locale.forLanguageTag("en-IN");

    public String formatConsoleReport(SalesAnalysisReport report) {
        return formatConsoleReport(report, List.of());
    }

    public String formatConsoleReport(SalesAnalysisReport report, List<RejectedRecord> rejectedRecords) {
        Objects.requireNonNull(report, "Report must not be null");
        Objects.requireNonNull(rejectedRecords, "Rejected records must not be null");

        StringBuilder sb = new StringBuilder();
        sb.append("================================================================================\n");
        sb.append("                           SALES DATA ANALYSIS REPORT                           \n");
        sb.append("================================================================================\n");
        sb.append(String.format("Total Transactions  : %d%n", report.totalTransactions()));
        sb.append(String.format("Total Sales         : %s%n", formatCurrency(report.totalSales())));
        sb.append(String.format("Average Sale Amount : %s%n", formatCurrency(report.averageSales())));
        sb.append(String.format("Population Std Dev  : %s%n", formatCurrency(report.standardDeviation())));
        sb.append(String.format("Highest Transaction : %s%n", formatTransactionLine(report.highestTransaction().orElse(null))));
        sb.append(String.format("Lowest Transaction  : %s%n", formatTransactionLine(report.lowestTransaction().orElse(null))));
        sb.append("\n");

        sb.append("--------------------------------- TOP PRODUCTS ---------------------------------\n");
        if (report.topProducts().isEmpty()) {
            sb.append("No product sales data available.\n");
        } else {
            sb.append(String.format("%-4s %-28s %-16s %7s %6s %16s%n",
                    "Rank", "Product", "Category", "Units", "Orders", "Revenue"));
            sb.append("--------------------------------------------------------------------------------\n");
            int rank = 1;
            for (ProductSalesSummary product : report.topProducts()) {
                sb.append(String.format("%-4d %-28s %-16s %7d %6d %16s%n",
                        rank++,
                        truncate(product.productName(), 28),
                        product.category().getDisplayName(),
                        product.totalUnitsSold(),
                        product.transactionCount(),
                        formatCurrency(product.totalRevenue())));
            }
        }
        sb.append("\n");

        sb.append("------------------------------ CATEGORY-WISE SALES -----------------------------\n");
        if (report.categoryWiseSales().isEmpty()) {
            sb.append("No category sales data available.\n");
        } else {
            sb.append(String.format("%-16s %6s %6s %16s %15s %8s%n",
                    "Category", "Orders", "Units", "Total Revenue", "Avg Sale", "Share %"));
            sb.append("--------------------------------------------------------------------------------\n");
            for (Map.Entry<ProductCategory, CategorySalesSummary> entry : report.categoryWiseSales().entrySet()) {
                CategorySalesSummary summary = entry.getValue();
                sb.append(String.format("%-16s %6d %6d %16s %15s %7s%%%n",
                        summary.category().getDisplayName(),
                        summary.transactionCount(),
                        summary.totalUnitsSold(),
                        formatCurrency(summary.totalRevenue()),
                        formatCurrency(summary.averageSaleAmount()),
                        summary.revenueSharePercent().toPlainString()));
            }
        }
        sb.append("\n");

        ParetoSummary pareto = report.paretoSummary();
        sb.append("---------------------------- PARETO 80/20 INSIGHT ------------------------------\n");
        if (pareto.totalUniqueProducts() == 0) {
            sb.append("No Pareto data available.\n");
        } else {
            sb.append(String.format("Top %d of %d products (%s%%) generate %s (%s%% of total revenue):%n",
                    pareto.vitalFewProductCount(),
                    pareto.totalUniqueProducts(),
                    pareto.vitalFewProductPercent().toPlainString(),
                    formatCurrency(pareto.vitalFewRevenue()),
                    pareto.vitalFewRevenuePercent().toPlainString()));
            for (ProductSalesSummary product : pareto.vitalFewProducts()) {
                sb.append(String.format("  - %s (%s): %s%n",
                        product.productName(),
                        product.productId(),
                        formatCurrency(product.totalRevenue())));
            }
        }
        sb.append("\n");

        sb.append("---------------------- STATISTICAL ANOMALIES (|Z| >= 2.00) ---------------------\n");
        if (report.anomalies().isEmpty()) {
            sb.append("No statistical anomalies detected.\n");
        } else {
            for (AnomalyTransaction anomaly : report.anomalies()) {
                SaleTransaction tx = anomaly.transaction();
                sb.append(String.format("  - [%s | Z=%s] %s | %s | %s%n",
                        anomaly.direction(),
                        anomaly.zScore().toPlainString(),
                        tx.transactionId(),
                        tx.productName(),
                        formatCurrency(tx.totalAmount())));
            }
        }
        sb.append("\n");

        sb.append("------------------------ DATA QUALITY & INGESTION AUDIT ------------------------\n");
        if (rejectedRecords.isEmpty()) {
            sb.append("All ingested rows passed validation (0 rejected).\n");
        } else {
            sb.append(String.format("Rejected Rows: %d (skipped safely without halting analysis)%n",
                    rejectedRecords.size()));
            for (RejectedRecord rejected : rejectedRecords) {
                String lineLabel = rejected.hasKnownLineNumber()
                        ? "Line " + rejected.lineNumber()
                        : "Line N/A";
                sb.append(String.format("  - %s: %s | Raw: %s%n",
                        lineLabel,
                        rejected.reason(),
                        truncate(rejected.rawLine(), 48)));
            }
        }
        sb.append("================================================================================\n");
        return sb.toString();
    }

    public String formatMarkdownReport(SalesAnalysisReport report) {
        return formatMarkdownReport(report, List.of());
    }

    public String formatMarkdownReport(SalesAnalysisReport report, List<RejectedRecord> rejectedRecords) {
        Objects.requireNonNull(report, "Report must not be null");
        Objects.requireNonNull(rejectedRecords, "Rejected records must not be null");

        StringBuilder sb = new StringBuilder();
        sb.append("# Sales Data Analysis Report\n\n");
        sb.append("Generated on: ").append(LocalDate.now()).append("\n\n");

        sb.append("## Executive Summary\n\n");
        sb.append("| Metric | Value |\n");
        sb.append("| :--- | :--- |\n");
        sb.append("| Total Transactions | ").append(report.totalTransactions()).append(" |\n");
        sb.append("| Total Sales | ").append(formatCurrency(report.totalSales())).append(" |\n");
        sb.append("| Average Sale Amount | ").append(formatCurrency(report.averageSales())).append(" |\n");
        sb.append("| Population Standard Deviation (σ) | ").append(formatCurrency(report.standardDeviation())).append(" |\n");
        sb.append("| Highest Transaction | ").append(formatTransactionLine(report.highestTransaction().orElse(null))).append(" |\n");
        sb.append("| Lowest Transaction | ").append(formatTransactionLine(report.lowestTransaction().orElse(null))).append(" |\n\n");

        sb.append("## Top Products by Revenue\n\n");
        if (report.topProducts().isEmpty()) {
            sb.append("_No product sales data available._\n\n");
        } else {
            sb.append("| Rank | Product ID | Product Name | Category | Units Sold | Orders | Total Revenue |\n");
            sb.append("| :--- | :--- | :--- | :--- | ---: | ---: | ---: |\n");
            int rank = 1;
            for (ProductSalesSummary product : report.topProducts()) {
                sb.append(String.format("| %d | %s | %s | %s | %d | %d | %s |%n",
                        rank++,
                        product.productId(),
                        product.productName(),
                        product.category().getDisplayName(),
                        product.totalUnitsSold(),
                        product.transactionCount(),
                        formatCurrency(product.totalRevenue())));
            }
            sb.append("\n");
        }

        sb.append("## Category-Wise Sales Breakdown\n\n");
        if (report.categoryWiseSales().isEmpty()) {
            sb.append("_No category sales data available._\n\n");
        } else {
            sb.append("| Category | Orders | Units Sold | Total Revenue | Average Sale | Revenue Share |\n");
            sb.append("| :--- | ---: | ---: | ---: | ---: | ---: |\n");
            for (CategorySalesSummary summary : report.categoryWiseSales().values()) {
                sb.append(String.format("| %s | %d | %d | %s | %s | %s%% |%n",
                        summary.category().getDisplayName(),
                        summary.transactionCount(),
                        summary.totalUnitsSold(),
                        formatCurrency(summary.totalRevenue()),
                        formatCurrency(summary.averageSaleAmount()),
                        summary.revenueSharePercent().toPlainString()));
            }
            sb.append("\n");
        }

        ParetoSummary pareto = report.paretoSummary();
        sb.append("## Pareto 80/20 Revenue Concentration\n\n");
        if (pareto.totalUniqueProducts() == 0) {
            sb.append("_No Pareto data available._\n\n");
        } else {
            sb.append(String.format(
                    "Top **%d of %d products (%s%%)** generate **%s (%s%%)** of total sales revenue:%n%n",
                    pareto.vitalFewProductCount(),
                    pareto.totalUniqueProducts(),
                    pareto.vitalFewProductPercent().toPlainString(),
                    formatCurrency(pareto.vitalFewRevenue()),
                    pareto.vitalFewRevenuePercent().toPlainString()));
            for (ProductSalesSummary product : pareto.vitalFewProducts()) {
                sb.append(String.format("- **%s** (`%s`): %s%n",
                        product.productName(),
                        product.productId(),
                        formatCurrency(product.totalRevenue())));
            }
            sb.append("\n");
        }

        sb.append("## Statistical Anomalies (|Z-Score| >= 2.00, Population σ)\n\n");
        if (report.anomalies().isEmpty()) {
            sb.append("_No statistical anomalies detected._\n\n");
        } else {
            sb.append("| Transaction ID | Product | Amount | Z-Score | Classification |\n");
            sb.append("| :--- | :--- | ---: | ---: | :--- |\n");
            for (AnomalyTransaction anomaly : report.anomalies()) {
                SaleTransaction tx = anomaly.transaction();
                sb.append(String.format("| %s | %s | %s | %s | %s |%n",
                        tx.transactionId(),
                        tx.productName(),
                        formatCurrency(tx.totalAmount()),
                        anomaly.zScore().toPlainString(),
                        anomaly.direction()));
            }
            sb.append("\n");
        }

        sb.append("## Data Quality & Ingestion Audit\n\n");
        if (rejectedRecords.isEmpty()) {
            sb.append("All ingested rows passed validation (**0 rejected**).\n");
        } else {
            sb.append("**Rejected Rows:** ").append(rejectedRecords.size())
                    .append(" (skipped safely without halting analysis)\n\n");
            sb.append("| Line # | Validation Error | Raw Input |\n");
            sb.append("| ---: | :--- | :--- |\n");
            for (RejectedRecord rejected : rejectedRecords) {
                String lineLabel = rejected.hasKnownLineNumber()
                        ? String.valueOf(rejected.lineNumber())
                        : "N/A";
                sb.append(String.format("| %s | %s | `%s` |%n",
                        lineLabel,
                        rejected.reason().replace("|", "\\|"),
                        rejected.rawLine().replace("|", "\\|")));
            }
        }
        return sb.toString();
    }

    public Path exportMarkdownReport(SalesAnalysisReport report, Path outputPath) throws IOException {
        return exportMarkdownReport(report, List.of(), outputPath);
    }

    public Path exportMarkdownReport(
            SalesAnalysisReport report,
            List<RejectedRecord> rejectedRecords,
            Path outputPath
    ) throws IOException {
        Objects.requireNonNull(report, "Report must not be null");
        Objects.requireNonNull(rejectedRecords, "Rejected records must not be null");
        Objects.requireNonNull(outputPath, "Output path must not be null");

        Path parent = outputPath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.writeString(outputPath, formatMarkdownReport(report, rejectedRecords), StandardCharsets.UTF_8);
        return outputPath;
    }

    public String formatCurrency(BigDecimal amount) {
        Objects.requireNonNull(amount, "Amount must not be null");
        NumberFormat numberFormat = NumberFormat.getNumberInstance(INDIA_LOCALE);
        numberFormat.setMinimumFractionDigits(2);
        numberFormat.setMaximumFractionDigits(2);
        return "INR " + numberFormat.format(amount);
    }

    private String formatTransactionLine(SaleTransaction transaction) {
        if (transaction == null) {
            return "N/A";
        }
        return String.format("%s | %s (%s) | Qty: %d | %s | Date: %s",
                transaction.transactionId(),
                transaction.productName(),
                transaction.category().getDisplayName(),
                transaction.quantity(),
                formatCurrency(transaction.totalAmount()),
                transaction.transactionDate());
    }

    private String truncate(String text, int maxLength) {
        if (text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength - 3) + "...";
    }
}