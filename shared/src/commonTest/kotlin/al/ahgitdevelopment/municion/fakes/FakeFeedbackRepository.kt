package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.domain.usecase.Feedback
import al.ahgitdevelopment.municion.domain.usecase.FeedbackRepository
import kotlinx.coroutines.CompletableDeferred

/** In-memory [FeedbackRepository]: hands out sequential keys, records sends and fails on demand. */
class FakeFeedbackRepository : FeedbackRepository {
    data class Sent(
        val uid: String,
        val key: String,
        val feedback: Feedback,
    )

    val keysIssued = mutableListOf<String>()
    val sent = mutableListOf<Sent>()
    var result: Result<Unit> = Result.success(Unit)

    /** When set, [send] suspends until it completes: a send in flight. */
    var gate: CompletableDeferred<Unit>? = null

    /** Keys the server already has, e.g. a failed write that the SDK delivered later. */
    val stored = mutableSetOf<String>()

    override fun newKey(uid: String): String = "key-${keysIssued.size + 1}".also { keysIssued += it }

    override suspend fun send(
        uid: String,
        key: String,
        feedback: Feedback,
    ): Result<Unit> {
        sent += Sent(uid, key, feedback)
        gate?.await()
        return result
    }

    override suspend fun isStored(
        uid: String,
        key: String,
    ): Boolean = key in stored
}
