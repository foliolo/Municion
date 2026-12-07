package al.ahgitdevelopment.municion.domain.usecase

/** How a signed-in user proves their identity again before a sensitive operation. */
enum class ReauthMethod { APPLE, GOOGLE, PASSWORD }

/** Account operations behind account deletion. Implemented over Firebase Auth in `auth/`. */
interface AccountGateway {
    /** Sign-in methods linked to the current user; empty for anonymous or signed-out users. */
    fun linkedMethods(): Set<ReauthMethod>

    /** A fresh Sign in with Apple, then a best-effort revocation of the Apple token. */
    suspend fun reauthenticateAndRevokeApple(): Result<Unit>

    /** A fresh Google sign-in used to re-authenticate the current user. */
    suspend fun reauthenticateWithGoogle(): Result<Unit>

    suspend fun reauthenticateWithPassword(password: String): Result<Unit>

    suspend fun deleteAccount(): Result<Unit>
}
