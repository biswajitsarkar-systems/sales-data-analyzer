# Sales Data Analyzer

**Next Gen Software Hub — 16-Week Java Programming Internship (Week 9 Project)**

A modular Java 17 analytics CLI built with **Collections, Generics (PECS wildcards), Custom Functional Interfaces, Lambda Expressions, and the Stream API**. It fulfills every Week 9 requirement cleanly while also adding production-style CSV stream ingestion, statistical analytics, and full JUnit 5 verification.

---

## Week 9 Requirements Coverage (Evaluator Quick Map)

### Required Sales Metrics

| Week 9 Requirement | Implementation Location | Method / Output |
| :--- | :--- | :--- |
| **Total sales** | `SalesAnalyzerService` & `SalesAnalysisCollector` | `calculateTotalSales()` / `report.totalSales()` |
| **Average sales** | `SalesAnalyzerService` & `SalesAnalysisCollector` | `calculateAverageSales()` / `report.averageSales()` |
| **Highest transaction** | `SalesAnalyzerService` & `SalesAnalysisCollector` | `findHighestTransaction()` / `report.highestTransaction()` |
| **Lowest transaction** | `SalesAnalyzerService` & `SalesAnalysisCollector` | `findLowestTransaction()` / `report.lowestTransaction()` |
| **Top products** | `SalesAnalyzerService` & `SalesAnalysisCollector` | `getTopProducts(int limit)` / `report.topProducts()` |
| **Category-wise sales** | `SalesAnalyzerService` & `SalesAnalysisCollector` | `getCategoryWiseSales()` / `report.categoryWiseSales()` |

### Required Week 9 Java Concepts

| Topic | Where Implemented |
| :--- | :--- |
| **Generics (Classes & Interfaces)** | `DataRepository<T, ID>`, `InMemoryRepository<T, ID>`, `CsvStreamLoader<T>`, `LoadResult<T>` |
| **Generic Methods & PECS Wildcards** | `GenericStreamUtils` (`Collection<? extends T>`, `Comparator<? super T>`, `DataFilter<? super T>`, `MetricExtractor<? super T, ? extends R>`) |
| **Functional Interfaces** | `DataFilter<T>` (with `and`, `or`, `negate`), `MetricExtractor<T, R>`, `RowParser<T>` |
| **Lambda Expressions** | `SalesAnalyzerService`, `SalesAnalyzerApp`, `SalesComparators`, `GenericStreamUtilsTest` |
| **Stream API (`filter`, `map`, `sorted`, `collect`)** | `GenericStreamUtils`, `SalesAnalyzerService`, `SalesAnalysisCollector`, `CsvStreamLoader` |

---

## Bonus Production Engineering Features

Beyond the core Week 9 deliverables, this project includes extra backend engineering capabilities:

- **Unified Custom `Collector` (`SalesAnalysisCollector`):** Accumulates totals, min/max, product aggregates, and category aggregates in a single stream traversal, then computes **Population Standard Deviation ($\sigma$, divided by $N$)**, Pareto concentration, and Z-score anomalies in the finisher. Implements a thread-safe `combiner` so `stream()` and `parallelStream()` produce bit-for-bit identical reports.
- **Business & Statistical Insights:**
  - **Category Revenue Share %:** Shows each category's percentage contribution to total revenue.
  - **Pareto 80/20 Concentration:** Identifies the vital few products generating $\ge 80\%$ of total revenue.
  - **Z-Score Anomaly Detection:** Flags statistical outliers ($\vert{}Z\vert{} \ge 2.00$, computed using population $\sigma$) as `HIGH_OUTLIER` or `LOW_OUTLIER`.
- **Fault-Tolerant Generic CSV Stream Pipeline (`CsvStreamLoader<T>`):** Streams CSV files lazily via `Files.lines()`. Invalid rows (negative quantity, bad date format, wrong column count) or duplicate transaction IDs do not crash execution; they are isolated into a **Data Quality & Ingestion Audit** (with exact 1-based line numbers for parse failures, or `N/A` when rejected post-parse at repository level).
- **Shared Deterministic Comparators (`SalesComparators`):** Guarantees exact parity between individual `SalesAnalyzerService` methods and `SalesAnalysisCollector`, including deterministic tie-breaking and canonical product metadata resolution.
- **Financial Precision & CLI Discipline:** Uses `BigDecimal` (`HALF_UP` rounding), immutable Java 17 `record` models, CLI flags (`--input`, `--top`, `--output`, `--parallel`, `--help`), and proper non-zero exit codes (`1`) on CLI or I/O errors.

---

## Output Screenshots

### 1. CLI Analysis Report & Data Quality Audit

![Console Output](docs/screenshots/console-output.png)

### 2. JUnit 5 Automated Test Run (`mvn clean test`)

