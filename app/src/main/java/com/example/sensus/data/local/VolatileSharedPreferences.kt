package com.example.sensus.data.local

import android.content.SharedPreferences
import java.util.concurrent.ConcurrentHashMap

/**
 * FT-44 (RNF-FT44-01): almacenamiento **solo en memoria** que sustituye a [SecurePreferences] cuando el Keystore
 * no está disponible. Nunca escribe en disco: los tokens y la clave de SQLCipher no pueden quedar en texto plano.
 * La sesión dura lo que el proceso; al reiniciar, el usuario vuelve a iniciar sesión y la base local (solo caché)
 * se recrea vacía por [com.example.sensus.data.local.db.DatabaseFactory].
 */
internal class VolatileSharedPreferences : SharedPreferences {
    private val data = ConcurrentHashMap<String, Any>()
    private val listeners = mutableSetOf<SharedPreferences.OnSharedPreferenceChangeListener>()

    override fun getAll(): MutableMap<String, *> = HashMap(data)
    override fun getString(key: String?, defValue: String?): String? = data[key] as? String ?: defValue

    @Suppress("UNCHECKED_CAST")
    override fun getStringSet(key: String?, defValues: MutableSet<String>?): MutableSet<String>? = (data[key] as? Set<String>)?.toMutableSet() ?: defValues

    override fun getInt(key: String?, defValue: Int): Int = data[key] as? Int ?: defValue
    override fun getLong(key: String?, defValue: Long): Long = data[key] as? Long ?: defValue
    override fun getFloat(key: String?, defValue: Float): Float = data[key] as? Float ?: defValue
    override fun getBoolean(key: String?, defValue: Boolean): Boolean = data[key] as? Boolean ?: defValue
    override fun contains(key: String?): Boolean = key != null && data.containsKey(key)

    override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        if (listener != null) synchronized(listeners) { listeners.add(listener) }
    }

    override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
        if (listener != null) synchronized(listeners) { listeners.remove(listener) }
    }

    override fun edit(): SharedPreferences.Editor = VolatileEditor()

    private inner class VolatileEditor : SharedPreferences.Editor {
        private val pending = mutableMapOf<String, Any?>()
        private var clearFirst = false

        override fun putString(key: String, value: String?) = apply { pending[key] = value }
        override fun putStringSet(key: String, values: MutableSet<String>?) = apply { pending[key] = values?.toSet() }
        override fun putInt(key: String, value: Int) = apply { pending[key] = value }
        override fun putLong(key: String, value: Long) = apply { pending[key] = value }
        override fun putFloat(key: String, value: Float) = apply { pending[key] = value }
        override fun putBoolean(key: String, value: Boolean) = apply { pending[key] = value }
        override fun remove(key: String) = apply { pending[key] = null }
        override fun clear() = apply { clearFirst = true }

        override fun commit(): Boolean {
            apply()
            return true
        }

        override fun apply() {
            val changed: List<String>
            synchronized(data) {
                if (clearFirst) data.clear()
                pending.forEach { (key, value) -> if (value == null) data.remove(key) else data[key] = value }
                changed = pending.keys.toList()
            }
            val snapshot = synchronized(listeners) { listeners.toList() }
            changed.forEach { key -> snapshot.forEach { it.onSharedPreferenceChanged(this@VolatileSharedPreferences, key) } }
        }
    }
}
