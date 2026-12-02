package com.example.sensus.presentation

import com.example.sensus.common.AppError
import com.example.sensus.common.Result
import com.example.sensus.domain.usecase.DeleteAccountUseCase
import com.example.sensus.presentation.modals.AccountDeletionViewModel
import com.example.sensus.presentation.modals.AccountDeletionViewState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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
class AccountDeletionViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var deleteAccountUseCase: DeleteAccountUseCase
    private lateinit var viewModel: AccountDeletionViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        deleteAccountUseCase = mockk()
        viewModel = AccountDeletionViewModel(deleteAccountUseCase)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state is idle with no error`() {
        assertEquals(AccountDeletionViewState(), viewModel.viewState.value)
        assertFalse(viewModel.viewState.value.isDeleting)
        assertNull(viewModel.viewState.value.errorMessage)
    }

    @Test
    fun `deleteAccount calls use case and invokes onSuccess on success`() = runTest {
        coEvery { deleteAccountUseCase("Secret123!") } returns Result.Success(Unit)
        var succeeded = false

        viewModel.deleteAccount("Secret123!") { succeeded = true }
        advanceUntilIdle()

        coVerify(exactly = 1) { deleteAccountUseCase("Secret123!") }
        assertTrue(succeeded)
        assertFalse(viewModel.viewState.value.isDeleting)
        assertNull(viewModel.viewState.value.errorMessage)
    }

    @Test
    fun `deleteAccount exposes server error message on failure`() = runTest {
        coEvery { deleteAccountUseCase("WrongPass") } returns Result.Failure(
            AppError.Unauthorized("Contraseña incorrecta")
        )
        var succeeded = false

        viewModel.deleteAccount("WrongPass") { succeeded = true }
        advanceUntilIdle()

        assertFalse(succeeded)
        assertFalse(viewModel.viewState.value.isDeleting)
        assertEquals("Contraseña incorrecta", viewModel.viewState.value.errorMessage)
    }

    @Test
    fun `clearError clears previous error message`() = runTest {
        coEvery { deleteAccountUseCase("WrongPass") } returns Result.Failure(
            AppError.Unauthorized("Contraseña incorrecta")
        )
        viewModel.deleteAccount("WrongPass") {}
        advanceUntilIdle()
        assertEquals("Contraseña incorrecta", viewModel.viewState.value.errorMessage)

        viewModel.clearError()

        assertNull(viewModel.viewState.value.errorMessage)
    }

    @Test
    fun `deleteAccount ignores concurrent requests while deletion is in progress`() = runTest {
        val gate = CompletableDeferred<Result<Unit>>()
        coEvery { deleteAccountUseCase(any()) } coAnswers { gate.await() }

        viewModel.deleteAccount("Secret123!") {}
        assertTrue(viewModel.viewState.value.isDeleting)

        viewModel.deleteAccount("AnotherPass") {}
        gate.complete(Result.Success(Unit))
        advanceUntilIdle()

        coVerify(exactly = 1) { deleteAccountUseCase("Secret123!") }
        assertFalse(viewModel.viewState.value.isDeleting)
    }
}
