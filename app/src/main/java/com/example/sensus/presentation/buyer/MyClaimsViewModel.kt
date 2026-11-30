package com.example.sensus.presentation.buyer

import androidx.lifecycle.viewModelScope
import com.example.sensus.common.Result
import com.example.sensus.domain.model.ClaimStatus
import com.example.sensus.domain.model.ClaimSummary
import com.example.sensus.domain.usecase.CancelClaimUseCase
import com.example.sensus.domain.usecase.GetMyClaimsUseCase
import com.example.sensus.presentation.base.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@HiltViewModel
class MyClaimsViewModel @Inject constructor(
    private val getMyClaims: GetMyClaimsUseCase,
    private val cancelClaim: CancelClaimUseCase? = null
) : MviViewModel<MyClaimsViewState, MyClaimsViewIntent, MyClaimsViewEffect>(MyClaimsViewState()) {
    constructor(getMyClaims: GetMyClaimsUseCase) : this(getMyClaims, null)

    private var loadJob: Job? = null

    override fun processIntent(intent: MyClaimsViewIntent) {
        when (intent) {
            MyClaimsViewIntent.Load -> load()
            is MyClaimsViewIntent.Cancel -> cancel(intent.claimId)
        }
    }

    private fun load() {
        if (loadJob?.isActive == true) return
        updateState { copy(loading = true, error = null) }
        loadJob = viewModelScope.launch {
            when (val result = getMyClaims()) {
                is Result.Success -> updateState { copy(loading = false, loaded = true, claims = result.data.sortedForDisplay()) }
                is Result.Failure -> updateState { copy(loading = false, loaded = true, error = result.error) }
            }
        }
    }

    private fun cancel(claimId: String) {
        val cancelAction = cancelClaim ?: return
        if (viewState.value.cancellingClaimId != null) return
        updateState { copy(cancellingClaimId = claimId, error = null) }
        viewModelScope.launch {
            when (val res = cancelAction(claimId)) {
                is Result.Success -> {
                    updateState {
                        val updated = claims.map {
                            if (it.claimId == claimId) it.copy(status = ClaimStatus.CANCELLED, qrPayload = null) else it
                        }.sortedForDisplay()
                        copy(cancellingClaimId = null, claims = updated)
                    }
                    emitEffect(MyClaimsViewEffect.ClaimCancelled)
                }
                is Result.Failure -> updateState { copy(cancellingClaimId = null, error = res.error) }
            }
        }
    }
}

private val displayStatusOrder = listOf(
    ClaimStatus.ACTIVE,
    ClaimStatus.REDEEMED,
    ClaimStatus.EXPIRED,
    ClaimStatus.CANCELLED,
    ClaimStatus.UNKNOWN
)

private fun List<ClaimSummary>.sortedForDisplay(): List<ClaimSummary> = sortedBy { displayStatusOrder.indexOf(it.status) }
