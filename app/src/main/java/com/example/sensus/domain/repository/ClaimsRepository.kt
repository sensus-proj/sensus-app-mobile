package com.example.sensus.domain.repository

import com.example.sensus.common.Result
import com.example.sensus.domain.model.CartItem
import com.example.sensus.domain.model.ClaimRedemption
import com.example.sensus.domain.model.ClaimStatus
import com.example.sensus.domain.model.ClaimSummary
import com.example.sensus.domain.model.OfferClaim

interface ClaimsRepository {
    suspend fun restoreClaim(offerId: String): Result<OfferClaim>
    suspend fun createClaim(offerId: String): Result<OfferClaim>
    suspend fun createCartClaim(items: List<CartItem>): Result<OfferClaim> = items.firstOrNull()?.let { createClaim(it.offer.id) }
        ?: Result.Failure(com.example.sensus.common.AppError.Validation("Agrega al menos un producto."))
    suspend fun redeemClaim(code: String): Result<ClaimRedemption>
    suspend fun cancelClaim(claimId: String): Result<Unit> = Result.Success(Unit)
    suspend fun getMyClaims(): Result<List<ClaimSummary>>
    suspend fun getClaimStatus(claimId: String): Result<ClaimStatus> = Result.Success(ClaimStatus.ACTIVE)
}
