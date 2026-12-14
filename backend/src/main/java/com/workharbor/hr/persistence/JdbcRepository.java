package com.workharbor.hr.persistence;

import java.util.List;
import java.util.Optional;

/** Minimal CRUD contract for the app's JdbcClient-backed repositories. */
public interface JdbcRepository<T> {
    <S extends T> S save(S entity);
    <S extends T> List<S> saveAll(Iterable<S> entities);
    Optional<T> findById(String id);
    List<T> findAll();
    boolean existsById(String id);
    long count();
    void deleteById(String id);
    void delete(T entity);
    void deleteAll(Iterable<? extends T> entities);
}
