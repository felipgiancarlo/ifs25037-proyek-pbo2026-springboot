package org.delcom.ifs25037springbootsmartcanteen.adapter.repository;

import org.delcom.ifs25037springbootsmartcanteen.domain.repository.IRepository;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

public abstract class InMemoryRepository<T> implements IRepository<T, Integer> {
    protected final Map<Integer, T> storage = new LinkedHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger(1);

    protected abstract Integer extractId(T entity);

    protected abstract T assignId(T entity, Integer newId);

    @Override
    public synchronized T save(T entity) {
        Integer existingId = extractId(entity);
        if (existingId == null) {
            Integer nextId = sequence.getAndIncrement();
            T saved = assignId(entity, nextId);
            storage.put(nextId, saved);
            return saved;
        }
        storage.put(existingId, entity);
        return entity;
    }

    @Override
    public synchronized Optional<T> findById(Integer id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public synchronized List<T> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public synchronized void deleteById(Integer id) {
        storage.remove(id);
    }
}
