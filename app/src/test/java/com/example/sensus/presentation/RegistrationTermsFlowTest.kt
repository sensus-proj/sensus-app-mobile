package com.example.sensus.presentation

import com.example.sensus.domain.model.MapLayer
import com.example.sensus.domain.repository.SessionRepository
import com.example.sensus.domain.repository.SessionState
import com.example.sensus.domain.usecase.GetPreferredMapLayerUseCase
import com.example.sensus.presentation.auth.RegistrationDraft
import com.example.sensus.presentation.root.AppScreen
import com.example.sensus.presentation.root.AppViewIntent
import com.example.sensus.presentation.root.AppViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RegistrationTermsFlowTest {

    private val testDispatcher = StandardTestDispatcher()
    private val sessionFlow = MutableStateFlow(SessionState(hasLocationPermission = true))
    private val draft = RegistrationDraft("Ana López", "ana@example.com", "5500000000")
    private lateinit var sessionRepository: SessionRepository
    private lateinit var viewModel: AppViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        sessionRepository = mockk(relaxed = true) { every { sessionState } returns sessionFlow }
        val mapLayer = mockk<GetPreferredMapLayerUseCase> { coEvery { this@mockk.invoke() } returns MapLayer.STANDARD }
        viewModel = AppViewModel(sessionRepository, mockk(relaxed = true), mapLayer)
        testDispatcher.scheduler.advanceUntilIdle()
        dispatch(AppViewIntent.NavigateTo(AppScreen.REGISTER))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun acceptingTerms_returnsToRegister_withoutStoringTheAcceptance() = runTest(testDispatcher) {
        dispatch(AppViewIntent.OpenRegistrationTerms(draft))
        assertEquals(AppScreen.TERMS, viewModel.viewState.value.currentScreen)

        dispatch(AppViewIntent.TermsAccepted(true))

        assertEquals(AppScreen.REGISTER, viewModel.viewState.value.currentScreen)
        assertEquals(draft.copy(acceptTerms = true, termsReviewed = true), viewModel.viewState.value.registrationDraft)
        coVerify(exactly = 0) { sessionRepository.setTermsAccepted(any()) }
    }

    @Test
    fun guestAcceptingTermsFromRegister_returnsToRegister() = runTest(testDispatcher) {
        sessionFlow.value = SessionState(isSessionActive = true, isGuest = true)
        dispatch(AppViewIntent.OpenRegistrationTerms(draft))

        dispatch(AppViewIntent.TermsAccepted(true))

        assertEquals(AppScreen.REGISTER, viewModel.viewState.value.currentScreen)
    }

    @Test
    fun goingBackWithoutAccepting_keepsTheDraftUnchanged() = runTest(testDispatcher) {
        dispatch(AppViewIntent.OpenRegistrationTerms(draft))

        dispatch(AppViewIntent.NavigateTo(AppScreen.REGISTER))

        assertEquals(AppScreen.REGISTER, viewModel.viewState.value.currentScreen)
        assertEquals(draft, viewModel.viewState.value.registrationDraft)
        coVerify(exactly = 0) { sessionRepository.setTermsAccepted(any()) }
    }

    @Test
    fun reviewedTerms_areStoredOnlyAfterTheAccountIsCreated() = runTest(testDispatcher) {
        dispatch(AppViewIntent.OpenRegistrationTerms(draft))
        dispatch(AppViewIntent.TermsAccepted(true))
        coVerify(exactly = 0) { sessionRepository.setTermsAccepted(any()) }

        dispatch(AppViewIntent.RegistrationCompleted)

        coVerify(exactly = 1) { sessionRepository.setTermsAccepted(true) }
        assertEquals(AppScreen.INTERESTS_ONBOARDING, viewModel.viewState.value.currentScreen)
        assertNull(viewModel.viewState.value.registrationDraft)
    }

    @Test
    fun registeringWithoutOpeningTheTerms_stillShowsThemAfterwards() = runTest(testDispatcher) {
        dispatch(AppViewIntent.OpenRegistrationTerms(draft))
        dispatch(AppViewIntent.NavigateTo(AppScreen.REGISTER))

        dispatch(AppViewIntent.RegistrationCompleted)
        assertEquals(AppScreen.TERMS, viewModel.viewState.value.currentScreen)
        assertNull(viewModel.viewState.value.registrationDraft)

        dispatch(AppViewIntent.TermsAccepted(true))
        coVerify(exactly = 1) { sessionRepository.setTermsAccepted(true) }
        assertEquals(AppScreen.INTERESTS_ONBOARDING, viewModel.viewState.value.currentScreen)
    }

    @Test
    fun leavingRegistration_clearsTheDraft() = runTest(testDispatcher) {
        listOf(
            AppViewIntent.NavigateTo(AppScreen.LOGIN),
            AppViewIntent.NavigateTo(AppScreen.MAIN),
            AppViewIntent.DeepLinkReceived("token"),
            AppViewIntent.Logout
        ).forEach { exit ->
            dispatch(AppViewIntent.OpenRegistrationTerms(draft))
            assertEquals(draft, viewModel.viewState.value.registrationDraft)

            dispatch(exit)

            assertNull("Salida: $exit", viewModel.viewState.value.registrationDraft)
        }
    }

    private fun dispatch(intent: AppViewIntent) {
        viewModel.dispatchIntent(intent)
        testDispatcher.scheduler.advanceUntilIdle()
    }
}
