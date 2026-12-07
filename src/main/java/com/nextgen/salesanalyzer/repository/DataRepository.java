package com.nextgen.salesanalyzer.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DataRepository<T, ID> {

    void save(T item);

    void saveAll(Collection<? extends T> items);

    Optional<T> findById(ID id);

    List<T> findAll();

    boolean existsById(ID id);

    boolean deleteById(ID id);

    long count();

    void clear();
}