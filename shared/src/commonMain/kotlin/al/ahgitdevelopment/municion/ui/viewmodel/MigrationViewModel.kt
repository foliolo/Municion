package al.ahgitdevelopment.municion.ui.viewmodel

import al.ahgitdevelopment.municion.auth.FirebaseAuthRepository
import al.ahgitdevelopment.municion.ui.UiText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.gitlive.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Mandatory migration: link an existing anonymous account to email/password (keeps uid + data). */
class MigrationViewModel(
    private val authRepository: FirebaseAuthRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<MigrationUiState>(MigrationUiState.Idle)
    val uiState: StateFlow<MigrationUiState> = _uiState.asStateFlow()

    fun linkAccount(
        email: String,
        password: String,
        confirmPassword: String,
    ) {
        credentialsError(email, password, confirmPassword)?.let {
            _uiState.value = MigrationUiState.Error(it)
            return
        }
        viewModelScope.launch {
            _uiState.value = MigrationUiState.Loading
            authRepository
                .linkWithEmail(email.trim(), password)
                .onSuccess { _uiState.value = MigrationUiState.Success(it) }
                .onFailure { _uiState.value = MigrationUiState.Error(authErrorMessage(it)) }
        }
    }

    fun resetState() {
        _uiState.value = MigrationUiState.Idle
    }

    sealed class MigrationUiState {
        data object Idle : MigrationUiState()

        data object Loading : MigrationUiState()

        data class Success(
            val user: FirebaseUser,
        ) : MigrationUiState()

        data class Error(
            val message: UiText,
        ) : MigrationUiState()
    }
}
