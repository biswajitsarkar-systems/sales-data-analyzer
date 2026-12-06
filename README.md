# Sales Data Analyzer

**Next Gen Software Hub — 16-Week Java Programming Internship (Week 9 Project)**

A production-style Java 17 analytics CLI built with **Generics**, **Custom Functional Interfaces**, **Lambda Expressions**, **Stream API**, and a **custom single-pass parallel-safe `Collector`**. It ingests CSV datasets using lazy streams, isolates corrupt records into a data quality audit without crashing, computes core and statistical sales metrics, and exports a formatted Markdown analysis report.

---

## Key Features

- **Core Sales Metrics:** Total sales, average sale amount, standard deviation, highest/lowest transactions (with deterministic tie-breaking), top-N products by revenue, and category-wise breakdown with **Revenue Share %**.
- **Single-Pass Custom `Collector` (`SalesAnalysisCollector`):** Computes all aggregates in a single $O(n)$ stream traversal with a thread-safe `combiner` supporting both `stream()` and `parallelStream()` identically.
- **Business & Statistical Insights:**
  - **Pareto 80/20 Concentration:** Identifies the vital few products driving $\ge 80\%$ of total revenue.
  - **Z-Score Anomaly Detection:** Flags statistical outliers ($\vert{}Z\vert{} \ge 2.00$) as `HIGH_OUTLIER` or `LOW_OUTLIER`.
- **Fault-Tolerant Generic CSV Stream Pipeline (`CsvStreamLoader<T>`):** Streams rows lazily via `Files.lines()` with a generic `@FunctionalInterface` (`RowParser<T>`), routing invalid rows with exact 1-based line numbers and validation reasons into a **Data Quality & Ingestion Audit**.
- **Financial Precision:** Uses `BigDecimal` (`HALF_UP` rounding) and immutable Java 17 `record` models throughout.
- **CLI Options:** Supports custom CSV input, top-N limit, output report path, and `--parallel` execution mode.

---

## Prerequisites

- **Java Development Kit (JDK):** Java 17 or higher (compiled with `<maven.compiler.release>17</maven.compiler.release>`; built and verified on **Eclipse Temurin JDK 25**)
- **Apache Maven:** 3.8+
- **Git:** For version control
- **OS:** Windows PowerShell (commands below) or any standard shell

Verify your environment in Windows PowerShell:

```powershell
java -version
mvn -version
```

---

## Project Structure

```text
sales-data-analyzer/
├── pom.xml
├── .gitignore
├── README.md
├── reports/
│   └── sales-analysis-report.md
└── src/
    ├── main/
    │   ├── java/com/nextgen/salesanalyzer/
    │   │   ├── app/          # CLI runner & sample data factory
    │   │   ├── collector/    # Custom single-pass SalesAnalysisCollector
    │   │   ├── functional/   # Custom @FunctionalInterface contracts
    │   │   ├── io/           # Generic fault-tolerant CSV stream loader & parser
    │   │   ├── model/        # Immutable Java 17 records & ProductCategory enum
    │   │   ├── report/       # Console & Markdown report formatter
    │   │   ├── repository/   # Generic DataRepository<T, ID> & InMemoryRepository
    │   │   ├── service/      # SalesAnalyzer contract & SalesAnalyzerService
    │   │   └── util/         # GenericStreamUtils (filter, map, sort, topN, groupBy)
    │   └── resources/data/
    │       └── sample-sales.csv
    └── test/
        └── java/com/nextgen/salesanalyzer/
            ├── collector/    # SalesAnalysisCollectorTest
            ├── io/           # CsvStreamLoaderTest
            ├── report/       # SalesReportFormatterTest
            ├── repository/   # InMemoryRepositoryTest
            ├── service/      # SalesAnalyzerServiceTest
            └── util/         # GenericStreamUtilsTest
```

---

## Architecture & UML Class Diagram

