package al.ahgitdevelopment.municion.auth

import al.ahgitdevelopment.municion.domain.usecase.AccountGateway
import al.ahgitdevelopment.municion.domain.usecase.ReauthMethod

/** [AccountGateway] over Firebase Auth (GitLive) and the platform social sign-in providers. */
class FirebaseAccountGateway(
    private val authRepository: FirebaseAuthRepository,
    private val socialAuthProvider: SocialAuthProvider,
) : AccountGateway {
    override fun linkedMethods(): Set<ReauthMethod> {
        val user = authRepository.getCurrentUser()?.takeUnless { it.isAnonymous } ?: return emptySet()
        return user.providerData.mapNotNullTo(mutableSetOf()) { PROVIDER_METHODS[it.providerId] }
    }

    override suspend fun reauthenticateAndRevokeApple(): Result<Unit> = socialAuthProvider.reauthenticateAndRevokeApple()

    // Not called yet: DeleteAccountUseCase only re-authenticates Apple users until T33.
    override suspend fun reauthenticateWithGoogle(): Result<Unit> =
        Result.failure(UnsupportedOperationException("Google re-authentication"))

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Password re-authentication"))

    override suspend fun deleteAccount(): Result<Unit> = authRepository.deleteAccount()

    private companion object {
        val PROVIDER_METHODS =
            mapOf(
                "apple.com" to ReauthMethod.APPLE,
                "google.com" to ReauthMethod.GOOGLE,
                "password" to ReauthMethod.PASSWORD,
            )
    }
}
