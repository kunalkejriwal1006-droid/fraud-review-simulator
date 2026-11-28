package com.fraudreview.simulator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Thread-safe LRU cache backed by {@link LinkedHashMap} with {@code accessOrder=true}.
 * When {@code size() > capacity}, {@link LinkedHashMap#removeEldestEntry} drops the
 * least-recently-accessed entry.
 */
public final class LruCache<K, V> {

    public static final int DEFAULT_CAPACITY = 128;

    private final int capacity;
    private final LinkedHashMap<K, V> map;

    public LruCache() {
        this(DEFAULT_CAPACITY);
    }

    public LruCache(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be at least 1");
        }
        this.capacity = capacity;
        this.map = new LinkedHashMap<>(capacity, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > LruCache.this.capacity;
            }
        };
    }

    public synchronized V get(K key) {
        return map.get(key);
    }

    public synchronized void put(K key, V value) {
        map.put(key, value);
    }

    public synchronized boolean containsKey(K key) {
        return map.containsKey(key);
    }

    public synchronized int size() {
        return map.size();
    }

    public int capacity() {
        return capacity;
    }

    /** Snapshot of keys from least- to most-recently accessed. For tests and debugging. */
    public synchronized List<K> keysFromOldestToNewest() {
        return new ArrayList<>(map.keySet());
    }
}
