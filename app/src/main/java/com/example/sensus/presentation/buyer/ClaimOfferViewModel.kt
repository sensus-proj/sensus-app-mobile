package com.example.sensus.presentation.buyer

import androidx.lifecycle.viewModelScope
import com.example.sensus.common.Result
import com.example.sensus.domain.model.CartItem
import com.example.sensus.domain.model.ClaimStatus
import com.example.sensus.domain.model.ClaimsSessionIdentity
import com.example.sensus.domain.model.OfferClaim
import com.example.sensus.domain.repository.CartRepository
import com.example.sensus.domain.repository.SessionRepository
import com.example.sensus.domain.usecase.CancelClaimUseCase
import com.example.sensus.domain.usecase.CheckClaimStatusUseCase
import com.example.sensus.domain.usecase.CreateClaimUseCase
import com.example.sensus.domain.usecase.RestoreClaimUseCase
import com.example.sensus.presentation.base.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@HiltViewModel
class ClaimOfferViewModel @Inject constructor(
    private val action: CreateClaimUseCase,
    sessions: SessionRepository,
    private val cartRepository: CartRepository,
    private val restore: RestoreClaimUseCase,
    private val checkClaimStatus: CheckClaimStatusUseCase? = null,
    private val cancelClaim: CancelClaimUseCase? = null
) : MviViewModel<ClaimOfferViewState, ClaimOfferViewIntent, ClaimOfferViewEffect>(ClaimOfferViewState()) {
    constructor(
        action: CreateClaimUseCase,
        sessions: SessionRepository,
        cartRepository: CartRepository,
        restore: RestoreClaimUseCase
    ) : this(action, sessions, cartRepository, restore, null, null)

    constructor(
        action: CreateClaimUseCase,
        sessions: SessionRepository,
        cartRepository: CartRepository,
        restore: RestoreClaimUseCase,
        checkClaimStatus: CheckClaimStatusUseCase?
    ) : this(action, sessions, cartRepository, restore, checkClaimStatus, null)

    private var requestJob: Job? = null
    private var statusJob: Job? = null
    private val confirmedClaims = mutableMapOf<String, OfferClaim>()
    private val confirmedStatuses = mutableMapOf<String, ClaimStatus>()
    private val expectedClaims = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            sessions.sessionState.map(ClaimsSessionIdentity::from).distinctUntilChanged().drop(1).collect {
                requestJob?.cancel()
                statusJob?.cancel()
                confirmedClaims.clear()
                confirmedStatuses.clear()
                expectedClaims.clear()
                updateState { ClaimOfferViewState() }
            }
        }
    }

    override fun processIntent(intent: ClaimOfferViewIntent) {
        when (intent) {
            is ClaimOfferViewIntent.Initialize -> initialize(intent.offerId, intent.expectExisting, intent.items)
            is ClaimOfferViewIntent.Submit -> submit(intent.value, intent.items)
            is ClaimOfferViewIntent.RefreshStatus -> refreshClaimStatus(intent.claimId)
            is ClaimOfferViewIntent.Cancel -> cancelActiveClaim(intent.claimId)
            is ClaimOfferViewIntent.ClearStaleClaim -> clearStaleClaim(intent.clearConfirmedCache)
        }
    }

    private fun clearStaleClaim(clearConfirmedCache: Boolean) {
        if (clearConfirmedCache) {
            confirmedClaims.clear()
            confirmedStatuses.clear()
            expectedClaims.clear()
        }
        val current = viewState.value
        val terminalUnconfirmed = current.isTerminal && confirmedClaims[current.offerId] == null
        if (clearConfirmedCache || current.isCancelled || terminalUnconfirmed) {
            requestJob?.cancel()
            statusJob?.cancel()
            updateState { ClaimOfferViewState() }
        }
    }

    private fun initialize(offerId: String, expectExisting: Boolean, items: List<CartItem>) {
        if (expectExisting) expectedClaims.add(offerId)
        val current = viewState.value
        if (current.offerId == offerId && !shouldResetSameOffer(current, offerId, expectExisting, items)) {
            updateSameOfferState(offerId, expectExisting, items)
            restoreIfUnconfirmed(offerId, expectExisting)
            return
        }
        requestJob?.cancel()
        statusJob?.cancel()
        updateState {
            ClaimOfferViewState(
                offerId = offerId,
                items = items,
                expectExisting = offerId in expectedClaims,
                result = confirmedClaims[offerId],
                claimStatus = confirmedStatuses[offerId] ?: ClaimStatus.ACTIVE
            )
        }
        restoreIfUnconfirmed(offerId, offerId in expectedClaims)
    }

    private fun shouldResetSameOffer(current: ClaimOfferViewState, offerId: String, expectExisting: Boolean, items: List<CartItem>): Boolean = when {
        confirmedClaims[offerId] != null -> false
        current.isCancelled -> true
        expectExisting -> false
        current.isTerminal -> true
        else -> items.isNotEmpty() && items != current.items
    }

    private fun restoreIfUnconfirmed(offerId: String, shouldRestore: Boolean) {
        val alreadyRunning = requestJob?.isActive == true
        if (shouldRestore && confirmedClaims[offerId] == null && !alreadyRunning) {
            restoreExisting(offerId)
        }
    }

    private fun updateSameOfferState(offerId: String, expectExisting: Boolean, items: List<CartItem>) {
        if (offerId !in expectedClaims && items.isEmpty()) return
        updateState {
            copy(expectExisting = expectExisting || (offerId in expectedClaims), items = items.ifEmpty { this.items })
        }
    }

    private fun restoreExisting(offerId: String) {
        requestJob?.cancel()
        requestJob = viewModelScope.launch {
            updateState { copy(loading = true) }
            val restored = restore(offerId)
            ensureActive()
            when (restored) {
                is Result.Success -> {
                    confirmedClaims[offerId] = restored.data
                    updateState { copy(loading = false, result = restored.data) }
                }
                is Result.Failure -> updateState { copy(loading = false, error = restored.error) }
            }
        }
    }

    private fun submit(value: String, items: List<CartItem>) {
        val mismatchOffer = viewState.value.offerId != null && viewState.value.offerId != value
        if (!viewState.value.canSubmit || confirmedClaims.containsKey(value) || mismatchOffer) return
        val activeItems = items.ifEmpty { viewState.value.items }
        val isCartBatch = activeItems.size > 1 || (activeItems.singleOrNull()?.quantity ?: 1) > 1
        updateState { copy(offerId = value, items = activeItems, loading = true, error = null) }
        requestJob = viewModelScope.launch {
            val response = if (isCartBatch) action(activeItems) else action(value)
            ensureActive()
            handleSubmitResponse(value, isCartBatch, activeItems, response)
        }
    }

    private fun handleSubmitResponse(value: String, isCartBatch: Boolean, activeItems: List<CartItem>, response: Result<OfferClaim>) {
        when (response) {
            is Result.Success -> {
                releaseReservedUnits(isCartBatch, activeItems, response.data.offerId)
                confirmedClaims[value] = response.data
                updateState { copy(loading = false, result = response.data) }
                emitEffect(ClaimOfferViewEffect.Confirmed(value))
            }
            is Result.Failure -> updateState { copy(loading = false, error = response.error) }
        }
    }

    private fun releaseReservedUnits(isCartBatch: Boolean, activeItems: List<CartItem>, fallbackOfferId: String) {
        if (!isCartBatch) {
            cartRepository.removeReservedUnit(fallbackOfferId)
            return
        }
        activeItems.forEach { item ->
            repeat(item.quantity.coerceAtLeast(1)) { cartRepository.removeReservedUnit(item.offer.id) }
        }
    }

    private fun refreshClaimStatus(claimId: String) {
        val statusChecker = checkClaimStatus ?: return
        val currentState = viewState.value
        val activeOfferId = currentState.offerId ?: return
        val sameClaim = currentState.result?.claimId == claimId
        if (!sameClaim || currentState.isTerminal || statusJob?.isActive == true) return
        statusJob = viewModelScope.launch {
            val res = statusChecker(claimId)
            ensureActive()
            applyPolledClaimStatus(claimId, activeOfferId, res)
        }
    }

    private fun applyPolledClaimStatus(claimId: String, offerId: String, result: Result<ClaimStatus>) {
        val status = (result as? Result.Success)?.data ?: return
        if (viewState.value.result?.claimId == claimId && status != ClaimStatus.ACTIVE) {
            confirmedStatuses[offerId] = status
            updateState { copy(claimStatus = status) }
        }
    }

    private fun cancelActiveClaim(claimId: String) {
        val cancelAction = cancelClaim ?: return
        val offerId = viewState.value.offerId ?: return
        if (viewState.value.cancelling || viewState.value.isTerminal) return
        updateState { copy(cancelling = true, error = null) }
        requestJob = viewModelScope.launch {
            val res = cancelAction(claimId)
            ensureActive()
            when (res) {
                is Result.Success -> {
                    confirmedClaims.remove(offerId)
                    confirmedStatuses.remove(offerId)
                    expectedClaims.remove(offerId)
                    updateState { copy(cancelling = false, claimStatus = ClaimStatus.CANCELLED) }
                    emitEffect(ClaimOfferViewEffect.Cancelled(offerId))
                }
                is Result.Failure -> updateState { copy(cancelling = false, error = res.error) }
            }
        }
    }
}
