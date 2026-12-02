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

data class AccountDeletionUiState(
    val isDeleting: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class AccountDeletionViewModel @Inject constructor(
    private val deleteAccountUseCase: DeleteAccountUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(AccountDeletionUiState())
    val uiState: StateFlow<AccountDeletionUiState> = _uiState.asStateFlow()

    fun deleteAccount(password: String, onSuccess: () -> Unit) {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(isDeleting = true, errorMessage = null) }
        viewModelScope.launch {
            when (val result = deleteAccountUseCase(password)) {
                is Result.Success -> {
                    _uiState.update { it.copy(isDeleting = false, errorMessage = null) }
                    onSuccess()
                }
                is Result.Failure -> {
                    _uiState.update { it.copy(isDeleting = false, errorMessage = result.error.message) }
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
