package com.harunarrosyid.smartratedialog

import android.content.SharedPreferences
import androidx.core.content.edit

/**
 * Minimal persistence abstraction so [SmartRateTracker] can be unit-tested on JVM
 * without Android framework dependencies.
 */
interface KeyValueStore {
    fun getInt(key: String, defaultValue: Int): Int
    fun putInt(key: String, value: Int)
    fun getLong(key: String, defaultValue: Long): Long
    fun putLong(key: String, value: Long)
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun clear()
}

/**
 * [KeyValueStore] backed by Android [SharedPreferences].
 */
class SharedPreferencesStore(
    private val preferences: SharedPreferences
) : KeyValueStore {
    override fun getInt(key: String, defaultValue: Int): Int =
        preferences.getInt(key, defaultValue)

    override fun putInt(key: String, value: Int) {
        preferences.edit { putInt(key, value) }
    }

    override fun getLong(key: String, defaultValue: Long): Long =
        preferences.getLong(key, defaultValue)

    override fun putLong(key: String, value: Long) {
        preferences.edit { putLong(key, value) }
    }

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        preferences.getBoolean(key, defaultValue)

    override fun putBoolean(key: String, value: Boolean) {
        preferences.edit { putBoolean(key, value) }
    }

    override fun clear() {
        preferences.edit { clear() }
    }
}
