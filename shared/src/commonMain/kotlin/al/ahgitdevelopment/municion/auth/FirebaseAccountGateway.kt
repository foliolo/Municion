package al.ahgitdevelopment.municion.auth

import al.ahgitdevelopment.municion.domain.usecase.AccountGateway
import al.ahgitdevelopment.municion.domain.usecase.ReauthMethod
import dev.gitlive.firebase.auth.EmailAuthProvider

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

    override suspend fun reauthenticateWithGoogle(): Result<Unit> = socialAuthProvider.reauthenticateWithGoogle()

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        val email =
            authRepository.getCurrentUser()?.email
                ?: return Result.failure(IllegalStateException("No email to re-authenticate with"))
        return authRepository.reauthenticate(EmailAuthProvider.credential(email, password))
    }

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
