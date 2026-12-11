package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.platform.AppPlatform
import al.ahgitdevelopment.municion.platform.DeviceInfo

/** Limits shared with `database.rules.json`, which measures text with the same `length`. */
const val FEEDBACK_MESSAGE_MIN_LENGTH = 10
const val FEEDBACK_MESSAGE_MAX_LENGTH = 2000
const val FEEDBACK_FIELD_MAX_LENGTH = 64

private const val UNKNOWN_FIELD = "unknown"

enum class FeedbackType { SUGGESTION, BUG, OTHER }

/** What the user agrees to attach to a message; mirrors [DeviceInfo], fitted to the rules. */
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

/**
 * Stores a message in the user's account, from where a Cloud Function mails it to the team.
 * Implemented over Realtime Database in `data/repository/RtdbFeedbackRepository`.
 */
interface FeedbackRepository {
    /** A fresh key for a message; reusing it on a retry keeps the message from being stored twice. */
    fun newKey(uid: String): String

    suspend fun send(
        uid: String,
        key: String,
        feedback: Feedback,
    ): Result<Unit>

    /**
     * Whether the server already has the message under [key]. A send can fail on the client and still reach the
     * server later, when the SDK delivers the queued write; then a retry is rejected as a duplicate.
     */
    suspend fun isStored(
        uid: String,
        key: String,
    ): Boolean
}

enum class FeedbackMessageError { TOO_SHORT, TOO_LONG }

data class FeedbackErrors(
    val missingType: Boolean = false,
    val message: FeedbackMessageError? = null,
) {
    val isValid: Boolean get() = !missingType && message == null
}

/** Checks what the rules check, on the trimmed message, so a valid form is never rejected by the server. */
fun validateFeedback(
    type: FeedbackType?,
    message: String,
): FeedbackErrors {
    val length = message.trim().length
    return FeedbackErrors(
        missingType = type == null,
        message =
            when {
                length < FEEDBACK_MESSAGE_MIN_LENGTH -> FeedbackMessageError.TOO_SHORT
                length > FEEDBACK_MESSAGE_MAX_LENGTH -> FeedbackMessageError.TOO_LONG
                else -> null
            },
    )
}

/** The five device values to attach, or `null` when the user unticked them. */
fun technicalInfoOf(
    device: DeviceInfo,
    include: Boolean,
): TechnicalInfo? =
    if (!include) {
        null
    } else {
        TechnicalInfo(
            platform = device.platform,
            appVersion = feedbackField(device.appVersion),
            appBuild = feedbackField(device.appBuild),
            osVersion = feedbackField(device.osVersion),
            deviceModel = feedbackField(device.deviceModel),
        )
    }

/** A short field as the rules accept it: trimmed, 1 to [FEEDBACK_FIELD_MAX_LENGTH] characters. */
fun feedbackField(value: String): String = value.trim().take(FEEDBACK_FIELD_MAX_LENGTH).ifEmpty { UNKNOWN_FIELD }
