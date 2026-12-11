package al.ahgitdevelopment.municion

import al.ahgitdevelopment.municion.di.initKoin
import androidx.compose.ui.uikit.OnFocusBehavior
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController =
    ComposeUIViewController(
        configure = {
            initKoin()
            // The screens shrink above the keyboard themselves (imePadding in MunicionNavHost) and scroll
            // the focused field into view. The default FocusableAboveKeyboard also panned the whole view
            // up, pushing the top bar under the status bar.
            onFocusBehavior = OnFocusBehavior.DoNothing
        },
    ) {
        App()
    }
