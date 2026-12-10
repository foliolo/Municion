package al.ahgitdevelopment.municion.ui.forms

import al.ahgitdevelopment.municion.domain.usecase.GuiaNotFoundException
import al.ahgitdevelopment.municion.domain.usecase.InsufficientQuotaException
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.error_guide_not_found_detail
import al.ahgitdevelopment.municion.resources.error_insufficient_quota_detail
import al.ahgitdevelopment.municion.resources.error_save
import al.ahgitdevelopment.municion.ui.UiText

/** Shared one-shot UI state for entity form screens. */
sealed interface FormUiState {
    data object Idle : FormUiState

    data object Saving : FormUiState

    data class Saved(
        val message: UiText,
    ) : FormUiState

    data class Error(
        val message: UiText,
    ) : FormUiState
}

/** What a failed save tells the user. The cause itself goes to Crashlytics, never to the screen. */
fun saveErrorMessage(error: Throwable): UiText =
    when (error) {
        is InsufficientQuotaException -> UiText(Res.string.error_insufficient_quota_detail, listOf(error.requested, error.available))
        is GuiaNotFoundException -> UiText(Res.string.error_guide_not_found_detail)
        else -> UiText(Res.string.error_save)
    }
