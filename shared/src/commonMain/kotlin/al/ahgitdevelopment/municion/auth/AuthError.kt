package al.ahgitdevelopment.municion.auth

import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.error_account_exists
import al.ahgitdevelopment.municion.resources.error_network
import al.ahgitdevelopment.municion.resources.error_no_account
import al.ahgitdevelopment.municion.resources.error_provider_not_configured
import al.ahgitdevelopment.municion.resources.error_sign_in_cancelled
import al.ahgitdevelopment.municion.resources.error_sign_in_unavailable
import al.ahgitdevelopment.municion.resources.error_too_many_attempts
import al.ahgitdevelopment.municion.resources.error_unknown
import al.ahgitdevelopment.municion.resources.error_weak_password
import al.ahgitdevelopment.municion.resources.error_wrong_credentials
import org.jetbrains.compose.resources.StringResource

/** Why signing in failed, as far as the user needs to know; [message] is what the screen shows. */
enum class AuthError(
    val message: StringResource,
) {
    NO_ACCOUNT(Res.string.error_no_account),
    WRONG_CREDENTIALS(Res.string.error_wrong_credentials),
    WEAK_PASSWORD(Res.string.error_weak_password),
    ACCOUNT_EXISTS(Res.string.error_account_exists),
    NETWORK(Res.string.error_network),
    TOO_MANY_ATTEMPTS(Res.string.error_too_many_attempts),
    CANCELLED(Res.string.error_sign_in_cancelled),
    NOT_CONFIGURED(Res.string.error_provider_not_configured),
    UNAVAILABLE(Res.string.error_sign_in_unavailable),
    UNKNOWN(Res.string.error_unknown),
    ;

    companion object {
        /** Firebase tells the cause only in its message; our own providers say it in their [SocialAuthUnavailableException.reason]. */
        fun of(error: Throwable): AuthError {
            if (error is SocialAuthUnavailableException) return error.reason.toAuthError()
            val message = error.message.orEmpty()

            fun mentions(vararg parts: String) = parts.any { message.contains(it, ignoreCase = true) }
            return when {
                mentions("no user record", "user-not-found") -> NO_ACCOUNT
                mentions("password is invalid", "wrong-password", "credential is incorrect", "invalid-credential") -> WRONG_CREDENTIALS
                mentions("weak") -> WEAK_PASSWORD
                mentions("already in use", "email-already") -> ACCOUNT_EXISTS
                mentions("network") -> NETWORK
                mentions("blocked") -> TOO_MANY_ATTEMPTS
                mentions("cancel") -> CANCELLED
                mentions("not configured") -> NOT_CONFIGURED
                else -> UNKNOWN
            }
        }

        private fun SocialAuthUnavailableException.Reason.toAuthError(): AuthError =
            when (this) {
                SocialAuthUnavailableException.Reason.CANCELLED -> CANCELLED
                SocialAuthUnavailableException.Reason.NOT_CONFIGURED -> NOT_CONFIGURED
                SocialAuthUnavailableException.Reason.UNAVAILABLE -> UNAVAILABLE
            }
    }
}
