package al.ahgitdevelopment.municion

import al.ahgitdevelopment.municion.ads.AdsBootstrap
import al.ahgitdevelopment.municion.auth.AuthGate
import al.ahgitdevelopment.municion.auth.AuthViewModel
import al.ahgitdevelopment.municion.auth.SocialAuthActivityHolder
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import org.koin.androidx.viewmodel.ext.android.viewModel

class MainActivity : ComponentActivity() {
    // Same instance the Compose root gets through koinViewModel() (same ViewModelStore and key).
    private val authViewModel: AuthViewModel by viewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the system splash until Firebase says whether there is a session, so the first frame
        // is already login or the lists (specs/arranque-sin-sesion AC4). Must run before super.onCreate.
        installSplashScreen().setKeepOnScreenCondition { authViewModel.authState.value.gate == AuthGate.UNKNOWN }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        SocialAuthActivityHolder.set(this)

        // UMP consent + MobileAds init + native ad preload (needs an Activity). No-op if ads removed.
        AdsBootstrap.gatherConsentAndInitializeAds(this)

        setContent {
            App()
        }
    }

    override fun onDestroy() {
        SocialAuthActivityHolder.clear(this)
        super.onDestroy()
    }
}

@Preview
@Composable
fun AppAndroidPreview() {
    App()
}
