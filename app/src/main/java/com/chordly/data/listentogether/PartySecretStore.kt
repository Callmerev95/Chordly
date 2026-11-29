package com.chordly.data.listentogether

/**
 * Storage policy for a party secret that must never end up in plaintext.
 *
 * A legacy plaintext value is migrated only after the encrypted write reads
 * back. The legacy copy is removed either way: leaving it behind would defeat
 * the reason for the store. When encryption is unavailable the caller can
 * keep the value live in memory for the current session, but it is not
 * persisted anywhere.
 */
internal class PartySecretStore(
    private val readSecure: () -> String?,
    private val writeSecureVerified: (String) -> Boolean,
    private val clearSecure: () -> Unit,
    private val readLegacy: () -> String?,
    private val removeLegacy: () -> Unit,
    private val generate: (() -> String)? = null,
    private val fallbackToCandidateOnWriteFailure: Boolean = false,
) {

    fun readOrMigrate(): String? {
        readSecure()?.takeIf { it.isNotBlank() }?.let {
            // A stale plaintext copy can survive an interrupted migration.
            removeLegacy()
            return it
        }
        val candidate = readLegacy()?.takeIf { it.isNotBlank() }
            ?: generate?.invoke()?.takeIf { it.isNotBlank() }
            ?: return null
        val verified = writeSecureVerified(candidate)
        removeLegacy()
        return when {
            verified -> candidate
            fallbackToCandidateOnWriteFailure -> candidate
            else -> null
        }
    }

    fun write(value: String?): Boolean {
        if (value == null) {
            clearSecure()
            removeLegacy()
            return true
        }
        val verified = writeSecureVerified(value)
        removeLegacy()
        return verified
    }
}
