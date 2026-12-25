package com.chordly

import android.content.SharedPreferences
import com.chordly.auth.AuthStore
import com.chordly.data.settings.migrateLegacyDiscordLogin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscordIdentityMigrationTest {

    @Test
    fun `legacy token is dropped once and the next read keeps it absent`() {
        var token: String? = "legacy-token"
        var profile = "old-user"
        var webSessionCleared = 0
        var drops = 0

        repeat(2) {
            val dropped = migrateLegacyDiscordLogin(
                token = token,
                hasWebIdentity = false,
                clearToken = { token = null },
                clearProfile = { profile = "" },
                clearWebSession = { webSessionCleared++ },
            )
            if (dropped) drops++
        }

        assertEquals(1, drops)
        assertEquals(null, token)
        assertEquals("", profile)
        assertEquals(1, webSessionCleared)
    }

    @Test
    fun `web-identity token is preserved`() {
        var cleared = false
        val dropped = migrateLegacyDiscordLogin(
            token = "web-token",
            hasWebIdentity = true,
            clearToken = { cleared = true },
            clearProfile = { cleared = true },
            clearWebSession = { cleared = true },
        )
        assertFalse(dropped)
        assertFalse(cleared)
    }

    @Test
    fun `no token needs no migration`() {
        var cleared = false
        val dropped = migrateLegacyDiscordLogin(
            token = null,
            hasWebIdentity = false,
            clearToken = { cleared = true },
            clearProfile = { cleared = true },
            clearWebSession = { cleared = true },
        )
        assertFalse(dropped)
        assertFalse(cleared)
    }

    @Test
    fun `saving a token writes the web identity mark and clearing removes it`() {
        val prefs = FakeSharedPreferences()
        val store = AuthStore(prefs)

        store.discordToken = "token"
        assertTrue(store.discordTokenHasWebIdentity)
        assertEquals("token", store.discordToken)

        store.discordToken = null
        assertFalse(store.discordTokenHasWebIdentity)
        assertEquals(null, store.discordToken)
    }

    @Test
    fun `a token saved without the mark reads as legacy`() {
        val prefs = FakeSharedPreferences()
        prefs.edit().putString("discord_token", "old-token").apply()
        val store = AuthStore(prefs)

        assertEquals("old-token", store.discordToken)
        assertFalse(store.discordTokenHasWebIdentity)
    }

    private class FakeSharedPreferences : SharedPreferences {
        private val data = mutableMapOf<String, Any?>()

        override fun getAll(): Map<String, *> = HashMap(data)
        override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue
        @Suppress("UNCHECKED_CAST")
        override fun getStringSet(key: String?, defValues: Set<String>?): Set<String>? =
            data[key] as? Set<String> ?: defValues
        override fun getInt(key: String?, defValue: Int): Int = (data[key] as? Number)?.toInt() ?: defValue
        override fun getLong(key: String?, defValue: Long): Long = (data[key] as? Number)?.toLong() ?: defValue
        override fun getFloat(key: String?, defValue: Float): Float = (data[key] as? Number)?.toFloat() ?: defValue
        override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
        override fun contains(key: String?): Boolean = data.containsKey(key)
        override fun edit(): SharedPreferences.Editor = FakeEditor(this)
        override fun registerOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(
            listener: SharedPreferences.OnSharedPreferenceChangeListener?,
        ) = Unit

        fun putString(key: String, value: String?) {
            if (value == null) data.remove(key) else data[key] = value
        }

        fun putBoolean(key: String, value: Boolean) {
            data[key] = value
        }

        private class FakeEditor(private val prefs: FakeSharedPreferences) : SharedPreferences.Editor {
            private val changes = mutableMapOf<String, Any?>()
            private val removals = mutableSetOf<String>()
            private var clear = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor {
                if (key != null) changes[key] = value
                return this
            }
            override fun putStringSet(key: String?, values: Set<String>?): SharedPreferences.Editor = this
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor = this
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor = this
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor = this
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor {
                if (key != null) changes[key] = value
                return this
            }
            override fun remove(key: String?): SharedPreferences.Editor {
                if (key != null) removals += key
                return this
            }
            override fun clear(): SharedPreferences.Editor {
                clear = true
                return this
            }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clear) prefs.data.clear()
                removals.forEach { prefs.data.remove(it) }
                changes.forEach { (key, value) ->
                    if (value == null) prefs.data.remove(key) else prefs.data[key] = value
                }
            }
        }
    }
}
