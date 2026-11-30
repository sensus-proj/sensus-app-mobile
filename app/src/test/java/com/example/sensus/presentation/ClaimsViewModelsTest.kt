package com.example.sensus.presentation

import app.cash.turbine.test
import com.example.sensus.common.AppError
import com.example.sensus.common.Result
import com.example.sensus.domain.model.ClaimItemSummary
import com.example.sensus.domain.model.ClaimRedemption
import com.example.sensus.domain.model.ClaimStatus
import com.example.sensus.domain.model.OfferClaim
import com.example.sensus.domain.repository.CartRepository
import com.example.sensus.domain.repository.ClaimsRepository
import com.example.sensus.domain.repository.SessionRepository
import com.example.sensus.domain.repository.SessionState
import com.example.sensus.domain.usecase.CancelClaimUseCase
import com.example.sensus.domain.usecase.CheckClaimStatusUseCase
import com.example.sensus.domain.usecase.CreateClaimUseCase
import com.example.sensus.domain.usecase.RedeemClaimUseCase
import com.example.sensus.domain.usecase.RestoreClaimUseCase
import com.example.sensus.presentation.buyer.ClaimOfferViewEffect
import com.example.sensus.presentation.buyer.ClaimOfferViewIntent
import com.example.sensus.presentation.buyer.ClaimOfferViewModel
import com.example.sensus.presentation.merchant.MerchantSalesViewIntent
import com.example.sensus.presentation.merchant.MerchantSalesViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClaimsViewModelsTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = mockk<ClaimsRepository>()
    private val cart = mockk<CartRepository>(relaxed = true)
    private val sessions = mockk<SessionRepository>()
    private val session = MutableStateFlow(SessionState(isSessionActive = true, activeToken = "test"))
    private val claim = OfferClaim("claim", "offer", "code", "payload", 1L)

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
        every { sessions.sessionState } returns session
        coEvery { repository.restoreClaim(any()) } returns Result.Failure(AppError.NotFound())
    }

    @After
    fun teardown() = Dispatchers.resetMain()

    @Test
    fun buyerRequiresExplicitSubmitAndBlocksDuplicateInFlightAndAfterConfirmation() = runTest(dispatcher) {
        val pending = CompletableDeferred<Result<OfferClaim>>()
        coEvery { repository.createClaim("offer") } coAnswers { pending.await() }
        val vm = ClaimOfferViewModel(CreateClaimUseCase(repository), sessions, cart, RestoreClaimUseCase(repository))
        dispatcher.scheduler.runCurrent()
        coVerify(exactly = 0) { repository.createClaim(any()) }
        vm.processIntent(ClaimOfferViewIntent.Submit("offer"))
        vm.processIntent(ClaimOfferViewIntent.Submit("offer"))
        dispatcher.scheduler.runCurrent()
        assertTrue(vm.viewState.value.loading)
        verify(exactly = 0) { cart.removeReservedUnit(any()) }
        pending.complete(Result.Success(claim))
        dispatcher.scheduler.runCurrent()
        assertEquals(claim, vm.viewState.value.result)
        assertFalse(vm.viewState.value.loading)
        vm.processIntent(ClaimOfferViewIntent.Submit("offer"))
        dispatcher.scheduler.runCurrent()
        coVerify(exactly = 1) { repository.createClaim("offer") }
        verify(exactly = 1) { cart.removeReservedUnit("offer") }
    }

    @Test
    fun buyerFailureKeepsTheUnitInTheCart() = runTest(dispatcher) {
        coEvery { repository.createClaim("offer") } returns Result.Failure(AppError.Network())
        val vm = ClaimOfferViewModel(CreateClaimUseCase(repository), sessions, cart, RestoreClaimUseCase(repository))
        dispatcher.scheduler.runCurrent()
        vm.processIntent(ClaimOfferViewIntent.Submit("offer"))
        dispatcher.scheduler.runCurrent()

        assertNull(vm.viewState.value.result)
        assertTrue(vm.viewState.value.error is AppError.Network)
        verify(exactly = 0) { cart.removeReservedUnit(any()) }
    }

    @Test
    fun buyerCartMultiQuantitySubtractsExactReservedUnitsFromCart() = runTest(dispatcher) {
        val offerA = com.example.sensus.domain.model.ProductOffer("o1", "Pan", "Tienda", "Panadería", 40.0, 20.0, 50, 10, 100, merchantId = "m1")
        val offerB = offerA.copy(id = "o2", name = "Leche")
        val cartItems = listOf(
            com.example.sensus.domain.model.CartItem(offerA, 4),
            com.example.sensus.domain.model.CartItem(offerB, 2)
        )
        val multiClaim = OfferClaim(
            claimId = "claim-multi",
            offerId = "o1",
            code = "v1.multi",
            qrPayload = "v1.multi",
            expiresAtEpochMs = 999L,
            totalUnits = 6,
            items = listOf(
                com.example.sensus.domain.model.ClaimItemSummary("o1", 4, "Pan"),
                com.example.sensus.domain.model.ClaimItemSummary("o2", 2, "Leche")
            )
        )
        coEvery { repository.createCartClaim(cartItems) } returns Result.Success(multiClaim)

        val vm = ClaimOfferViewModel(CreateClaimUseCase(repository), sessions, cart, RestoreClaimUseCase(repository))
        dispatcher.scheduler.runCurrent()
        vm.processIntent(ClaimOfferViewIntent.Initialize("o1", false, cartItems))
        vm.processIntent(ClaimOfferViewIntent.Submit("o1", cartItems))
        dispatcher.scheduler.runCurrent()

        assertEquals(6, vm.viewState.value.result?.totalUnits)
        verify(exactly = 4) { cart.removeReservedUnit("o1") }
        verify(exactly = 2) { cart.removeReservedUnit("o2") }
    }

    @Test
    fun sessionChangeRemovesConfirmedCode() = runTest(dispatcher) {
        coEvery { repository.createClaim("offer") } returns Result.Success(claim)
        val vm = ClaimOfferViewModel(CreateClaimUseCase(repository), sessions, cart, RestoreClaimUseCase(repository))
        dispatcher.scheduler.runCurrent()
        vm.processIntent(ClaimOfferViewIntent.Submit("offer"))
        dispatcher.scheduler.runCurrent()
        session.value = SessionState()
        dispatcher.scheduler.runCurrent()
        assertNull(vm.viewState.value.result)
        assertTrue(vm.viewState.value.canSubmit)
    }

    @Test
    fun merchantReviewsScannedCodeAndCanOnlySubmitItOnceWhilePending() = runTest(dispatcher) {
        val pending = CompletableDeferred<Result<ClaimRedemption>>()
        val code = "Ab.signed"
        coEvery { repository.redeemClaim(code) } coAnswers { pending.await() }
        val vm = MerchantSalesViewModel(RedeemClaimUseCase(repository), sessions)
        dispatcher.scheduler.runCurrent()

        vm.processIntent(MerchantSalesViewIntent.Scan(code))
        assertEquals(code, vm.viewState.value.input)
        assertTrue(vm.viewState.value.scanned)
        assertNull(vm.viewState.value.result)
        coVerify(exactly = 0) { repository.redeemClaim(any()) }

        vm.processIntent(MerchantSalesViewIntent.Submit(vm.viewState.value.input))
        vm.processIntent(MerchantSalesViewIntent.Submit(vm.viewState.value.input))
        vm.processIntent(MerchantSalesViewIntent.Scan("Other.qr"))
        dispatcher.scheduler.runCurrent()
        assertEquals(code, vm.viewState.value.input)
        assertNull(vm.viewState.value.result)

        val redemption = ClaimRedemption("claim", "offer", "merchant", 1L)
        pending.complete(Result.Success(redemption))
        dispatcher.scheduler.runCurrent()
        coVerify(exactly = 1) { repository.redeemClaim(code) }
        assertEquals(redemption, vm.viewState.value.result)
        assertEquals("", vm.viewState.value.input)
        assertFalse(vm.viewState.value.scanned)
    }

    @Test
    fun merchantBlankScanClearsPreviousCodeAndManualEditClearsScanNotice() = runTest(dispatcher) {
        val vm = MerchantSalesViewModel(RedeemClaimUseCase(repository), sessions)
        vm.processIntent(MerchantSalesViewIntent.Scan("Ab.signed"))
        vm.processIntent(MerchantSalesViewIntent.Scan(" "))
        assertEquals("", vm.viewState.value.input)
        assertTrue(vm.viewState.value.error is AppError.Validation)
        assertFalse(vm.viewState.value.scanned)

        vm.processIntent(MerchantSalesViewIntent.Scan("Ab.signed"))
        vm.processIntent(MerchantSalesViewIntent.Edit("Manual.signed"))
        assertEquals("Manual.signed", vm.viewState.value.input)
        assertFalse(vm.viewState.value.scanned)
        assertNull(vm.viewState.value.error)
        coVerify(exactly = 0) { repository.redeemClaim(any()) }
    }

    @Test
    fun merchantFailureNeverShowsSuccessAndEditClearsPreviousResult() = runTest(dispatcher) {
        coEvery { repository.redeemClaim("bad") } returns Result.Failure(AppError.Forbidden())
        coEvery { repository.redeemClaim("good") } returns Result.Success(ClaimRedemption("c", "o", "m", 1L))
        val vm = MerchantSalesViewModel(RedeemClaimUseCase(repository), sessions)
        dispatcher.scheduler.runCurrent()
        vm.processIntent(MerchantSalesViewIntent.Submit("bad"))
        dispatcher.scheduler.runCurrent()
        assertTrue(vm.viewState.value.error is AppError.Forbidden)
        assertNull(vm.viewState.value.result)
        vm.processIntent(MerchantSalesViewIntent.Edit("good"))
        vm.processIntent(MerchantSalesViewIntent.Submit("good"))
        dispatcher.scheduler.runCurrent()
        assertEquals("m", vm.viewState.value.result?.merchantId)
        assertEquals("", vm.viewState.value.input)
        vm.processIntent(MerchantSalesViewIntent.Edit("next"))
        assertNull(vm.viewState.value.result)
    }

    @Test
    fun logoutCancelsPendingClaimAndCannotRestoreCode() = runTest(dispatcher) {
        val pending = CompletableDeferred<Result<OfferClaim>>()
        coEvery { repository.createClaim("offer") } coAnswers { pending.await() }
        val vm = ClaimOfferViewModel(CreateClaimUseCase(repository), sessions, cart, RestoreClaimUseCase(repository))
        dispatcher.scheduler.runCurrent()
        vm.processIntent(ClaimOfferViewIntent.Submit("offer"))
        dispatcher.scheduler.runCurrent()
        session.value = SessionState()
        dispatcher.scheduler.runCurrent()
        pending.complete(Result.Success(claim))
        dispatcher.scheduler.runCurrent()
        assertNull(vm.viewState.value.result)
        assertFalse(vm.viewState.value.loading)
        verify(exactly = 0) { cart.removeReservedUnit(any()) }
    }

    @Test
    fun sameOfferInitializationPreservesSuccessAndEmitsConfirmationOnlyOnce() = runTest(dispatcher) {
        coEvery { repository.createClaim("offer") } returns Result.Success(claim)
        val vm = ClaimOfferViewModel(CreateClaimUseCase(repository), sessions, cart, RestoreClaimUseCase(repository))
        dispatcher.scheduler.runCurrent()
        vm.viewEffect.test {
            vm.processIntent(ClaimOfferViewIntent.Initialize("offer"))
            vm.processIntent(ClaimOfferViewIntent.Submit("offer"))
            dispatcher.scheduler.runCurrent()
            assertEquals(ClaimOfferViewEffect.Confirmed("offer"), awaitItem())
            vm.processIntent(ClaimOfferViewIntent.Initialize("offer"))
            vm.processIntent(ClaimOfferViewIntent.Submit("offer"))
            dispatcher.scheduler.runCurrent()
            assertEquals(claim, vm.viewState.value.result)
            expectNoEvents()
            vm.processIntent(ClaimOfferViewIntent.Initialize("other-offer"))
            assertNull(vm.viewState.value.result)
            assertEquals("other-offer", vm.viewState.value.offerId)
            expectNoEvents()
        }
        coVerify(exactly = 1) { repository.createClaim("offer") }
    }

    @Test
    fun refreshStatusMarksOfferRedeemedAndPreservesStatusOnReinitialize() = runTest(dispatcher) {
        coEvery { repository.createClaim("offer") } returns Result.Success(claim)
        coEvery { repository.getClaimStatus("claim") } returnsMany listOf(
            Result.Success(ClaimStatus.ACTIVE),
            Result.Success(ClaimStatus.REDEEMED)
        )
        val vm = ClaimOfferViewModel(
            CreateClaimUseCase(repository),
            sessions,
            cart,
            RestoreClaimUseCase(repository),
            CheckClaimStatusUseCase(repository)
        )
        dispatcher.scheduler.runCurrent()
        vm.processIntent(ClaimOfferViewIntent.Initialize("offer"))
        vm.processIntent(ClaimOfferViewIntent.Submit("offer"))
        dispatcher.scheduler.runCurrent()
        assertFalse(vm.viewState.value.isRedeemed)

        vm.processIntent(ClaimOfferViewIntent.RefreshStatus("claim"))
        dispatcher.scheduler.runCurrent()
        assertEquals(ClaimStatus.ACTIVE, vm.viewState.value.claimStatus)
        assertFalse(vm.viewState.value.isRedeemed)

        vm.processIntent(ClaimOfferViewIntent.RefreshStatus("claim"))
        dispatcher.scheduler.runCurrent()
        assertEquals(ClaimStatus.REDEEMED, vm.viewState.value.claimStatus)
        assertTrue(vm.viewState.value.isRedeemed)

        vm.processIntent(ClaimOfferViewIntent.Initialize("offer"))
        assertTrue(vm.viewState.value.isRedeemed)
    }

    @Test
    fun merchantRedemptionRetainsSingleAndMultiItemSummaries() = runTest(dispatcher) {
        val redemption = ClaimRedemption(
            claimId = "c-multi",
            offerId = "o-1",
            merchantId = "m-1",
            redeemedAtEpochMs = 100L,
            totalUnits = 3,
            items = listOf(
                ClaimItemSummary("o-1", 1, "Pan", 15.0, "https://cdn.example/pan.jpg"),
                ClaimItemSummary("o-2", 2, "Café", 12.0, "https://cdn.example/cafe.jpg")
            )
        )
        coEvery { repository.redeemClaim("qr-multi") } returns Result.Success(redemption)
        val vm = MerchantSalesViewModel(RedeemClaimUseCase(repository), sessions)
        dispatcher.scheduler.runCurrent()
        vm.processIntent(MerchantSalesViewIntent.Submit("qr-multi"))
        dispatcher.scheduler.runCurrent()
        assertEquals(2, vm.viewState.value.result?.items?.size)
        assertEquals("https://cdn.example/pan.jpg", vm.viewState.value.result?.items?.first()?.imageUrl)
    }

    @Test
    fun cancelActiveClaimEmitsCancelledAndClearsConfirmation() = runTest(dispatcher) {
        coEvery { repository.createClaim("offer") } returns Result.Success(claim)
        coEvery { repository.cancelClaim("claim") } returns Result.Success(Unit)
        val vm = ClaimOfferViewModel(
            CreateClaimUseCase(repository),
            sessions,
            cart,
            RestoreClaimUseCase(repository),
            CheckClaimStatusUseCase(repository),
            CancelClaimUseCase(repository)
        )
        dispatcher.scheduler.runCurrent()
        vm.viewEffect.test {
            vm.processIntent(ClaimOfferViewIntent.Initialize("offer"))
            vm.processIntent(ClaimOfferViewIntent.Submit("offer"))
            dispatcher.scheduler.runCurrent()
            assertEquals(ClaimOfferViewEffect.Confirmed("offer"), awaitItem())

            vm.processIntent(ClaimOfferViewIntent.Cancel("claim"))
            dispatcher.scheduler.runCurrent()
            assertEquals(ClaimOfferViewEffect.Cancelled("offer"), awaitItem())
            assertTrue(vm.viewState.value.isCancelled)
            assertTrue(vm.viewState.value.isTerminal)
            vm.processIntent(ClaimOfferViewIntent.Cancel("claim"))
            dispatcher.scheduler.runCurrent()
            expectNoEvents()
        }
    }

    @Test
    fun cancelFailureAndContractHelpersReflectState() = runTest(dispatcher) {
        val offerA = com.example.sensus.domain.model.ProductOffer("o1", "Pan", "Tienda", "Panadería", 40.0, 20.0, 50, 10, 100, merchantId = "m1")
        val stateWithItems = com.example.sensus.presentation.buyer.ClaimOfferViewState(
            offerId = "o1",
            items = listOf(com.example.sensus.domain.model.CartItem(offerA, 3)),
            expectExisting = true,
            claimStatus = ClaimStatus.EXPIRED
        )
        assertTrue(stateWithItems.existingCodeUnavailable)
        assertTrue(stateWithItems.isTerminal)
        assertEquals(3, stateWithItems.totalUnits)
        assertEquals(1, com.example.sensus.presentation.buyer.ClaimOfferViewState().totalUnits)

        val noCancelVm = ClaimOfferViewModel(CreateClaimUseCase(repository), sessions, cart, RestoreClaimUseCase(repository))
        noCancelVm.processIntent(ClaimOfferViewIntent.Cancel("c1"))

        coEvery { repository.createClaim("offer") } returns Result.Success(claim)
        val pendingCancel = CompletableDeferred<Result<Unit>>()
        coEvery { repository.cancelClaim("claim") } coAnswers { pendingCancel.await() }
        val vm = ClaimOfferViewModel(
            CreateClaimUseCase(repository),
            sessions,
            cart,
            RestoreClaimUseCase(repository),
            CheckClaimStatusUseCase(repository),
            CancelClaimUseCase(repository)
        )
        vm.processIntent(ClaimOfferViewIntent.Cancel("claim"))
        vm.processIntent(ClaimOfferViewIntent.Initialize("offer"))
        vm.processIntent(ClaimOfferViewIntent.Submit("offer"))
        dispatcher.scheduler.runCurrent()
        vm.processIntent(ClaimOfferViewIntent.Cancel("claim"))
        vm.processIntent(ClaimOfferViewIntent.Cancel("claim"))
        dispatcher.scheduler.runCurrent()
        assertTrue(vm.viewState.value.cancelling)
        pendingCancel.complete(Result.Failure(AppError.Conflict("No cancelable")))
        dispatcher.scheduler.runCurrent()
        assertFalse(vm.viewState.value.cancelling)
        assertTrue(vm.viewState.value.error is AppError.Conflict)
    }

    @Test
    fun reinitializeAfterCancelStartsFreshForNewMultiUnitClaim() = runTest(dispatcher) {
        val offerItem = com.example.sensus.domain.model.ProductOffer("offer", "Pan", "Tienda", "Panadería", 40.0, 20.0, 50, 10, 100, merchantId = "m1")
        coEvery { repository.createClaim("offer") } returns Result.Success(claim)
        coEvery { repository.cancelClaim("claim") } returns Result.Success(Unit)
        val vm = ClaimOfferViewModel(
            CreateClaimUseCase(repository),
            sessions,
            cart,
            RestoreClaimUseCase(repository),
            CheckClaimStatusUseCase(repository),
            CancelClaimUseCase(repository)
        )
        vm.processIntent(ClaimOfferViewIntent.Initialize("offer"))
        vm.processIntent(ClaimOfferViewIntent.Submit("offer"))
        dispatcher.scheduler.runCurrent()
        vm.processIntent(ClaimOfferViewIntent.Cancel("claim"))
        dispatcher.scheduler.runCurrent()
        assertTrue(vm.viewState.value.isCancelled)

        val newItems = listOf(com.example.sensus.domain.model.CartItem(offerItem, 2))
        vm.processIntent(ClaimOfferViewIntent.Initialize("offer", expectExisting = false, items = newItems))
        assertFalse(vm.viewState.value.isCancelled)
        assertNull(vm.viewState.value.result)
        assertEquals(2, vm.viewState.value.totalUnits)

        vm.processIntent(ClaimOfferViewIntent.ClearStaleClaim(clearConfirmedCache = true))
        assertNull(vm.viewState.value.offerId)
    }
}
