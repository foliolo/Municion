package al.ahgitdevelopment.municion

import al.ahgitdevelopment.municion.auth.AuthGate
import al.ahgitdevelopment.municion.auth.AuthViewModel
import al.ahgitdevelopment.municion.ui.main.MainScreen
import al.ahgitdevelopment.municion.ui.main.StartupScreen
import al.ahgitdevelopment.municion.ui.theme.MunicionTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.viewmodel.koinViewModel

/**
 * Root composable. Hosts the theme and the auth-gated single-Scaffold [MainScreen]. While the
 * session is unknown it shows [StartupScreen]; once known, the auth state selects the start
 * destination and drives login/logout navigation.
 */
@Composable
fun App() {
    MunicionTheme {
        val authViewModel: AuthViewModel = koinViewModel()
        val authState by authViewModel.authState.collectAsStateWithLifecycle()
        // Until Firebase says whether there is a session, mount no destination at all: showing the
        // lists (or login) first and then jumping is what users saw. Android keeps its system splash
        // over this; iOS goes from its identical launch screen to this one.
        if (authState.gate == AuthGate.UNKNOWN) {
            StartupScreen()
        } else {
            MainScreen(authState = authState)
        }
    }
}
