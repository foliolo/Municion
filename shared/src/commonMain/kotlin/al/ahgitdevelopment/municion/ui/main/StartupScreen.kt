package al.ahgitdevelopment.municion.ui.main

import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.app_logo_rounded
import al.ahgitdevelopment.municion.ui.theme.MunicionTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.painterResource

/**
 * Size of the startup logo. `app_logo_rounded` is pre-rendered at this size for every density, with
 * its rounded corners baked in (scripts/branding/render-app-logo.swift), and the very same pixels
 * are the iOS launch image and the Android splash icon: nothing rescales it at runtime.
 */
val StartupLogoSize = 96.dp

/**
 * Shown while the session is still unknown. Mirrors the native launch screens: the theme background
 * with the app logo centred on the whole screen, so iOS goes from its launch screen to this one with
 * no visible change. On Android the system splash stays on top until the session is known.
 */
@Composable
fun StartupScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(Res.drawable.app_logo_rounded),
            contentDescription = null,
            modifier = Modifier.size(StartupLogoSize),
        )
    }
}

@Preview
@Composable
private fun PreviewStartupScreen() {
    MunicionTheme(darkTheme = false) { StartupScreen() }
}

@Preview
@Composable
private fun PreviewStartupScreenDark() {
    MunicionTheme(darkTheme = true) { StartupScreen() }
}
