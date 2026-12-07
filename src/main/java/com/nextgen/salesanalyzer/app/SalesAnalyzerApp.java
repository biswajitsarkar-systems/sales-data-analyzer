package com.nextgen.salesanalyzer.app;

import com.nextgen.salesanalyzer.functional.DataFilter;
import com.nextgen.salesanalyzer.io.CsvStreamLoader;
import com.nextgen.salesanalyzer.io.LoadResult;
import com.nextgen.salesanalyzer.io.RejectedRecord;
import com.nextgen.salesanalyzer.io.SaleTransactionCsvParser;
import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.SaleTransaction;
import com.nextgen.salesanalyzer.model.SalesAnalysisReport;
import com.nextgen.salesanalyzer.report.SalesReportFormatter;
import com.nextgen.salesanalyzer.repository.DataRepository;
import com.nextgen.salesanalyzer.repository.InMemoryRepository;
import com.nextgen.salesanalyzer.service.SalesAnalyzer;
import com.nextgen.salesanalyzer.service.SalesAnalyzerService;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class SalesAnalyzerApp {

    private static final String DEFAULT_RESOURCE_CSV = "/data/sample-sales.csv";
    private static final int DEFAULT_TOP_PRODUCTS_LIMIT = 5;
    private static final Path DEFAULT_REPORT_PATH = Path.of("reports", "sales-analysis-report.md");

    public static void main(String[] args) {
        int exitCode = run(args);
        if (exitCode != 0) {
            System.exit(exitCode);
        }
    }

    public static int run(String[] args) {
        CliOptions options;
        try {
            options = CliOptions.parse(args);
        } catch (IllegalArgumentException ex) {
            System.err.println("Argument error: " + ex.getMessage());
            printUsage();
            return 1;
        }

        if (options.showHelp()) {
            printUsage();
            return 0;
        }

        long startNanos = System.nanoTime();
        LoadResult<SaleTransaction> loadResult;
        try {
            loadResult = loadTransactions(options.inputPath());
        } catch (IOException ex) {
            System.err.println("Failed to load CSV data: " + ex.getMessage());
            return 1;
        }

        DataRepository<SaleTransaction, String> repository =
                new InMemoryRepository<>(SaleTransaction::transactionId);
        List<RejectedRecord> allRejections = new ArrayList<>(loadResult.rejectedRecords());

        for (SaleTransaction tx : loadResult.validRecords()) {
            try {
                repository.save(tx);
            } catch (IllegalArgumentException duplicateEx) {
                allRejections.add(RejectedRecord.withoutLineNumber(
                        "Duplicate transaction ID: " + tx.transactionId() + " (" + tx.productName() + ")",
                        duplicateEx.getMessage()
                ));
            }
        }

        SalesAnalyzer analyzer = new SalesAnalyzerService(repository);
        SalesReportFormatter formatter = new SalesReportFormatter();

        SalesAnalysisReport report = options.parallel()
                ? analyzer.generateReportParallel(options.topProductsLimit())
                : analyzer.generateReport(options.topProductsLimit());

        double elapsedMs = (System.nanoTime() - startNanos) / 1_000_000.0;

        System.out.printf("Data Source : %s%n",
                options.inputPath() != null ? options.inputPath().toAbsolutePath() : "classpath:" + DEFAULT_RESOURCE_CSV);
        System.out.printf("Stream Mode : %s | Execution Time: %.2f ms%n%n",
                options.parallel() ? "PARALLEL" : "SEQUENTIAL", elapsedMs);

        System.out.println(formatter.formatConsoleReport(report, allRejections));
        printStreamHighlights(analyzer, formatter);
        return exportReport(formatter, report, allRejections, options.outputPath()) ? 0 : 1;
    }

    private static LoadResult<SaleTransaction> loadTransactions(Path inputPath) throws IOException {
        CsvStreamLoader<SaleTransaction> loader = new CsvStreamLoader<>(new SaleTransactionCsvParser(), true);
        if (inputPath != null) {
            return loader.load(inputPath);
        }
        try (InputStream stream = SalesAnalyzerApp.class.getResourceAsStream(DEFAULT_RESOURCE_CSV)) {
            if (stream == null) {
                throw new IOException("Bundled resource not found: " + DEFAULT_RESOURCE_CSV);
            }
            return loader.loadFromInputStream(stream);
        }
    }

    private static void printStreamHighlights(SalesAnalyzer analyzer, SalesReportFormatter formatter) {
        System.out.println("--------------------- LAMBDA & STREAM QUERY HIGHLIGHTS -------------------------");

        DataFilter<SaleTransaction> isElectronics = tx -> tx.category() == ProductCategory.ELECTRONICS;
        DataFilter<SaleTransaction> highValue = tx -> tx.totalAmount().compareTo(new BigDecimal("10000.00")) >= 0;
        List<SaleTransaction> highValueElectronics = analyzer.filterTransactions(isElectronics.and(highValue));

        System.out.println("High-Value Electronics Transactions (>= INR 10,000.00): " + highValueElectronics.size());
        highValueElectronics.forEach(tx -> System.out.printf("  - %s | %s | %s%n",
                tx.transactionId(), tx.productName(), formatter.formatCurrency(tx.totalAmount())));

        Optional<LocalDate> latestDate = analyzer.extractMetrics(SaleTransaction::transactionDate)
                .stream()
                .max(Comparator.naturalOrder());

        if (latestDate.isPresent()) {
            LocalDate end = latestDate.get();
            LocalDate start = end.minusDays(6);
            List<SaleTransaction> recentTransactions = analyzer.findTransactionsInDateRange(start, end);
            System.out.printf("%nTransactions in Latest 7-Day Window (%s to %s): %d%n",
                    start, end, recentTransactions.size());
        }

        List<SaleTransaction> topThreeOrders = analyzer.sortTransactions(
                Comparator.comparing(SaleTransaction::totalAmount, Comparator.reverseOrder())
                        .thenComparing(SaleTransaction::transactionId)
        ).stream().limit(3).toList();

        System.out.println("\nTop 3 Highest Value Single Orders:");
        topThreeOrders.forEach(tx -> System.out.printf("  - %s | %s | Qty: %d | %s%n",
                tx.transactionId(), tx.productName(), tx.quantity(), formatter.formatCurrency(tx.totalAmount())));
        System.out.println("--------------------------------------------------------------------------------");
    }

    private static boolean exportReport(
            SalesReportFormatter formatter,
            SalesAnalysisReport report,
            List<RejectedRecord> rejectedRecords,
            Path outputPath
    ) {
        try {
            Path exportedPath = formatter.exportMarkdownReport(report, rejectedRecords, outputPath);
            System.out.println("Markdown analysis report exported to: " + exportedPath.toAbsolutePath());
            return true;
        } catch (IOException ex) {
            System.err.println("Failed to export Markdown analysis report: " + ex.getMessage());
            return false;
        }
    }

    private static void printUsage() {
        System.out.println("""
                Usage: java -cp target/classes com.nextgen.salesanalyzer.app.SalesAnalyzerApp [options]
                Options:
                  --input <path>    Path to a CSV file (defaults to bundled sample-sales.csv)
                  --top <N>         Number of top products to display (default: 5)
                  --output <path>   Output path for Markdown report (default: reports/sales-analysis-report.md)
                  --parallel        Execute SalesAnalysisCollector using parallelStream()
                  --help, -h        Show this help message
                """);
    }

    private record CliOptions(
            Path inputPath,
            int topProductsLimit,
            Path outputPath,
            boolean parallel,
            boolean showHelp
    ) {
        private static CliOptions parse(String[] args) {
            Path input = null;
            int top = DEFAULT_TOP_PRODUCTS_LIMIT;
            Path output = DEFAULT_REPORT_PATH;
            boolean parallel = false;
            boolean help = false;

            for (int i = 0; i < args.length; i++) {
                String arg = args[i];
                switch (arg) {
                    case "--help", "-h" -> help = true;
                    case "--parallel" -> parallel = true;
                    case "--input" -> {
                        if (i + 1 >= args.length) {
                            throw new IllegalArgumentException("--input requires a file path");
                        }
                        input = Path.of(args[++i]);
                    }
                    case "--top" -> {
                        if (i + 1 >= args.length) {
                            throw new IllegalArgumentException("--top requires an integer value");
                        }
                        try {
                            top = Integer.parseInt(args[++i]);
                        } catch (NumberFormatException ex) {
                            throw new IllegalArgumentException("--top must be a valid integer");
                        }
                        if (top < 0) {
                            throw new IllegalArgumentException("--top must not be negative");
                        }
                    }
                    case "--output" -> {
                        if (i + 1 >= args.length) {
                            throw new IllegalArgumentException("--output requires a file path");
                        }
                        output = Path.of(args[++i]);
                    }
                    default -> throw new IllegalArgumentException("Unknown option: " + arg);
                }
            }
            return new CliOptions(input, top, output, parallel, help);
        }
    }
}