```mermaid
classDiagram
    direction TB

    class ProductCategory {
        <<enumeration>>
        ELECTRONICS
        CLOTHING
        HOME_APPLIANCES
        BOOKS
        GROCERIES
        FITNESS
        +getDisplayName() String
    }

    class SaleTransaction {
        <<record>>
        +String transactionId
        +String productId
        +String productName
        +ProductCategory category
        +int quantity
        +BigDecimal unitPrice
        +LocalDate transactionDate
        +totalAmount() BigDecimal
    }

    class ProductSalesSummary {
        <<record>>
        +String productId
        +String productName
        +ProductCategory category
        +int totalUnitsSold
        +long transactionCount
        +BigDecimal totalRevenue
    }

    class CategorySalesSummary {
        <<record>>
        +ProductCategory category
        +long transactionCount
        +int totalUnitsSold
        +BigDecimal totalRevenue
        +BigDecimal averageSaleAmount
        +BigDecimal revenueSharePercent
    }

    class ParetoSummary {
        <<record>>
        +int totalUniqueProducts
        +int vitalFewProductCount
        +BigDecimal vitalFewProductPercent
        +BigDecimal vitalFewRevenue
        +BigDecimal vitalFewRevenuePercent
        +List~ProductSalesSummary~ vitalFewProducts
    }

    class AnomalyTransaction {
        <<record>>
        +SaleTransaction transaction
        +BigDecimal zScore
        +String direction
    }

    class SalesAnalysisReport {
        <<record>>
        +long totalTransactions
        +BigDecimal totalSales
        +BigDecimal averageSales
        +BigDecimal standardDeviation
        +Optional~SaleTransaction~ highestTransaction
        +Optional~SaleTransaction~ lowestTransaction
        +List~ProductSalesSummary~ topProducts
        +Map~ProductCategory, CategorySalesSummary~ categoryWiseSales
        +ParetoSummary paretoSummary
        +List~AnomalyTransaction~ anomalies
    }

    class DataFilter~T~ {
        <<FunctionalInterface>>
        +test(T item) boolean
        +and(DataFilter~T~ other) DataFilter~T~
        +or(DataFilter~T~ other) DataFilter~T~
        +negate() DataFilter~T~
    }

    class MetricExtractor~T, R~ {
        <<FunctionalInterface>>
        +extract(T item) R
    }

    class RowParser~T~ {
        <<FunctionalInterface>>
        +parse(String rawLine) T
    }

    class DataRepository~T, ID~ {
        <<interface>>
        +save(T item) void
        +saveAll(Collection~T~ items) void
        +findById(ID id) Optional~T~
        +findAll() List~T~
        +existsById(ID id) boolean
        +deleteById(ID id) boolean
        +count() long
        +clear() void
    }

    class InMemoryRepository~T, ID~ {
        -Map~ID, T~ storage
        -Function~T, ID~ idExtractor
        +save(T item) void
        +findAll() List~T~
    }

    class GenericStreamUtils {
        <<utility>>
        +filter(Collection~T~, DataFilter~T~) List~T~
        +map(Collection~T~, MetricExtractor~T, R~) List~R~
        +sort(Collection~T~, Comparator~T~) List~T~
        +topN(Collection~T~, Comparator~T~, int) List~T~
        +findMax(Collection~T~, Comparator~T~) Optional~T~
        +findMin(Collection~T~, Comparator~T~) Optional~T~
        +groupBy(Collection~T~, MetricExtractor~T, K~) Map~K, List~T~~
    }

    class SalesAnalysisCollector {
        +of(int topProductsLimit) SalesAnalysisCollector
        +of(int topProductsLimit, BigDecimal anomalyZThreshold) SalesAnalysisCollector
    }

    class SalesAnalyzer {
        <<interface>>
        +calculateTotalSales() BigDecimal
        +calculateAverageSales() BigDecimal
        +findHighestTransaction() Optional~SaleTransaction~
        +findLowestTransaction() Optional~SaleTransaction~
        +getTopProducts(int limit) List~ProductSalesSummary~
        +getCategoryWiseSales() Map~ProductCategory, CategorySalesSummary~
        +filterTransactions(DataFilter~SaleTransaction~) List~SaleTransaction~
        +sortTransactions(Comparator~SaleTransaction~) List~SaleTransaction~
        +generateReport(int topProductsLimit) SalesAnalysisReport
        +generateReportParallel(int topProductsLimit) SalesAnalysisReport
    }

    class SalesAnalyzerService {
        -DataRepository~SaleTransaction, String~ repository
        +generateReport(int topProductsLimit) SalesAnalysisReport
        +generateReportParallel(int topProductsLimit) SalesAnalysisReport
    }

    class RejectedRecord {
        <<record>>
        +long lineNumber
        +String rawLine
        +String reason
    }

    class LoadResult~T~ {
        <<record>>
        +List~T~ validRecords
        +List~RejectedRecord~ rejectedRecords
        +validCount() int
        +rejectedCount() int
        +hasRejections() boolean
    }

    class CsvStreamLoader~T~ {
        -RowParser~T~ rowParser
        -boolean hasHeader
        +load(Path csvPath) LoadResult~T~
        +loadFromInputStream(InputStream) LoadResult~T~
        +loadFromStream(Stream~String~) LoadResult~T~
    }

    class SaleTransactionCsvParser {
        +parse(String rawLine) SaleTransaction
    }

    class SalesReportFormatter {
        +formatConsoleReport(SalesAnalysisReport, List~RejectedRecord~) String
        +formatMarkdownReport(SalesAnalysisReport, List~RejectedRecord~) String
        +exportMarkdownReport(SalesAnalysisReport, List~RejectedRecord~, Path) Path
    }

    class SampleSalesDataFactory {
        <<utility>>
        +createDefaultTransactions() List~SaleTransaction~
        +createDefaultTransactions(LocalDate) List~SaleTransaction~
    }

    class SalesAnalyzerApp {
        +main(String[] args) void
    }

    DataRepository <|.. InMemoryRepository
    SalesAnalyzer <|.. SalesAnalyzerService
    RowParser <|.. SaleTransactionCsvParser

    SaleTransaction --> ProductCategory
    ProductSalesSummary --> ProductCategory
    CategorySalesSummary --> ProductCategory
    ParetoSummary --> ProductSalesSummary
    AnomalyTransaction --> SaleTransaction
    SalesAnalysisReport --> SaleTransaction
    SalesAnalysisReport --> ProductSalesSummary
    SalesAnalysisReport --> CategorySalesSummary
    SalesAnalysisReport --> ParetoSummary
    SalesAnalysisReport --> AnomalyTransaction

    SalesAnalyzerService --> DataRepository
    SalesAnalyzerService ..> GenericStreamUtils
    SalesAnalyzerService ..> SalesAnalysisCollector
    GenericStreamUtils ..> DataFilter
    GenericStreamUtils ..> MetricExtractor
    SalesAnalysisCollector ..> SalesAnalysisReport

    CsvStreamLoader --> RowParser
    CsvStreamLoader ..> LoadResult
    LoadResult --> RejectedRecord

    SalesReportFormatter ..> SalesAnalysisReport
    SalesReportFormatter ..> RejectedRecord

    SalesAnalyzerApp ..> CsvStreamLoader
    SalesAnalyzerApp ..> SaleTransactionCsvParser
    SalesAnalyzerApp ..> InMemoryRepository
    SalesAnalyzerApp ..> SalesAnalyzerService
    SalesAnalyzerApp ..> SalesReportFormatter
    SampleSalesDataFactory ..> SaleTransaction
```

