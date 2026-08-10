package al.ahgitdevelopment.municion

import al.ahgitdevelopment.municion.di.initKoin
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController =
    ComposeUIViewController(
        configure = { initKoin() },
    ) {
        App()
    }
