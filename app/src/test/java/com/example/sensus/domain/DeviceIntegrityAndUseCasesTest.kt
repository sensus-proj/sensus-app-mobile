package com.example.sensus.domain

import com.example.sensus.common.AppError
import com.example.sensus.common.Result
import com.example.sensus.domain.repository.AuthRepository
import com.example.sensus.domain.repository.ClaimsRepository
import com.example.sensus.domain.repository.SessionRepository
import com.example.sensus.domain.security.DeviceIntegrityChecker
import com.example.sensus.domain.security.DeviceIntegrityResult
import com.example.sensus.domain.security.IntegritySignal
import com.example.sensus.domain.security.userFacingErrorMessage
import com.example.sensus.domain.usecase.DeleteAccountUseCase
import com.example.sensus.domain.usecase.RedeemClaimUseCase
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceIntegrityAndUseCasesTest {

    @Test
    fun `trusted result returns null error message while compromised returns user facing message`() {
        assertNull(DeviceIntegrityResult.Trusted.userFacingErrorMessage())
        val compromised = DeviceIntegrityResult.Compromised(setOf(IntegritySignal.ROOT_BINARY))
        assertNotNull(compromised.userFacingErrorMessage())
        assertTrue(compromised.userFacingErrorMessage()!!.contains("integridad comprometida"))
    }

    @Test
    fun `deleteAccountUseCase blocks deletion when device integrity is compromised`() = runTest {
        val authRepo = mockk<AuthRepository>(relaxed = true)
        val sessionRepo = mockk<SessionRepository>(relaxed = true)
        val compromised = DeviceIntegrityChecker {
            DeviceIntegrityResult.Compromised(setOf(IntegritySignal.HOOKING_FRAMEWORK))
        }
        val useCase = DeleteAccountUseCase(authRepo, sessionRepo, compromised)

        val result = useCase("ValidPass123!")

        assertTrue(result is Result.Failure)
        val failure = result as Result.Failure
        assertTrue(failure.error is AppError.Forbidden)
        assertEquals(
            "Por seguridad, esta acción no está disponible en dispositivos con integridad comprometida o modificada.",
            failure.error.message
        )
        coVerify(exactly = 0) { authRepo.deleteAccount(any()) }
        coVerify(exactly = 0) { sessionRepo.clearLocalSession() }
    }

    @Test
    fun `redeemClaimUseCase blocks redemption when device integrity is compromised`() = runTest {
        val claimsRepo = mockk<ClaimsRepository>(relaxed = true)
        val compromised = DeviceIntegrityChecker {
            DeviceIntegrityResult.Compromised(setOf(IntegritySignal.PLAY_INTEGRITY_FAILED))
        }
        val useCase = RedeemClaimUseCase(claimsRepo, compromised)

        val result = useCase("CODE-123")

        assertTrue(result is Result.Failure)
        val failure = result as Result.Failure
        assertTrue(failure.error is AppError.Forbidden)
        coVerify(exactly = 0) { claimsRepo.redeemClaim(any()) }
    }
}
