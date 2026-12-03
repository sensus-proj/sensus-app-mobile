package com.example.sensus.domain.usecase

import com.example.sensus.common.AppError
import com.example.sensus.common.Result
import com.example.sensus.domain.model.ClaimRedemption
import com.example.sensus.domain.repository.ClaimsRepository
import com.example.sensus.domain.security.DeviceIntegrityChecker
import com.example.sensus.domain.security.DeviceIntegrityResult
import com.example.sensus.domain.security.userFacingErrorMessage

class RedeemClaimUseCase(
    private val repository: ClaimsRepository,
    private val integrityChecker: DeviceIntegrityChecker = DeviceIntegrityChecker { DeviceIntegrityResult.Trusted }
) {
    suspend operator fun invoke(code: String): Result<ClaimRedemption> {
        if (code.isBlank()) return Result.Failure(AppError.Validation())
        val integrity = integrityChecker.verify()
        if (integrity is DeviceIntegrityResult.Compromised) {
            return Result.Failure(AppError.Forbidden(integrity.userFacingErrorMessage().orEmpty()))
        }
        return repository.redeemClaim(code.trim())
    }
}