![Maven Test Output](docs/screenshots/mvn-clean-test.png)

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
├── docs/
│   └── screenshots/
│       ├── console-output.png
│       └── mvn-clean-test.png
├── reports/
│   └── sales-analysis-report.md
└── src/
    ├── main/
    │   ├── java/com/nextgen/salesanalyzer/
    │   │   ├── app/          # CLI runner (SalesAnalyzerApp) & sample data factory
    │   │   ├── collector/    # Custom parallel-safe SalesAnalysisCollector
    │   │   ├── functional/   # Custom @FunctionalInterface contracts
    │   │   ├── io/           # Generic fault-tolerant CSV stream loader & parser
    │   │   ├── model/        # Immutable Java 17 records & ProductCategory enum
    │   │   ├── report/       # Console & Markdown report formatter
    │   │   ├── repository/   # Generic DataRepository<T, ID> & InMemoryRepository
    │   │   ├── service/      # SalesAnalyzer contract & SalesAnalyzerService
    │   │   └── util/         # GenericStreamUtils (PECS) & shared SalesComparators
    │   └── resources/data/
    │       └── sample-sales.csv
    └── test/
        └── java/com/nextgen/salesanalyzer/
            ├── app/          # SalesAnalyzerAppTest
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
        +and(DataFilter~? super T~ other) DataFilter~T~
        +or(DataFilter~? super T~ other) DataFilter~T~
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
        +saveAll(Collection~? extends T~ items) void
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

    class SalesComparators {
        <<utility>>
        +HIGHEST_TRANSACTION Comparator~SaleTransaction~
        +LOWEST_TRANSACTION Comparator~SaleTransaction~
        +TOP_PRODUCT Comparator~ProductSalesSummary~
        +CATEGORY_BY_REVENUE Comparator~CategorySalesSummary~
    }

    class GenericStreamUtils {
        <<utility>>
        +filter(Collection~? extends T~, DataFilter~? super T~) List~T~
        +map(Collection~? extends T~, MetricExtractor~? super T, ? extends R~) List~R~
        +sort(Collection~? extends T~, Comparator~? super T~) List~T~
        +topN(Collection~? extends T~, Comparator~? super T~, int) List~T~
        +findMax(Collection~? extends T~, Comparator~? super T~) Optional~T~
        +findMin(Collection~? extends T~, Comparator~? super T~) Optional~T~
        +groupBy(Collection~? extends T~, MetricExtractor~? super T, ? extends K~) Map~K, List~T~~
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
        +UNKNOWN_LINE long
        +long lineNumber
        +String rawLine
        +String reason
        +hasKnownLineNumber() boolean
        +withoutLineNumber(String, String) RejectedRecord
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
        +run(String[] args) int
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
    SalesAnalyzerService ..> SalesComparators
    GenericStreamUtils ..> DataFilter
    GenericStreamUtils ..> MetricExtractor
    SalesAnalysisCollector ..> SalesAnalysisReport
    SalesAnalysisCollector ..> SalesComparators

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

Total automated tests: **36 unit tests across 7 test classes** (all dates are generated dynamically relative to `LocalDate.now()` — zero hardcoded expiring dates).

| Test Class | Test Count | Coverage Highlights |
| :--- | ---: | :--- |
| `InMemoryRepositoryTest` | 5 | Save/find, duplicate ID rejection, immutable reads, delete/clear, null guards |
| `GenericStreamUtilsTest` | 6 | Composite `and`/`or`/`negate` filters, mapping, sorting, `topN` edge limits, min/max, `groupBy`, PECS wildcard compatibility |
| `SalesAnalysisCollectorTest` | 7 | Empty/single streams, high & low Z-score outliers, uniform zero-variance data, sequential vs parallel equivalence, invalid parameters |
| `SalesAnalyzerServiceTest` | 6 | Full 6-metric analytics, tie-breaking, empty repository defaults, relative date range filters, service-vs-collector parity (including conflicting product names), invalid input exceptions |
| `CsvStreamLoaderTest` | 4 | Mixed valid/corrupt rows with exact line numbers, header-only & no-header files, bundled dataset verification |
| `SalesReportFormatterTest` | 4 | Empty fallback rendering, Population Std Dev labels, nested Markdown export, unknown line number (`N/A`) formatting, `RejectedRecord` bounds |
| `SalesAnalyzerAppTest` | 4 | Duplicate transaction ID audit (`N/A` line), `--help` exit code `0`, unknown flag & missing input file exit code `1` |
| **Total** | **36** | **Happy paths + edge cases + parity + CLI exit codes** |

---

## Known Limitations

- **Simple CSV Tokenization:** `SaleTransactionCsvParser` uses `split(",", -1)` for lightweight zero-dependency parsing and does not support RFC-4180 quoted commas inside fields (e.g., `"Kurta, Blue"`). Any such row is safely isolated into the **Data Quality & Ingestion Audit** without halting execution.
- **Parallel Stream Overhead on Small Datasets:** The `--parallel` mode demonstrates thread-safe `Collector.combiner()` equivalence; on small datasets (such as the bundled 12-row sample), `ForkJoinPool` coordination makes parallel execution comparable to or slightly slower than sequential execution.
- **In-Memory Processing:** Transactions are held in memory for population standard deviation and Z-score computation.

---

## Generated Analysis Report

Running the application automatically exports the latest Markdown report (including Executive Summary, Top Products, Category-Wise Revenue Share, Pareto 80/20 Concentration, Z-Score Anomalies, and Data Quality Audit) to:

- `reports/sales-analysis-report.md`