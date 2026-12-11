package al.ahgitdevelopment.municion.ui.forms.feedback

import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.feedback_thanks
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.drop
import org.jetbrains.compose.resources.getString
import org.koin.compose.viewmodel.koinViewModel

/** Feedback form opened from Settings; the shared FAB sends it, as it saves the other forms. */
@Composable
fun FeedbackFormScreen(
    onSaved: (message: String) -> Unit,
    snackbarHostState: SnackbarHostState,
    onRegisterSaveCallback: ((() -> Unit)?) -> Unit,
    viewModel: FeedbackFormViewModel = koinViewModel(),
) {
    // TextFieldState, saved across recreation: value/onValueChange moved the caret on iOS (D8).
    val messageState = rememberTextFieldState()

    DisposableEffect(Unit) {
        onRegisterSaveCallback { viewModel.send(messageState.text.toString()) }
        onDispose { onRegisterSaveCallback(null) }
    }
    LaunchedEffect(messageState) {
        snapshotFlow { messageState.text.toString() }.drop(1).collect { viewModel.onMessageEdited() }
    }

    val state by viewModel.state.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState) {
        when (val s = uiState) {
            // Back to Settings at once: MainScreen shows the thanks over it.
            FeedbackUiState.Sent -> onSaved(getString(Res.string.feedback_thanks))
            is FeedbackUiState.Error -> {
                snackbarHostState.showSnackbar(getString(s.message))
                viewModel.consumeError()
            }
            else -> Unit
        }
    }

    FeedbackFormContent(
        state = state,
        messageState = messageState,
        sending = uiState == FeedbackUiState.Sending,
        onTypeSelected = viewModel::selectType,
        onIncludeTechnicalChange = viewModel::setIncludeTechnical,
    )
}
