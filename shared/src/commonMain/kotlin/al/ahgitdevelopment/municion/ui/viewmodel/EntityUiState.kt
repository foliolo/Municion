package al.ahgitdevelopment.municion.ui.viewmodel

import al.ahgitdevelopment.municion.ui.UiText

/** Shared one-shot UI state for entity CRUD operations. */
sealed interface EntityUiState {
    data object Idle : EntityUiState

    data object Loading : EntityUiState

    data class Success(
        val message: UiText,
    ) : EntityUiState

    data class Error(
        val message: UiText,
    ) : EntityUiState
}
