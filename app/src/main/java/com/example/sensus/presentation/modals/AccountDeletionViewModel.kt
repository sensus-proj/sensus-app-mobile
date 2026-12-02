package com.example.sensus.presentation.modals

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.sensus.common.Result
import com.example.sensus.domain.usecase.DeleteAccountUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AccountDeletionViewState(
    val isDeleting: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class AccountDeletionViewModel @Inject constructor(
    private val deleteAccountUseCase: DeleteAccountUseCase
) : ViewModel() {

    private val _viewState = MutableStateFlow(AccountDeletionViewState())
    val viewState: StateFlow<AccountDeletionViewState> = _viewState.asStateFlow()

    fun deleteAccount(password: String, onSuccess: () -> Unit) {
        if (_viewState.value.isDeleting) return
        _viewState.update { it.copy(isDeleting = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = deleteAccountUseCase(password)) {
                is Result.Success -> {
                    _viewState.update { it.copy(isDeleting = false, errorMessage = null) }
                    onSuccess()
                }
                is Result.Failure -> {
                    _viewState.update { it.copy(isDeleting = false, errorMessage = result.error.message) }
                }
            }
        }
    }

    fun clearError() {
        _viewState.update { it.copy(errorMessage = null) }
    }
}
