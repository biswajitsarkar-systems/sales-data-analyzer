package com.nextgen.salesanalyzer.app;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SalesAnalyzerAppTest {

    private final LocalDate today = LocalDate.now();

    @Test
    void run_duplicateTransactionIdInCsv_logsNAInDataQualityAudit(@TempDir Path tempDir) throws IOException {
        Path csvFile = tempDir.resolve("duplicate-sales.csv");
        Path outputReport = tempDir.resolve("audit-report.md");
        String d1 = today.minusDays(1).toString();
        String d2 = today.minusDays(2).toString();

        String content = String.join("\n",
                "transactionId,productId,productName,category,quantity,unitPrice,transactionDate",
                "TXN-1001,P-101,4K Monitor,ELECTRONICS,1,25000.00," + d1,
                "TXN-1001,P-101,4K Monitor Duplicate,ELECTRONICS,2,25000.00," + d2
        );
        Files.writeString(csvFile, content, StandardCharsets.UTF_8);

        int exitCode = SalesAnalyzerApp.run(new String[]{
                "--input", csvFile.toString(),
                "--output", outputReport.toString()
        });

        assertEquals(0, exitCode);
        assertTrue(Files.exists(outputReport));

        String report = Files.readString(outputReport, StandardCharsets.UTF_8);
        assertTrue(report.contains("| Total Transactions | 1 |"));
        assertTrue(report.contains("| N/A | Duplicate entity found for ID: TXN-1001 |"));
        assertTrue(report.contains("Duplicate transaction ID: TXN-1001 (4K Monitor Duplicate)"));
        assertFalse(report.contains("| 1 | Duplicate entity found for ID: TXN-1001 |"));
    }

    @Test
    void run_helpFlag_returnsZeroExitCode() {
        assertEquals(0, SalesAnalyzerApp.run(new String[]{"--help"}));
    }

    @Test
    void run_unknownFlag_returnsNonZeroExitCode() {
        assertEquals(1, SalesAnalyzerApp.run(new String[]{"--unknown-flag"}));
    }

    @Test
    void run_missingInputFile_returnsNonZeroExitCode(@TempDir Path tempDir) {
        Path missingFile = tempDir.resolve("missing.csv");
        assertEquals(1, SalesAnalyzerApp.run(new String[]{"--input", missingFile.toString()}));
    }
}