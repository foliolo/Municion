package al.ahgitdevelopment.municion.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.gitlive.firebase.auth.FirebaseAuth
import dev.gitlive.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Drives the auth gate. Reacts to GitLive's [FirebaseAuth.authStateChanged] flow so logout/login
 * propagate immediately without manual listener management.
 */
class AuthViewModel(
    private val auth: FirebaseAuth,
) : ViewModel() {
    private val _authState = MutableStateFlow<AuthState>(AuthState.Loading)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    init {
        viewModelScope.launch {
            auth.authStateChanged.collect { user -> updateAuthState(user) }
        }
    }

    fun getCurrentUserId(): String? = auth.currentUser?.uid

    fun isAccountLinked(): Boolean = auth.currentUser?.let { !it.isAnonymous } ?: false

    private fun updateAuthState(user: FirebaseUser?) {
        _authState.value =
            when {
                user == null -> AuthState.NotAuthenticated
                user.isAnonymous -> AuthState.RequiresMigration(user)
                else -> AuthState.Authenticated(user)
            }
    }

    sealed class AuthState {
        /** Which kind of first screen this state leads to (see `startDestinationFor`). */
        val gate: AuthGate
            get() =
                when (this) {
                    Loading -> AuthGate.UNKNOWN
                    NotAuthenticated, is Error -> AuthGate.SIGNED_OUT
                    is RequiresMigration -> AuthGate.NEEDS_MIGRATION
                    is Authenticated -> AuthGate.SIGNED_IN
                }

        data object Loading : AuthState()

        data object NotAuthenticated : AuthState()

        data class RequiresMigration(
            val user: FirebaseUser,
        ) : AuthState()

        data class Authenticated(
            val user: FirebaseUser,
        ) : AuthState()

        data class Error(
            val message: String,
        ) : AuthState()
    }
}

/** Coarse session state that decides the first screen. UNKNOWN until Firebase answers. */
enum class AuthGate { UNKNOWN, SIGNED_OUT, NEEDS_MIGRATION, SIGNED_IN }
