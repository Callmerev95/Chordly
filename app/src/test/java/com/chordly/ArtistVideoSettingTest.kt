package com.chordly

import android.content.SharedPreferences
import com.chordly.data.settings.AppSettings
import com.chordly.ui.AndroidAppUiHost
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ArtistVideoSettingTest {
    private lateinit var prefs: FakeSharedPreferences

    @Before
    fun setUp() {
        prefs = FakeSharedPreferences()
        val field = AppSettings::class.java.getDeclaredField("prefs")
        field.isAccessible = true
        field.set(AppSettings, prefs)
        AppSettings.animatedCanvas.value = true
        AppSettings.disableArtistVideo.value = false
    }

    @After
    fun tearDown() {
        AppSettings.animatedCanvas.value = true
        AppSettings.disableArtistVideo.value = false
    }

    @Test
    fun `artist video toggle defaults off and persists`() {
        assertFalse(AppSettings.disableArtistVideo.value)

        AppSettings.setDisableArtistVideo(true)
        assertTrue(AppSettings.disableArtistVideo.value)
        assertTrue(prefs.getBoolean("disable_artist_video", false))

        AppSettings.setDisableArtistVideo(false)
        assertFalse(AppSettings.disableArtistVideo.value)
        assertFalse(prefs.getBoolean("disable_artist_video", true))
    }

    @Test
    fun `artist motion is off while album motion stays allowed`() = runBlocking {
        AppSettings.setDisableArtistVideo(true)

        assertFalse(AndroidAppUiHost.artistMotionAllowed())
        assertNull(AndroidAppUiHost.artistMotion("UC123", "Artist"))
        assertTrue(AndroidAppUiHost.releaseMotionAllowed("Album", "Artist"))

        AppSettings.setDisableArtistVideo(false)
        assertTrue(AndroidAppUiHost.artistMotionAllowed())
        assertFalse(AndroidAppUiHost.releaseMotionAllowed("", "Artist"))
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
                prefs.putAll(pending)
            }
        }
    }
}
