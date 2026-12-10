package al.ahgitdevelopment.municion.ui.forms.feedback

import al.ahgitdevelopment.municion.domain.usecase.FeedbackErrors
import al.ahgitdevelopment.municion.domain.usecase.FeedbackRepository
import al.ahgitdevelopment.municion.domain.usecase.FeedbackType
import al.ahgitdevelopment.municion.firebase.CrashReporter
import al.ahgitdevelopment.municion.firebase.CurrentUserIdProvider
import al.ahgitdevelopment.municion.platform.DeviceInfo
import al.ahgitdevelopment.municion.platform.PlatformInfo
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.StateFlow

data class FeedbackFormState(
    val deviceInfo: DeviceInfo,
    val type: FeedbackType? = null,
    val includeTechnical: Boolean = true,
    val errors: FeedbackErrors = FeedbackErrors(),
)

class FeedbackFormViewModel(
    private val repository: FeedbackRepository,
    private val platformInfo: PlatformInfo,
    private val currentUserId: CurrentUserIdProvider,
    private val crashReporter: CrashReporter,
) : ViewModel() {
    val state: StateFlow<FeedbackFormState> get() = TODO("T22")
    val uiState: StateFlow<FeedbackUiState> get() = TODO("T22")

    fun selectType(type: FeedbackType): Unit = TODO("T22")

    fun setIncludeTechnical(include: Boolean): Unit = TODO("T22")

    fun onMessageEdited(): Unit = TODO("T22")

    fun send(message: String): Unit = TODO("T22")

    fun consumeError(): Unit = TODO("T22")
}
