package com.example.sensus.data

import android.content.SharedPreferences
import com.example.sensus.data.local.SecurePreferences
import com.example.sensus.data.local.VolatileSharedPreferences
import com.example.sensus.data.local.db.dao.UserSessionDao
import com.example.sensus.data.repository.LocalSessionWipe
import com.example.sensus.data.repository.SessionRepositoryImpl
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** FT-44: borrado local completo (RF-FT44-02, RF-FT44-03) y almacenamiento volátil sin disco (RF-FT44-01). */
class SessionWipeHardeningTest {

    @Test
    fun `clearLocalSession wipes every Room table and the push token`() = runTest {
        val prefs = mockk<SecurePreferences>(relaxed = true)
        val userSessionDao = mockk<UserSessionDao>(relaxed = true)
        var tablesWiped = 0
        var pushTokenDeleted = 0
        val repository = SessionRepositoryImpl(
            securePreferences = prefs,
            userSessionDao = { userSessionDao }
        ).apply {
            localWipe = LocalSessionWipe(
                clearAllLocalTables = { tablesWiped++ },
                deletePushToken = { pushTokenDeleted++ }
            )
        }

        repository.clearLocalSession()

        assertEquals(1, tablesWiped)
        assertEquals(1, pushTokenDeleted)
        verify(exactly = 1) { prefs.clearAll() }
        // Con el borrado total disponible no se recurre a la limpieza parcial por DAO.
        verify(exactly = 0) { userSessionDao.clearSession() }
    }

    @Test
    fun `clearLocalSession still wipes credentials when the database cannot be opened`() = runTest {
        val prefs = mockk<SecurePreferences>(relaxed = true)
        var pushTokenDeleted = false
        val repository = SessionRepositoryImpl(
            securePreferences = prefs
        ).apply {
            localWipe = LocalSessionWipe(
                clearAllLocalTables = { throw IllegalStateException("base ilegible") },
                deletePushToken = { pushTokenDeleted = true }
            )
        }

        repository.clearLocalSession()

        verify(exactly = 1) { prefs.clearAll() }
        assertTrue(pushTokenDeleted)
    }

    @Test
    fun `volatile preferences keep values only in memory and honour clear and remove`() {
        val volatile: SharedPreferences = VolatileSharedPreferences()
        val secure = SecurePreferences(volatile)

        secure.saveAuthToken("token")
        secure.refreshToken = "refresh"
        secure.saveString(SecurePreferences.KEY_DB_PASSPHRASE, "clave")
        assertEquals("token", secure.getAuthToken())

        secure.refreshToken = null
        assertNull(secure.refreshToken)

        secure.clearAll()
        assertNull(secure.getAuthToken())
        assertEquals("clave", secure.getString(SecurePreferences.KEY_DB_PASSPHRASE))
        assertFalse(volatile.contains("key_auth_token"))
    }

    @Test
    fun `volatile preferences notify listeners of changed keys`() {
        val volatile = VolatileSharedPreferences()
        val changed = mutableListOf<String?>()
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key -> changed += key }
        volatile.registerOnSharedPreferenceChangeListener(listener)

        volatile.edit().putInt("radio", 2000).putBoolean("abierto", true).apply()
        volatile.unregisterOnSharedPreferenceChangeListener(listener)
        volatile.edit().putInt("radio", 1000).commit()

        assertEquals(setOf("radio", "abierto"), changed.toSet())
        assertEquals(1000, volatile.getInt("radio", 0))
        assertTrue(volatile.getBoolean("abierto", false))
    }
}
