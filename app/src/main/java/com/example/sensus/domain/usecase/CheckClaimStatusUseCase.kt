package com.example.sensus.domain.usecase

import com.example.sensus.common.AppError
import com.example.sensus.common.Result
import com.example.sensus.domain.model.ClaimStatus
import com.example.sensus.domain.repository.ClaimsRepository

class CheckClaimStatusUseCase(private val repository: ClaimsRepository) {
    suspend operator fun invoke(claimId: String): Result<ClaimStatus> {
        if (claimId.isBlank()) return Result.Failure(AppError.Validation())
        return repository.getClaimStatus(claimId.trim())
    }
}
