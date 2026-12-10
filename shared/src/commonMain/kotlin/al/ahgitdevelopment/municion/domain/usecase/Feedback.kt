package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.platform.AppPlatform
import al.ahgitdevelopment.municion.platform.DeviceInfo

enum class FeedbackType { SUGGESTION, BUG, OTHER }

data class TechnicalInfo(
    val platform: AppPlatform,
    val appVersion: String,
    val appBuild: String,
    val osVersion: String,
    val deviceModel: String,
)

data class Feedback(
    val type: FeedbackType,
    val message: String,
    val technical: TechnicalInfo?,
    val locale: String,
)

interface FeedbackRepository {
    fun newKey(uid: String): String

    suspend fun send(
        uid: String,
        key: String,
        feedback: Feedback,
    ): Result<Unit>
}

enum class FeedbackMessageError { TOO_SHORT, TOO_LONG }

data class FeedbackErrors(
    val missingType: Boolean = false,
    val message: FeedbackMessageError? = null,
) {
    val isValid: Boolean get() = !missingType && message == null
}

fun validateFeedback(
    type: FeedbackType?,
    message: String,
): FeedbackErrors = TODO("T20")

fun technicalInfoOf(
    device: DeviceInfo,
    include: Boolean,
): TechnicalInfo? = TODO("T20")

fun feedbackField(value: String): String = TODO("T20")
