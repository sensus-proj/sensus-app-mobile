package com.example.sensus.domain.usecase

import com.example.sensus.common.AppError
import com.example.sensus.common.Result
import com.example.sensus.domain.repository.ClaimsRepository

class CancelClaimUseCase(private val repository: ClaimsRepository) {
    suspend operator fun invoke(claimId: String): Result<Unit> {
        if (claimId.isBlank()) return Result.Failure(AppError.Validation())
        return repository.cancelClaim(claimId.trim())
    }
}
