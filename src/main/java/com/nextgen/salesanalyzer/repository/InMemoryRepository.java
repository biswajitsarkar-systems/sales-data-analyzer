package com.nextgen.salesanalyzer.repository;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

public class InMemoryRepository<T, ID> implements DataRepository<T, ID> {

    private final Map<ID, T> storage = new LinkedHashMap<>();
    private final Function<T, ID> idExtractor;

    public InMemoryRepository(Function<T, ID> idExtractor) {
        this.idExtractor = Objects.requireNonNull(idExtractor, "ID extractor must not be null");
    }

    @Override
    public void save(T item) {
        Objects.requireNonNull(item, "Item must not be null");
        ID id = Objects.requireNonNull(idExtractor.apply(item), "Extracted ID must not be null");
        if (storage.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate entity found for ID: " + id);
        }
        storage.put(id, item);
    }

    @Override
    public void saveAll(Collection<? extends T> items) {
        Objects.requireNonNull(items, "Items collection must not be null");
        for (T item : items) {
            save(item);
        }
    }

    @Override
    public Optional<T> findById(ID id) {
        Objects.requireNonNull(id, "ID must not be null");
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<T> findAll() {
        return List.copyOf(storage.values());
    }

    @Override
    public boolean existsById(ID id) {
        Objects.requireNonNull(id, "ID must not be null");
        return storage.containsKey(id);
    }

    @Override
    public boolean deleteById(ID id) {
        Objects.requireNonNull(id, "ID must not be null");
        return storage.remove(id) != null;
    }

    @Override
    public long count() {
        return storage.size();
    }

    @Override
    public void clear() {
        storage.clear();
    }
}