package com.fraudreview.simulator;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class LruCacheTest {

    @Test
    void evictsLeastRecentlyInsertedWhenNeverAccessed() {
        LruCache<Integer, String> cache = new LruCache<>(3);
        cache.put(1, "a");
        cache.put(2, "b");
        cache.put(3, "c");
        cache.put(4, "d");

        assertEquals(3, cache.size());
        assertNull(cache.get(1));
        assertEquals(List.of(2, 3, 4), cache.keysFromOldestToNewest());
    }

    @Test
    void getMovesEntryToMostRecentlyUsedSoOldestIsEvicted() {
        LruCache<Integer, String> cache = new LruCache<>(3);
        cache.put(1, "a");
        cache.put(2, "b");
        cache.put(3, "c");
        cache.get(1);

        cache.put(4, "d");

        assertEquals(List.of(3, 1, 4), cache.keysFromOldestToNewest());
        assertNull(cache.get(2));
        assertEquals("a", cache.get(1));
        assertEquals("c", cache.get(3));
        assertEquals("d", cache.get(4));
    }

    @Test
    void putOnExistingKeyCountsAsAccess() {
        LruCache<String, Integer> cache = new LruCache<>(2);
        cache.put("x", 1);
        cache.put("y", 2);
        cache.put("x", 10);
        cache.put("z", 3);

        assertNull(cache.get("y"));
        assertEquals(10, cache.get("x"));
        assertEquals(3, cache.get("z"));
        assertEquals(List.of("x", "z"), cache.keysFromOldestToNewest());
    }

    @Test
    void rejectsNonPositiveCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new LruCache<>(0));
    }
}
