package com.chordly.playback.smart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BoundedLruCacheTest {
    @Test
    fun `evicts least recently used entry past capacity`() {
        val evicted = ArrayList<String>()
        val cache = BoundedLruCache<String, String>(2) { evicted += it }

        cache["a"] = "one"
        cache["b"] = "two"
        assertEquals("one", cache["a"])
        cache["c"] = "three"

        assertEquals(listOf("b"), evicted)
        assertNull(cache["b"])
        assertEquals("one", cache["a"])
        assertEquals("three", cache["c"])
        assertEquals(2, cache.size())
    }

    @Test
    fun `putIfAbsent keeps existing value without eviction`() {
        val evicted = ArrayList<String>()
        val cache = BoundedLruCache<String, String>(1) { evicted += it }

        cache["a"] = "one"
        assertEquals("one", cache.putIfAbsent("a", "again"))
        assertEquals("one", cache["a"])
        assertEquals(emptyList<String>(), evicted)
        assertEquals(1, cache.size())
    }
}
