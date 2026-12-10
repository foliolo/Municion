package al.ahgitdevelopment.municion.ui.forms.feedback

import org.jetbrains.compose.resources.StringResource

sealed interface FeedbackUiState {
    data object Idle : FeedbackUiState

    data object Sending : FeedbackUiState

    data object Sent : FeedbackUiState

    data class Error(
        val message: StringResource,
    ) : FeedbackUiState
}
