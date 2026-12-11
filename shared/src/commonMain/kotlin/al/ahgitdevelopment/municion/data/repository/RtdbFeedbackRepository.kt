package al.ahgitdevelopment.municion.data.repository

import al.ahgitdevelopment.municion.domain.usecase.Feedback
import al.ahgitdevelopment.municion.domain.usecase.FeedbackRepository
import al.ahgitdevelopment.municion.domain.usecase.FeedbackType
import al.ahgitdevelopment.municion.platform.AppPlatform
import dev.gitlive.firebase.database.DataSnapshot
import dev.gitlive.firebase.database.FirebaseDatabase
import dev.gitlive.firebase.database.ServerValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration.Companion.seconds

/**
 * Writes a message and the per-user throttle stamp in one `updateChildren` on `users/{uid}`, so the rules see both
 * together (`database.rules.json`: create-only messages, one per minute). Not part of the sync outbox: messages are
 * never read back by the app.
 */
class RtdbFeedbackRepository(
    private val database: FirebaseDatabase,
) : FeedbackRepository {
    override fun newKey(uid: String): String =
        checkNotNull(database.reference("users/$uid/feedback").push().key) { "push() returned no key" }

    override suspend fun send(
        uid: String,
        key: String,
        feedback: Feedback,
    ): Result<Unit> =
        try {
            database.reference("users/$uid").updateChildren(feedbackUpdate(key, feedback, ServerValue.TIMESTAMP))
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Without network GitLive gives up after ~2 s; the SDK keeps the write and may deliver it later.
            Result.failure(e)
        }

    /**
     * Read only while connected: offline, the local cache still holds the failed write itself and would read as stored.
     * Any error or a slow answer counts as "not stored", so the form shows its error.
     */
    override suspend fun isStored(
        uid: String,
        key: String,
    ): Boolean =
        try {
            withTimeoutOrNull(STORED_CHECK_TIMEOUT) {
                snapshot(".info/connected").value<Boolean>() && snapshot("users/$uid/feedback/$key").exists
            } ?: false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            false
        }

    private suspend fun snapshot(path: String): DataSnapshot = database.reference(path).valueEvents.first()
}

private val STORED_CHECK_TIMEOUT = 5.seconds

/**
 * Paths relative to `users/{uid}`. Values are strings (iOS turns booleans into 0/1) except [serverTime], which goes
 * in both `createdAt` and `feedbackMeta/lastAt`: the rules require both to equal the server's `now`. `lastId` names
 * the message, so a write cannot carry more than one.
 */
fun feedbackUpdate(
    key: String,
    feedback: Feedback,
    serverTime: Any,
): Map<String, Any> {
    val message = "feedback/$key"
    return buildMap {
        put("$message/type", feedback.type.wireValue)
        put("$message/message", feedback.message)
        put("$message/createdAt", serverTime)
        put("$message/locale", feedback.locale)
        feedback.technical?.let { technical ->
            put("$message/platform", technical.platform.wireValue)
            put("$message/appVersion", technical.appVersion)
            put("$message/appBuild", technical.appBuild)
            put("$message/osVersion", technical.osVersion)
            put("$message/deviceModel", technical.deviceModel)
        }
        put("feedbackMeta/lastAt", serverTime)
        put("feedbackMeta/lastId", key)
    }
}

private val FeedbackType.wireValue: String
    get() =
        when (this) {
            FeedbackType.SUGGESTION -> "suggestion"
            FeedbackType.BUG -> "bug"
            FeedbackType.OTHER -> "other"
        }

private val AppPlatform.wireValue: String
    get() =
        when (this) {
            AppPlatform.ANDROID -> "android"
            AppPlatform.IOS -> "ios"
        }
