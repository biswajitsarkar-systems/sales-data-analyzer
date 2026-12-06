package com.nextgen.salesanalyzer.repository;

import com.nextgen.salesanalyzer.model.ProductCategory;
import com.nextgen.salesanalyzer.model.SaleTransaction;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryRepositoryTest {

    private InMemoryRepository<SaleTransaction, String> repository;
    private LocalDate today;

    @BeforeEach
    void setUp() {
        repository = new InMemoryRepository<>(SaleTransaction::transactionId);
        today = LocalDate.now();
    }

    @Test
    void saveAndFindById_returnsSavedTransaction() {
        SaleTransaction tx = createTx("TXN-1", "1000.00", 1);
        repository.save(tx);

        Optional<SaleTransaction> found = repository.findById("TXN-1");
        assertTrue(found.isPresent());
        assertEquals(tx, found.get());
        assertEquals(1, repository.count());
        assertTrue(repository.existsById("TXN-1"));
    }

    @Test
    void save_duplicateId_throwsIllegalArgumentException() {
        SaleTransaction tx1 = createTx("TXN-1", "1000.00", 1);
        SaleTransaction tx2 = createTx("TXN-1", "2000.00", 2);
        repository.save(tx1);

        assertThrows(IllegalArgumentException.class, () -> repository.save(tx2));
        assertEquals(1, repository.count());
    }

    @Test
    void saveAll_andFindAll_returnsImmutableListPreservingOrder() {
        SaleTransaction tx1 = createTx("TXN-1", "1000.00", 1);
        SaleTransaction tx2 = createTx("TXN-2", "2000.00", 2);
        repository.saveAll(List.of(tx1, tx2));

        List<SaleTransaction> all = repository.findAll();
        assertEquals(List.of(tx1, tx2), all);
        assertThrows(UnsupportedOperationException.class, () -> all.add(tx1));
    }

    @Test
    void deleteById_andClear_updateRepositoryState() {
        repository.saveAll(List.of(
                createTx("TXN-1", "1000.00", 1),
                createTx("TXN-2", "2000.00", 2)
        ));

        assertTrue(repository.deleteById("TXN-1"));
        assertFalse(repository.deleteById("TXN-999"));
        assertFalse(repository.existsById("TXN-1"));
        assertEquals(1, repository.count());

        repository.clear();
        assertEquals(0, repository.count());
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void nullArguments_throwNullPointerException() {
        assertThrows(NullPointerException.class, () -> new InMemoryRepository<SaleTransaction, String>(null));
        assertThrows(NullPointerException.class, () -> repository.save(null));
        assertThrows(NullPointerException.class, () -> repository.saveAll(null));
        assertThrows(NullPointerException.class, () -> repository.findById(null));
        assertThrows(NullPointerException.class, () -> repository.existsById(null));
        assertThrows(NullPointerException.class, () -> repository.deleteById(null));
    }

    private SaleTransaction createTx(String id, String price, int daysAgo) {
        return new SaleTransaction(
                id, "P-1", "Sample Product", ProductCategory.ELECTRONICS,
                1, new BigDecimal(price), today.minusDays(daysAgo)
        );
    }
}