package com.chordly

import android.content.SharedPreferences
import com.chordly.data.settings.AppSettings
import com.chordly.ui.haptics.HapticsSettings
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AudioSettingsTest {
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
        AppSettings.autoPlayOnBluetoothConnection.value = false
        AppSettings.hapticFeedbackEnabled.value = true
        HapticsSettings.enabled = true
    }

    @Test
    fun `Bluetooth auto-play defaults off and persists its switch`() {
        assertFalse(AppSettings.autoPlayOnBluetoothConnection.value)

        AppSettings.setAutoPlayOnBluetoothConnection(true)
        assertTrue(AppSettings.autoPlayOnBluetoothConnection.value)
        assertTrue(prefs.getBoolean("auto_play_on_bluetooth_connection", false))

        AppSettings.setAutoPlayOnBluetoothConnection(false)
        assertFalse(AppSettings.autoPlayOnBluetoothConnection.value)
        assertFalse(prefs.getBoolean("auto_play_on_bluetooth_connection", true))
    }

    @Test
    fun `haptic switch persists and gates global HapticsSettings`() {
        assertTrue(AppSettings.hapticFeedbackEnabled.value)
        assertTrue(HapticsSettings.enabled)

        AppSettings.setHapticFeedbackEnabled(false)
        assertFalse(AppSettings.hapticFeedbackEnabled.value)
        assertFalse(HapticsSettings.enabled)
        assertFalse(prefs.getBoolean("haptic_feedback_enabled", true))

        AppSettings.setHapticFeedbackEnabled(true)
        assertTrue(AppSettings.hapticFeedbackEnabled.value)
        assertTrue(HapticsSettings.enabled)
        assertTrue(prefs.getBoolean("haptic_feedback_enabled", false))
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

        fun putAll(values: Map<String, Any?>) {
            data.putAll(values)
        }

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
