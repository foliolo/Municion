package al.ahgitdevelopment.municion.ui.forms.feedback

import al.ahgitdevelopment.municion.domain.usecase.Feedback
import al.ahgitdevelopment.municion.domain.usecase.FeedbackErrors
import al.ahgitdevelopment.municion.domain.usecase.FeedbackRepository
import al.ahgitdevelopment.municion.domain.usecase.FeedbackType
import al.ahgitdevelopment.municion.domain.usecase.feedbackField
import al.ahgitdevelopment.municion.domain.usecase.technicalInfoOf
import al.ahgitdevelopment.municion.domain.usecase.validateFeedback
import al.ahgitdevelopment.municion.firebase.CrashReporter
import al.ahgitdevelopment.municion.firebase.CurrentUserIdProvider
import al.ahgitdevelopment.municion.platform.DeviceInfo
import al.ahgitdevelopment.municion.platform.PlatformInfo
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.feedback_send_error
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Choices and validation errors of the feedback form. The message text lives in the screen (D8). */
data class FeedbackFormState(
    val deviceInfo: DeviceInfo,
    val type: FeedbackType? = null,
    val includeTechnical: Boolean = true,
    val errors: FeedbackErrors = FeedbackErrors(),
)

/**
 * Sends a suggestion, bug report or comment to the user's account; a Cloud Function mails it to the team.
 *
 * The key of the first attempt is kept for retries: if a failed write still reaches the server later, the retry hits
 * the create-only rule instead of storing the message twice (D9), and finding that key on the server ends the send.
 */
class FeedbackFormViewModel(
    private val repository: FeedbackRepository,
    private val platformInfo: PlatformInfo,
    private val currentUserId: CurrentUserIdProvider,
    private val crashReporter: CrashReporter,
) : ViewModel() {
    private val _state = MutableStateFlow(FeedbackFormState(deviceInfo = platformInfo.deviceInfo()))
    val state: StateFlow<FeedbackFormState> = _state.asStateFlow()

    private val _uiState = MutableStateFlow<FeedbackUiState>(FeedbackUiState.Idle)
    val uiState: StateFlow<FeedbackUiState> = _uiState.asStateFlow()

    private var pendingKey: String? = null

    fun selectType(type: FeedbackType) {
        _state.update { it.copy(type = type, errors = it.errors.copy(missingType = false)) }
    }

    fun setIncludeTechnical(include: Boolean) {
        _state.update { it.copy(includeTechnical = include) }
    }

    fun onMessageEdited() {
        _state.update { it.copy(errors = it.errors.copy(message = null)) }
    }

    fun send(message: String) {
        if (_uiState.value == FeedbackUiState.Sending || _uiState.value == FeedbackUiState.Sent) return
        val form = _state.value
        val errors = validateFeedback(form.type, message)
        _state.update { it.copy(errors = errors) }
        if (!errors.isValid || form.type == null) return

        val uid = currentUserId.currentUserId()
        if (uid == null) {
            fail(IllegalStateException("Feedback sent without a signed-in user")) // i18n-ignore: log only
            return
        }
        val key = pendingKey ?: repository.newKey(uid).also { pendingKey = it }
        val feedback =
            Feedback(
                type = form.type,
                message = message.trim(),
                technical = technicalInfoOf(form.deviceInfo, form.includeTechnical),
                locale = feedbackField(platformInfo.localeTag()),
            )
        _uiState.value = FeedbackUiState.Sending
        viewModelScope.launch {
            val result = repository.send(uid, key, feedback)
            when {
                result.isSuccess -> _uiState.value = FeedbackUiState.Sent
                // An earlier attempt reached the server after all: done, nothing to repeat.
                repository.isStored(uid, key) -> _uiState.value = FeedbackUiState.Sent
                else -> fail(result.exceptionOrNull() ?: IllegalStateException("Feedback send failed")) // i18n-ignore: log only
            }
        }
    }

    /** The screen showed the error: back to a form that can be sent again. */
    fun consumeError() {
        if (_uiState.value is FeedbackUiState.Error) _uiState.value = FeedbackUiState.Idle
    }

    private fun fail(cause: Throwable) {
        crashReporter.recordException(cause)
        _uiState.value = FeedbackUiState.Error(Res.string.feedback_send_error)
    }
}
