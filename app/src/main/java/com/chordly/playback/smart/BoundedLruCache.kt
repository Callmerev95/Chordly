package com.chordly.playback.smart

/**
 * A small access-ordered LRU map, safe to read from the playback thread while
 * the analysis executor writes. Bounds what AutoMix keeps in memory between
 * transitions; the same result is still on disk through [AnalysisStore].
 */
internal class BoundedLruCache<K : Any, V : Any>(
    private val maxEntries: Int,
    private val onEvict: (K) -> Unit = {},
) {
    init {
        require(maxEntries > 0) { "maxEntries must be positive" }
    }

    private val lock = Any()
    private val map = LinkedHashMap<K, V>(16, 0.75f, true)

    operator fun get(key: K): V? = synchronized(lock) { map[key] }

    operator fun set(key: K, value: V) {
        val evicted = synchronized(lock) { putLocked(key, value) }
        if (evicted != null) onEvict(evicted)
    }

    fun putIfAbsent(key: K, value: V): V? {
        var evicted: K? = null
        val existing = synchronized(lock) {
            map[key]?.let { return@synchronized it }
            evicted = putLocked(key, value)
            null
        }
        evicted?.let(onEvict)
        return existing
    }

    private fun putLocked(key: K, value: V): K? {
        val had = map.containsKey(key)
        val oldest = if (!had && map.size >= maxEntries) map.entries.iterator().next() else null
        if (oldest != null) map.remove(oldest.key)
        map[key] = value
        return oldest?.key
    }

    fun containsKey(key: K): Boolean = synchronized(lock) { map.containsKey(key) }

    fun remove(key: K): V? = synchronized(lock) { map.remove(key) }

    fun clear() = synchronized(lock) { map.clear() }

    fun size(): Int = synchronized(lock) { map.size }
}
