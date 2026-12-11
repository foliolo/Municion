package al.ahgitdevelopment.municion.ui.viewmodel

import al.ahgitdevelopment.municion.auth.FirebaseAuthRepository
import al.ahgitdevelopment.municion.auth.SocialAuthProvider
import al.ahgitdevelopment.municion.auth.SocialLoginAvailability
import al.ahgitdevelopment.municion.auth.SocialLoginProvider
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.error_invalid_email
import al.ahgitdevelopment.municion.ui.UiText
import al.ahgitdevelopment.municion.util.isValidEmail
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.gitlive.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Login / sign-up / password-reset for the auth screen. */
class LoginViewModel(
    private val authRepository: FirebaseAuthRepository,
    private val socialAuthProvider: SocialAuthProvider,
) : ViewModel() {
    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _socialLoginAvailability =
        MutableStateFlow(
            SocialLoginAvailability(
                google = socialAuthProvider.isGoogleAvailable,
                apple = socialAuthProvider.isAppleAvailable,
            ),
        )
    val socialLoginAvailability: StateFlow<SocialLoginAvailability> = _socialLoginAvailability.asStateFlow()

    private val _loadingProvider = MutableStateFlow<SocialLoginProvider?>(null)
    val loadingProvider: StateFlow<SocialLoginProvider?> = _loadingProvider.asStateFlow()

    fun signIn(
        email: String,
        password: String,
    ) {
        credentialsError(email, password)?.let {
            _uiState.value = LoginUiState.Error(it)
            return
        }
        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            authRepository
                .signInWithEmail(email.trim(), password)
                .onSuccess { _uiState.value = LoginUiState.Success(it) }
                .onFailure { _uiState.value = LoginUiState.Error(authErrorMessage(it)) }
        }
    }

    fun createAccount(
        email: String,
        password: String,
        confirmPassword: String,
    ) {
        credentialsError(email, password, confirmPassword)?.let {
            _uiState.value = LoginUiState.Error(it)
            return
        }
        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            authRepository
                .createAccount(email.trim(), password)
                .onSuccess { _uiState.value = LoginUiState.Success(it) }
                .onFailure { _uiState.value = LoginUiState.Error(authErrorMessage(it)) }
        }
    }

    fun signInWithProvider(provider: SocialLoginProvider) {
        viewModelScope.launch {
            _loadingProvider.value = provider
            _uiState.value = LoginUiState.Loading

            val result =
                when (provider) {
                    SocialLoginProvider.Google -> socialAuthProvider.signInWithGoogle()
                    SocialLoginProvider.Apple -> socialAuthProvider.signInWithApple()
                }

            result
                .onSuccess { _uiState.value = LoginUiState.Success(it) }
                .onFailure { _uiState.value = LoginUiState.Error(authErrorMessage(it)) }

            _loadingProvider.value = null
        }
    }

    fun resetPassword(email: String) {
        if (email.isBlank() || !isValidEmail(email)) {
            _uiState.value = LoginUiState.Error(UiText(Res.string.error_invalid_email))
            return
        }
        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            authRepository
                .sendPasswordResetEmail(email.trim())
                .onSuccess { _uiState.value = LoginUiState.PasswordResetSent }
                .onFailure { _uiState.value = LoginUiState.Error(authErrorMessage(it)) }
        }
    }

    fun resetState() {
        _uiState.value = LoginUiState.Idle
        _loadingProvider.value = null
    }

    sealed class LoginUiState {
        data object Idle : LoginUiState()

        data object Loading : LoginUiState()

        data class Success(
            val user: FirebaseUser,
        ) : LoginUiState()

        data object PasswordResetSent : LoginUiState()

        data class Error(
            val message: UiText,
        ) : LoginUiState()
    }
}
