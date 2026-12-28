package com.swordfish.lemuroid.app.flint

import android.content.SharedPreferences
import java.util.concurrent.ConcurrentHashMap

/**
 * The shared preferences file is multi-process, and a value written with apply() can take a moment before
 * a read in the same process returns it. Then a switch flipped in Settings showed its old position until the
 * page was drawn again. This wrapper remembers each value it writes for a few seconds and answers reads from
 * that first, so a row shows its new value at once. Values written by the game's process are read from the
 * file as before, once the few seconds are over.
 */
class FreshPrefs(private val base: SharedPreferences) : SharedPreferences by base {
    private class Entry(val value: Any?, val at: Long)

    private val recent = ConcurrentHashMap<String, Entry>()
    private val removed = Any()

    private fun fresh(key: String?): Entry? {
        if (key == null) return null
        val e = recent[key] ?: return null
        return if (System.currentTimeMillis() - e.at < 4000) e else null.also { recent.remove(key) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T> read(
        key: String?,
        default: T,
        real: () -> T,
    ): T {
        val e = fresh(key) ?: return real()
        return if (e.value === removed) default else (e.value as? T) ?: real()
    }

    override fun getBoolean(
        key: String?,
        defValue: Boolean,
    ) = read(key, defValue) { base.getBoolean(key, defValue) }

    override fun getInt(
        key: String?,
        defValue: Int,
    ) = read(key, defValue) { base.getInt(key, defValue) }

    override fun getLong(
        key: String?,
        defValue: Long,
    ) = read(key, defValue) { base.getLong(key, defValue) }

    override fun getFloat(
        key: String?,
        defValue: Float,
    ) = read(key, defValue) { base.getFloat(key, defValue) }

    override fun getString(
        key: String?,
        defValue: String?,
    ): String? = read(key, defValue) { base.getString(key, defValue) }

    override fun getStringSet(
        key: String?,
        defValues: MutableSet<String>?,
    ): MutableSet<String>? = read(key, defValues) { base.getStringSet(key, defValues) }

    override fun contains(key: String?): Boolean {
        val e = fresh(key) ?: return base.contains(key)
        return e.value !== removed
    }

    /** All of them, with what was written a moment ago (a backup made right after a change). */
    override fun getAll(): MutableMap<String, *> {
        val all = HashMap<String, Any?>(base.all)
        recent.keys.toList().forEach { k -> fresh(k)?.let { e -> if (e.value === removed) all.remove(k) else all[k] = e.value } }
        return all
    }

    override fun edit(): SharedPreferences.Editor = Editor(base.edit())

    private inner class Editor(private val e: SharedPreferences.Editor) : SharedPreferences.Editor by e {
        private val pending = HashMap<String, Any?>()

        private fun put(
            key: String?,
            v: Any?,
        ): SharedPreferences.Editor {
            if (key != null) pending[key] = v
            return this
        }

        override fun putBoolean(
            key: String?,
            value: Boolean,
        ) = put(key, value).also { e.putBoolean(key, value) }

        override fun putInt(
            key: String?,
            value: Int,
        ) = put(key, value).also { e.putInt(key, value) }

        override fun putLong(
            key: String?,
            value: Long,
        ) = put(key, value).also { e.putLong(key, value) }

        override fun putFloat(
            key: String?,
            value: Float,
        ) = put(key, value).also { e.putFloat(key, value) }

        override fun putString(
            key: String?,
            value: String?,
        ) = put(key, value ?: removed).also { e.putString(key, value) }

        override fun putStringSet(
            key: String?,
            values: MutableSet<String>?,
        ) = put(key, values?.toMutableSet() ?: removed).also { e.putStringSet(key, values) }

        override fun remove(key: String?) = put(key, removed).also { e.remove(key) }

        private fun remember() {
            val now = System.currentTimeMillis()
            pending.forEach { (k, v) -> recent[k] = Entry(v, now) }
            pending.clear()
        }

        override fun apply() {
            remember()
            e.apply()
        }

        override fun commit(): Boolean {
            remember()
            return e.commit()
        }
    }

    companion object {
        @Volatile private var instance: FreshPrefs? = null

        fun of(base: SharedPreferences): FreshPrefs = instance ?: synchronized(this) { instance ?: FreshPrefs(base).also { instance = it } }
    }
}
