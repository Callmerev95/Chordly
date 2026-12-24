package com.chordly

import android.content.SharedPreferences
import com.chordly.data.settings.AppSettings
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class LockScreenSettingsTest {
    private lateinit var prefs: FakeSharedPreferences

    @Before
    fun setUp() {
        prefs = FakeSharedPreferences()
        val field = AppSettings::class.java.getDeclaredField("prefs")
        field.isAccessible = true
        field.set(AppSettings, prefs)
    }

    @After
    fun tearDown() {
        AppSettings.lockScreenPlayer.value = false
        AppSettings.lockScreenWhenPaused.value = false
        AppSettings.lockScreenLargeClock.value = true
        AppSettings.lockScreenAnimatedArtwork.value = true
        AppSettings.lockScreenTallArtwork.value = true
        AppSettings.lockScreenQuickActions.value = true
        AppSettings.lockScreenKeepAwake.value = false
    }

    @Test
    fun `lock screen settings default to the documented values`() {
        assertFalse(AppSettings.lockScreenPlayer.value)
        assertFalse(AppSettings.lockScreenWhenPaused.value)
        assertTrue(AppSettings.lockScreenLargeClock.value)
        assertTrue(AppSettings.lockScreenAnimatedArtwork.value)
        assertTrue(AppSettings.lockScreenTallArtwork.value)
        assertTrue(AppSettings.lockScreenQuickActions.value)
        assertFalse(AppSettings.lockScreenKeepAwake.value)
    }

    @Test
    fun `lock screen switches update flows and persist under their keys`() {
        AppSettings.setLockScreenPlayer(true)
        AppSettings.setLockScreenWhenPaused(true)
        AppSettings.setLockScreenLargeClock(false)
        AppSettings.setLockScreenAnimatedArtwork(false)
        AppSettings.setLockScreenTallArtwork(false)
        AppSettings.setLockScreenQuickActions(false)
        AppSettings.setLockScreenKeepAwake(true)

        assertTrue(AppSettings.lockScreenPlayer.value)
        assertTrue(AppSettings.lockScreenWhenPaused.value)
        assertFalse(AppSettings.lockScreenLargeClock.value)
        assertFalse(AppSettings.lockScreenAnimatedArtwork.value)
        assertFalse(AppSettings.lockScreenTallArtwork.value)
        assertFalse(AppSettings.lockScreenQuickActions.value)
        assertTrue(AppSettings.lockScreenKeepAwake.value)

        assertTrue(prefs.getBoolean("lock_screen_player", false))
        assertTrue(prefs.getBoolean("lock_screen_when_paused", false))
        assertFalse(prefs.getBoolean("lock_screen_large_clock", true))
        assertFalse(prefs.getBoolean("lock_screen_animated_artwork", true))
        assertFalse(prefs.getBoolean("lock_screen_tall_artwork", true))
        assertFalse(prefs.getBoolean("lock_screen_quick_actions", true))
        assertTrue(prefs.getBoolean("lock_screen_keep_awake", false))

        AppSettings.setLockScreenPlayer(false)
        AppSettings.setLockScreenWhenPaused(false)
        AppSettings.setLockScreenLargeClock(true)
        AppSettings.setLockScreenAnimatedArtwork(true)
        AppSettings.setLockScreenTallArtwork(true)
        AppSettings.setLockScreenQuickActions(true)
        AppSettings.setLockScreenKeepAwake(false)

        assertFalse(AppSettings.lockScreenPlayer.value)
        assertFalse(prefs.getBoolean("lock_screen_player", true))
        assertFalse(prefs.getBoolean("lock_screen_when_paused", true))
        assertTrue(prefs.getBoolean("lock_screen_large_clock", false))
        assertTrue(prefs.getBoolean("lock_screen_animated_artwork", false))
        assertTrue(prefs.getBoolean("lock_screen_tall_artwork", false))
        assertTrue(prefs.getBoolean("lock_screen_quick_actions", false))
        assertFalse(prefs.getBoolean("lock_screen_keep_awake", true))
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
        override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit
        override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) = Unit

        private class FakeEditor(private val prefs: FakeSharedPreferences) : SharedPreferences.Editor {
            private val pending = mutableMapOf<String, Any?>()
            private val removed = mutableSetOf<String>()
            private var clearAll = false

            override fun putString(key: String?, value: String?): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }
            override fun putStringSet(key: String?, values: Set<String>?): SharedPreferences.Editor {
                if (key != null) pending[key] = values
                return this
            }
            override fun putInt(key: String?, value: Int): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }
            override fun putLong(key: String?, value: Long): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }
            override fun putFloat(key: String?, value: Float): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }
            override fun putBoolean(key: String?, value: Boolean): SharedPreferences.Editor {
                if (key != null) pending[key] = value
                return this
            }
            override fun remove(key: String?): SharedPreferences.Editor {
                if (key != null) removed.add(key)
                return this
            }
            override fun clear(): SharedPreferences.Editor {
                clearAll = true
                return this
            }
            override fun commit(): Boolean {
                apply()
                return true
            }
            override fun apply() {
                if (clearAll) prefs.data.clear()
                removed.forEach { prefs.data.remove(it) }
                prefs.data.putAll(pending)
            }
        }
    }
}
