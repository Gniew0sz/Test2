package org.example;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;


public class Repository<K, T extends Identifiable<K>> {
    private final Map<K, T> storage = new LinkedHashMap<>();

    public void add(T item) {
        if (item == null) {
            throw new IllegalArgumentException("Item cannot be null.");
        }
        if (storage.containsKey(item.getId())) {
            throw new IllegalArgumentException("Duplicate identifier: " + item.getId());
        }
        storage.put(item.getId(), item);
    }


    public Optional<T> findById(K id) {
        if (id == null) {
            throw new IllegalArgumentException("Identifier cannot be null.");
        }
        return Optional.ofNullable(storage.get(id));
    }


    public boolean removeById(K id) {
        if (id == null) {
            throw new IllegalArgumentException("Identifier cannot be null.");
        }
        return storage.remove(id) != null;
    }


    public List<T> findAll() {
        return Collections.unmodifiableList(new ArrayList<>(storage.values()));
    }


    public int size() {
        return storage.size();
    }
}