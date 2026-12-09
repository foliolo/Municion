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
 * Deletes the current account, always re-authenticating first so Firebase's recent-login check
 * passes: Apple users sign in with Apple again (which also lets the Apple token be revoked, Apple's
 * account-deletion rule), Google users with Google, and email users with their password. Anonymous
 * users are deleted directly. Cloud data is wiped server-side by the "Delete User Data" extension
 * once the auth user goes.
 */
class DeleteAccountUseCase(
    private val gateway: AccountGateway,
) {
    /** The re-authentication deleting the current account needs, or null when it needs none. */
    fun requiredReauthentication(): ReauthMethod? = REAUTH_PRECEDENCE.firstOrNull { it in gateway.linkedMethods() }

    /** [password] is only used, and required, when [requiredReauthentication] is [ReauthMethod.PASSWORD]. */
    suspend operator fun invoke(password: String? = null): DeleteAccountResult {
        val method = requiredReauthentication()
        if (method != null && !reauthenticate(method, password)) {
            return DeleteAccountResult.ReauthenticationFailed(method)
        }
        return if (gateway.deleteAccount().isSuccess) DeleteAccountResult.Deleted else DeleteAccountResult.DeletionFailed
    }

    private suspend fun reauthenticate(
        method: ReauthMethod,
        password: String?,
    ): Boolean =
        when (method) {
            ReauthMethod.APPLE -> gateway.reauthenticateAndRevokeApple().isSuccess
            ReauthMethod.GOOGLE -> gateway.reauthenticateWithGoogle().isSuccess
            ReauthMethod.PASSWORD -> !password.isNullOrEmpty() && gateway.reauthenticateWithPassword(password).isSuccess
        }

    private companion object {
        /** D3: Apple first (its token must be revoked), then Google, then password. */
        val REAUTH_PRECEDENCE = listOf(ReauthMethod.APPLE, ReauthMethod.GOOGLE, ReauthMethod.PASSWORD)
    }
}
