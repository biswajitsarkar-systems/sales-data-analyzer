package com.nextgen.salesanalyzer.io;

import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.SaleTransaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CsvStreamLoaderTest {

    private final LocalDate today = LocalDate.now();
    private final CsvStreamLoader<SaleTransaction> loader =
            new CsvStreamLoader<>(new SaleTransactionCsvParser(), true);

    @Test
    void load_mixedValidAndCorruptRows_separatesRecordsWithExactLineNumbers(@TempDir Path tempDir) throws IOException {
        Path csvFile = tempDir.resolve("mixed-sales.csv");
        String d1 = today.minusDays(1).toString();
        String d2 = today.minusDays(2).toString();

        String content = String.join("\n",
                "transactionId,productId,productName,category,quantity,unitPrice,transactionDate",
                "TXN-1,P-1,4K Monitor,Electronics,2,20000.00," + d1,
                "TXN-2,P-2,Air Fryer,Home-Appliances,1,6500.00," + d2,
                "",
                "TXN-BAD-COLS,P-3,OnlyFiveCols,BOOKS,1",
                "TXN-BAD-QTY,P-4,Bad Qty,BOOKS,-3,500.00," + d1,
                "TXN-BAD-PRICE,P-5,Bad Price,BOOKS,1,abc," + d1,
                "TXN-BAD-CAT,P-6,Bad Category,TOYS,1,500.00," + d1,
                "TXN-BAD-DATE,P-7,Bad Date,BOOKS,1,500.00,31-12-2026"
        );
        Files.writeString(csvFile, content, StandardCharsets.UTF_8);

        LoadResult<SaleTransaction> result = loader.load(csvFile);

        assertEquals(2, result.validCount());
        assertEquals(5, result.rejectedCount());
        assertEquals(7, result.totalProcessed());
        assertTrue(result.hasRejections());

        // Verify category normalization ("Electronics" & "Home-Appliances")
        assertEquals(ProductCategory.ELECTRONICS, result.validRecords().get(0).category());
        assertEquals(ProductCategory.HOME_APPLIANCES, result.validRecords().get(1).category());

        // Verify exact 1-based line numbers for every rejected row (blank line 4 skipped)
        assertEquals(5, result.rejectedRecords().get(0).lineNumber());
        assertEquals(6, result.rejectedRecords().get(1).lineNumber());
        assertEquals(7, result.rejectedRecords().get(2).lineNumber());
        assertEquals(8, result.rejectedRecords().get(3).lineNumber());
        assertEquals(9, result.rejectedRecords().get(4).lineNumber());
    }

    @Test
    void load_headerOnlyFile_returnsEmptyLoadResult(@TempDir Path tempDir) throws IOException {
        Path csvFile = tempDir.resolve("empty.csv");
        Files.writeString(csvFile,
                "transactionId,productId,productName,category,quantity,unitPrice,transactionDate\n",
                StandardCharsets.UTF_8);

        LoadResult<SaleTransaction> result = loader.load(csvFile);

        assertEquals(0, result.validCount());
        assertEquals(0, result.rejectedCount());
        assertFalse(result.hasRejections());
    }

    @Test
    void load_withoutHeader_parsesFirstLineAsData(@TempDir Path tempDir) throws IOException {
        Path csvFile = tempDir.resolve("no-header.csv");
        Files.writeString(csvFile,
                "TXN-1,P-1,Java Book,BOOKS,2,750.00," + today + "\n",
                StandardCharsets.UTF_8);

        CsvStreamLoader<SaleTransaction> noHeaderLoader =
                new CsvStreamLoader<>(new SaleTransactionCsvParser(), false);

        LoadResult<SaleTransaction> result = noHeaderLoader.load(csvFile);
        assertEquals(1, result.validCount());
        assertEquals("TXN-1", result.validRecords().get(0).transactionId());
    }

    @Test
    void loadFromInputStream_bundledSampleDataset_loadsExpectedValidAndRejectedCounts() throws IOException {
        try (InputStream stream = getClass().getResourceAsStream("/data/sample-sales.csv")) {
            assertNotNull(stream, "Bundled sample-sales.csv must exist on classpath");
            LoadResult<SaleTransaction> result = loader.loadFromInputStream(stream);

            assertEquals(12, result.validCount());
            assertEquals(2, result.rejectedCount());
        }
    }
}