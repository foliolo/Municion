package al.ahgitdevelopment.municion.domain.usecase

sealed interface DeleteAccountResult {
    data object Deleted : DeleteAccountResult

    /** Re-authentication failed or was cancelled; the account is untouched. */
    data class ReauthenticationFailed(
        val method: ReauthMethod,
    ) : DeleteAccountResult

    data object DeletionFailed : DeleteAccountResult
}

/**
 * Deletes the current account. Apple users first sign in with Apple again, which satisfies
 * Firebase's recent-login requirement and lets the Apple token be revoked (Apple's account-deletion
 * rule). Cloud data is wiped server-side by the "Delete User Data" extension once the auth user goes.
 */
class DeleteAccountUseCase(
    private val gateway: AccountGateway,
) {
    /** The re-authentication deleting the current account needs, or null when it needs none. */
    fun requiredReauthentication(): ReauthMethod? = ReauthMethod.APPLE.takeIf { it in gateway.linkedMethods() }

    suspend operator fun invoke(password: String? = null): DeleteAccountResult {
        if (ReauthMethod.APPLE in gateway.linkedMethods() && gateway.reauthenticateAndRevokeApple().isFailure) {
            return DeleteAccountResult.ReauthenticationFailed(ReauthMethod.APPLE)
        }
        return if (gateway.deleteAccount().isSuccess) DeleteAccountResult.Deleted else DeleteAccountResult.DeletionFailed
    }
}
