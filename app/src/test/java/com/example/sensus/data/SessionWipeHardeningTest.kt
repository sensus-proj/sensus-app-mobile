package com.example.sensus.data

import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ApplicationInfo
import com.example.sensus.data.local.SecurePreferences
import com.example.sensus.data.local.SessionType
import com.example.sensus.data.local.VolatileSharedPreferences
import com.example.sensus.data.local.db.dao.UserSessionDao
import com.example.sensus.data.repository.LocalSessionWipe
import com.example.sensus.data.repository.SessionRepositoryImpl
import com.example.sensus.data.security.AndroidDeviceIntegrityChecker
import com.example.sensus.domain.security.DeviceIntegrityResult
import com.example.sensus.domain.security.IntegritySignal
import io.mockk.every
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

    @Test
    fun `sessionRepository never activates a session without a valid JWT token`() = runTest {
        val secure = SecurePreferences(VolatileSharedPreferences())
        secure.saveSessionType(SessionType.REGISTERED)
        secure.saveUserSession("Ana", "ana@sensus.app")

        val repository = SessionRepositoryImpl(securePreferences = secure)
        repository.syncSession()

        assertFalse(repository.sessionState.value.isSessionActive)
        assertFalse(repository.sessionState.value.isGuest)
        assertNull(repository.sessionState.value.activeEmail)
    }

    @Test
    fun `securePreferences stores terms and location flags and wipes terms on clearAll`() = runTest {
        val secure = SecurePreferences(VolatileSharedPreferences())
        val repository = SessionRepositoryImpl(securePreferences = secure)
        secure.saveString(SecurePreferences.KEY_DB_PASSPHRASE, "db-key")

        repository.setLocationPermission(true)
        repository.setTermsAccepted(true)
        assertTrue(repository.sessionState.value.hasLocationPermission)
        assertTrue(repository.sessionState.value.hasAcceptedTerms)

        secure.clearAll()
        repository.syncSession()
        assertTrue(repository.sessionState.value.hasLocationPermission)
        assertFalse(repository.sessionState.value.hasAcceptedTerms)
        assertEquals("db-key", secure.getString(SecurePreferences.KEY_DB_PASSPHRASE))
    }

    @Test
    fun `androidDeviceIntegrityChecker flags debuggable release and failed play integrity`() = runTest {
        val appInfo = ApplicationInfo().apply { flags = ApplicationInfo.FLAG_DEBUGGABLE }
        val context = mockk<Context> { every { applicationInfo } returns appInfo }
        val checker = AndroidDeviceIntegrityChecker(
            context = context,
            isDebugBuild = false,
            playIntegrityProvider = { false },
            isDebuggerAttached = { true }
        )

        val result = checker.verify()

        assertTrue(result is DeviceIntegrityResult.Compromised)
        val signals = (result as DeviceIntegrityResult.Compromised).signals
        assertTrue(IntegritySignal.DEBUGGABLE_RELEASE in signals)
        assertTrue(IntegritySignal.DEBUGGER_ATTACHED in signals)
        assertTrue(IntegritySignal.PLAY_INTEGRITY_FAILED in signals)
    }
}
