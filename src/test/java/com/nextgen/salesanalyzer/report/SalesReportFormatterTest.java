package com.nextgen.salesanalyzer.report;

import com.nextgen.salesanalyzer.collector.SalesAnalysisCollector;
import com.nextgen.salesanalyzer.io.RejectedRecord;
import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.SaleTransaction;
import com.nextgen.salesanalyzer.model.SalesAnalysisReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SalesReportFormatterTest {

    private final SalesReportFormatter formatter = new SalesReportFormatter();
    private final LocalDate today = LocalDate.now();

    @Test
    void formatConsoleAndMarkdown_emptyReport_rendersGracefulFallbacks() {
        SalesAnalysisReport emptyReport = Stream.<SaleTransaction>empty()
                .collect(SalesAnalysisCollector.of(5));

        String console = formatter.formatConsoleReport(emptyReport);
        String markdown = formatter.formatMarkdownReport(emptyReport);

        assertTrue(console.contains("Total Transactions  : 0"));
        assertTrue(console.contains("No product sales data available."));
        assertTrue(console.contains("All ingested rows passed validation (0 rejected)."));

        assertTrue(markdown.contains("| Total Transactions | 0 |"));
        assertTrue(markdown.contains("_No statistical anomalies detected._"));
    }

    @Test
    void exportMarkdownReport_writesFullReportIncludingRejectedRows(@TempDir Path tempDir) throws IOException {
        SalesAnalysisReport report = Stream.of(
                new SaleTransaction("TXN-1", "P-1", "4K Monitor", ProductCategory.ELECTRONICS,
                        1, new BigDecimal("25000.00"), today.minusDays(1))
        ).collect(SalesAnalysisCollector.of(5));

        List<RejectedRecord> rejections = List.of(
                new RejectedRecord(4, "TXN-BAD,P-9,Broken,BOOKS,-1,100," + today, "Quantity must be greater than zero")
        );

        Path outputFile = tempDir.resolve("nested").resolve("report.md");
        Path exported = formatter.exportMarkdownReport(report, rejections, outputFile);

        assertTrue(Files.exists(exported));
        String content = Files.readString(exported, StandardCharsets.UTF_8);
        assertTrue(content.contains("# Sales Data Analysis Report"));
        assertTrue(content.contains("4K Monitor"));
        assertTrue(content.contains("## Pareto 80/20 Revenue Concentration"));
        assertTrue(content.contains("## Data Quality & Ingestion Audit"));
        assertTrue(content.contains("Quantity must be greater than zero"));
    }
}