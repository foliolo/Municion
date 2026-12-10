package al.ahgitdevelopment.municion.ui.viewmodel

import al.ahgitdevelopment.municion.auth.AuthError
import al.ahgitdevelopment.municion.auth.FirebaseAuthRepository
import al.ahgitdevelopment.municion.auth.SocialAuthProvider
import al.ahgitdevelopment.municion.auth.SocialLoginAvailability
import al.ahgitdevelopment.municion.auth.SocialLoginProvider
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
        if (!validateInput(email, password)) return
        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            authRepository
                .signInWithEmail(email.trim(), password)
                .onSuccess { _uiState.value = LoginUiState.Success(it) }
                .onFailure { _uiState.value = LoginUiState.Error(mapError(it)) }
        }
    }

    fun createAccount(
        email: String,
        password: String,
        confirmPassword: String,
    ) {
        if (!validateInput(email, password)) return
        if (password != confirmPassword) {
            _uiState.value = LoginUiState.Error("Las contraseñas no coinciden")
            return
        }
        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            authRepository
                .createAccount(email.trim(), password)
                .onSuccess { _uiState.value = LoginUiState.Success(it) }
                .onFailure { _uiState.value = LoginUiState.Error(mapError(it)) }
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
                .onFailure { _uiState.value = LoginUiState.Error(mapError(it)) }

            _loadingProvider.value = null
        }
    }

    fun resetPassword(email: String) {
        if (email.isBlank() || !isValidEmail(email)) {
            _uiState.value = LoginUiState.Error("Email no válido")
            return
        }
        viewModelScope.launch {
            _uiState.value = LoginUiState.Loading
            authRepository
                .sendPasswordResetEmail(email.trim())
                .onSuccess { _uiState.value = LoginUiState.PasswordResetSent }
                .onFailure { _uiState.value = LoginUiState.Error(mapError(it)) }
        }
    }

    fun resetState() {
        _uiState.value = LoginUiState.Idle
        _loadingProvider.value = null
    }

    private fun validateInput(
        email: String,
        password: String,
    ): Boolean {
        val error =
            when {
                email.isBlank() -> "Introduce tu email"
                !isValidEmail(email) -> "Email no válido"
                password.isBlank() -> "Introduce tu contraseña"
                password.length < MIN_PASSWORD_LENGTH -> "La contraseña debe tener al menos $MIN_PASSWORD_LENGTH caracteres"
                else -> null
            }
        return if (error != null) {
            _uiState.value = LoginUiState.Error(error)
            false
        } else {
            true
        }
    }

    sealed class LoginUiState {
        data object Idle : LoginUiState()

        data object Loading : LoginUiState()

        data class Success(
            val user: FirebaseUser,
        ) : LoginUiState()

        data object PasswordResetSent : LoginUiState()

        data class Error(
            val message: String,
        ) : LoginUiState()
    }

    private companion object {
        const val MIN_PASSWORD_LENGTH = 6
    }
}

/** Spanish UI text for an auth failure, classified by [AuthError]. */
internal fun mapError(error: Throwable): String =
    when (AuthError.of(error)) {
        AuthError.NO_ACCOUNT -> "No existe una cuenta con este email"
        AuthError.WRONG_CREDENTIALS -> "Email o contraseña incorrectos"
        AuthError.WEAK_PASSWORD -> "La contraseña es demasiado débil"
        AuthError.ACCOUNT_EXISTS -> "Ya existe una cuenta con este email"
        AuthError.NETWORK -> "Error de conexión. Comprueba tu internet"
        AuthError.TOO_MANY_ATTEMPTS -> "Demasiados intentos. Inténtalo más tarde"
        AuthError.CANCELLED -> "Inicio de sesión cancelado"
        AuthError.NOT_CONFIGURED -> "Este proveedor no está configurado"
        AuthError.UNAVAILABLE -> "No se pudo abrir el inicio de sesión. Vuelve a intentarlo."
        AuthError.UNKNOWN -> "Error: ${error.message.orEmpty().ifBlank { "desconocido" }}"
    }
