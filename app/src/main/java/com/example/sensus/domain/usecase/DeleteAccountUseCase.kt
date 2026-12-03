package com.example.sensus.domain.usecase

import com.example.sensus.common.AppError
import com.example.sensus.common.Result
import com.example.sensus.domain.repository.AuthRepository
import com.example.sensus.domain.repository.SessionRepository
import com.example.sensus.domain.security.DeviceIntegrityChecker
import com.example.sensus.domain.security.DeviceIntegrityResult
import com.example.sensus.domain.security.userFacingErrorMessage

class DeleteAccountUseCase(
    private val authRepository: AuthRepository,
    private val sessionRepository: SessionRepository,
    private val integrityChecker: DeviceIntegrityChecker = DeviceIntegrityChecker { DeviceIntegrityResult.Trusted }
) {
    suspend operator fun invoke(password: String): Result<Unit> {
        if (password.isBlank()) {
            return Result.Failure(AppError.Validation("Debes ingresar tu contraseña para confirmar la eliminación."))
        }
        val integrity = integrityChecker.verify()
        if (integrity is DeviceIntegrityResult.Compromised) {
            return Result.Failure(AppError.Forbidden(integrity.userFacingErrorMessage().orEmpty()))
        }

        val result = authRepository.deleteAccount(password)
        if (result is Result.Success) {
            // FT-44 (RF-FT44-04): el backend ya revocó la sesión; no se llama a logout con un token inválido.
            sessionRepository.clearLocalSession()
        }
        return result
    }
}
