package com.sakuraonsen.repository;

import java.util.List;
import java.util.Optional;

/**
 * Kontrak umum penyimpanan entitas untuk memudahkan pergantian ke database di fase berikutnya.
 */
public interface Repository<T> {

    T save(T entity);

    Optional<T> findById(String id);

    List<T> findAll();

    void deleteById(String id);

    boolean existsById(String id);

    long count();
}
