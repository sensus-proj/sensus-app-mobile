package com.example.sensus.domain

import com.example.sensus.domain.security.DeviceAuthOutcome
import com.example.sensus.domain.security.DeviceAuthPrompt
import com.example.sensus.domain.security.DeviceAuthenticator
import com.example.sensus.domain.security.runDeviceAuthentication
import com.example.sensus.domain.security.userFacingErrorMessage
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceAuthenticatorTest {

    @Test
    fun nullAuthenticator_failsClosedAsUnavailable() = runTest {
        val outcome = runDeviceAuthentication(null, DeviceAuthPrompt("Confirmar", "Subtítulo"))
        assertEquals(DeviceAuthOutcome.Unavailable, outcome)
        assertNotNull(outcome.userFacingErrorMessage())
        assertTrue(outcome.userFacingErrorMessage()?.contains("PIN") == true)

        val okOutcome = runDeviceAuthentication(DeviceAuthenticator { DeviceAuthOutcome.Authenticated }, DeviceAuthPrompt("QR", "Sub"))
        assertEquals(DeviceAuthOutcome.Authenticated, okOutcome)
        assertNull(okOutcome.userFacingErrorMessage())
    }

    @Test
    fun outcomes_produceExplicitSpanishMessagesWhenDeniedOrUnavailable() = runTest {
        val cancelledAuth = DeviceAuthenticator { DeviceAuthOutcome.Cancelled }
        val cancelled = runDeviceAuthentication(cancelledAuth, DeviceAuthPrompt("QR", "Desbloquear"))
        assertEquals(DeviceAuthOutcome.Cancelled, cancelled)
        assertTrue(cancelled.userFacingErrorMessage()?.contains("cancelada") == true)

        val unavailableAuth = DeviceAuthenticator { DeviceAuthOutcome.Unavailable }
        val unavailable = runDeviceAuthentication(unavailableAuth, DeviceAuthPrompt("QR", "Desbloquear"))
        assertEquals(DeviceAuthOutcome.Unavailable, unavailable)
        assertTrue(unavailable.userFacingErrorMessage()?.contains("PIN") == true)

        val blankError = DeviceAuthOutcome.Error(" ")
        assertTrue(blankError.userFacingErrorMessage()?.contains("No fue posible") == true)
        assertEquals("Fallo hardware", DeviceAuthOutcome.Error("Fallo hardware").userFacingErrorMessage())
    }
}