---

## How to Build & Run (Windows PowerShell)

### 1. Run Full Test Suite

```powershell
mvn clean test
```

### 2. Compile & Run with Bundled Sample CSV (Sequential Mode)

```powershell
mvn clean compile
java -cp target/classes com.nextgen.salesanalyzer.app.SalesAnalyzerApp
```

### 3. Run in Parallel Stream Mode with Custom Top-N Limit

```powershell
java -cp target/classes com.nextgen.salesanalyzer.app.SalesAnalyzerApp --parallel --top 3
```

### 4. Run Against Your Own External CSV File

```powershell
java -cp target/classes com.nextgen.salesanalyzer.app.SalesAnalyzerApp `
  --input ".\path\to\your-sales.csv" `
  --top 5 `
  --output ".\reports\custom-report.md" `
  --parallel
```

### 5. Show CLI Help

```powershell
java -cp target/classes com.nextgen.salesanalyzer.app.SalesAnalyzerApp --help
```

---

## Automated Test Suite (JUnit 5)

Total automated tests: **28 unit tests across 6 test classes** (all dates are generated dynamically relative to `LocalDate.now()` — zero hardcoded expiring dates).

| Test Class | Test Count | Coverage Highlights |
| :--- | ---: | :--- |
| `InMemoryRepositoryTest` | 5 | Save/find, duplicate ID rejection, immutable reads, delete/clear, null guards |
| `GenericStreamUtilsTest` | 5 | Composite `and`/`or`/`negate` filters, mapping, sorting, `topN` edge limits, min/max, `groupBy` |
| `SalesAnalysisCollectorTest` | 7 | Empty/single streams, high & low Z-score outliers, uniform zero-variance data, sequential vs parallel equivalence, invalid parameters |
| `SalesAnalyzerServiceTest` | 5 | Full 6-metric analytics, tie-breaking, empty repository defaults, relative date range filters, invalid input exceptions |
| `CsvStreamLoaderTest` | 4 | Mixed valid/corrupt rows with exact line numbers, header-only & no-header files, bundled dataset verification |
| `SalesReportFormatterTest` | 2 | Empty fallback rendering, nested directory Markdown export including Data Quality Audit |
| **Total** | **28** | **Happy paths + edge cases + parallel equivalence** |

---

## Generated Analysis Report

Running the application automatically exports the latest Markdown report (including Executive Summary, Top Products, Category-Wise Revenue Share, Pareto 80/20 Concentration, Z-Score Anomalies, and Data Quality Audit) to:

- `reports/sales-analysis-report.md`