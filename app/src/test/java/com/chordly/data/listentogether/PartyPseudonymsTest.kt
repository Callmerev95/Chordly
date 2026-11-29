package com.chordly.data.listentogether

import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PartyPseudonymsTest {

    @Test
    fun `same server and subject stay stable across calls`() {
        val first = PartyPseudonyms.derive("secret", "https://parties.example", "user:a:profile")
        val second = PartyPseudonyms.derive("secret", "HTTPS://Parties.Example:443/", "user:a:profile")
        assertEquals(first, second)
    }

    @Test
    fun `fixed vector pins the HMAC construction`() {
        assertEquals(
            "5d0c42b55601d01f10b7c3d77247eb4b",
            PartyPseudonyms.derive("secret", "https://parties.example", "user:a:profile"),
        )
    }

    @Test
    fun `different servers cannot correlate the same subject`() {
        val a = PartyPseudonyms.derive("secret", "https://a.example", "user:a:profile")
        val b = PartyPseudonyms.derive("secret", "https://b.example", "user:a:profile")
        assertNotEquals(a, b)
    }

    @Test
    fun `different accounts stay distinct on one server`() {
        val a = PartyPseudonyms.derive("secret", "https://a.example", "user:a:profile")
        val b = PartyPseudonyms.derive("secret", "https://a.example", "user:b:profile")
        assertNotEquals(a, b)
    }

    @Test
    fun `the output fits the existing thirty two character wire field`() {
        val value = PartyPseudonyms.derive("secret", "https://a.example", "device:install")
        assertEquals(32, value.length)
    }

    @Test
    fun `two first calls racing load one key`() {
        val calls = AtomicInteger()
        val started = CountDownLatch(1)
        val release = CountDownLatch(1)
        val cache = PartyPseudonymKeyCache {
            calls.incrementAndGet()
            started.countDown()
            release.await(2, TimeUnit.SECONDS)
            "shared-key"
        }
        val pool = Executors.newFixedThreadPool(2)
        try {
            val first = pool.submit<String?> { cache.get() }
            started.await(2, TimeUnit.SECONDS)
            val second = pool.submit<String?> { cache.get() }
            Thread.sleep(50)
            release.countDown()
            assertEquals("shared-key", first.get(2, TimeUnit.SECONDS))
            assertEquals("shared-key", second.get(2, TimeUnit.SECONDS))
            assertEquals("only one key may be created", 1, calls.get())
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun `a failed key read is not cached`() {
        val calls = AtomicInteger()
        val cache = PartyPseudonymKeyCache {
            calls.incrementAndGet()
            null
        }
        assertNull(cache.get())
        assertNull(cache.get())
        assertEquals("a failed read must be retried", 2, calls.get())
    }
}
