package com.sakuraonsen.repository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

/**
 * Implementasi penyimpanan in-memory berbasis map dengan urutan deterministik.
 */
public class InMemoryRepository<T> implements Repository<T> {

    private final Map<String, T> store = Collections.synchronizedMap(new LinkedHashMap<>());
    private final Function<T, String> idExtractor;

    public InMemoryRepository(Function<T, String> idExtractor) {
        if (idExtractor == null) {
            throw new IllegalArgumentException("Fungsi ekstraktor ID tidak boleh kosong.");
        }
        this.idExtractor = idExtractor;
    }

    @Override
    public T save(T entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entitas tidak boleh kosong.");
        }
        String id = idExtractor.apply(entity);
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID entitas tidak boleh kosong saat menyimpan.");
        }
        store.put(id, entity);
        return entity;
    }

    @Override
    public Optional<T> findById(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<T> findAll() {
        synchronized (store) {
            return List.copyOf(new ArrayList<>(store.values()));
        }
    }

    @Override
    public void deleteById(String id) {
        if (id != null) {
            store.remove(id);
        }
    }

    @Override
    public boolean existsById(String id) {
        return id != null && store.containsKey(id);
    }

    @Override
    public long count() {
        return store.size();
    }

    public void clear() {
        store.clear();
    }
}
