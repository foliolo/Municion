package al.ahgitdevelopment.municion.auth

import al.ahgitdevelopment.municion.auth.SocialAuthUnavailableException.Reason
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
import kotlin.test.Test
import kotlin.test.assertEquals

class AuthErrorTest {
    private fun errorFor(message: String?) = AuthError.of(RuntimeException(message))

    @Test
    fun `R4 AC8 an unknown email is told there is no account`() {
        assertEquals(AuthError.NO_ACCOUNT, errorFor("There is no user record corresponding to this identifier."))
        assertEquals(AuthError.NO_ACCOUNT, errorFor("[auth/user-not-found] no such user"))
    }

    @Test
    fun `R4 AC8 a wrong password or credential is told the credentials are wrong`() {
        assertEquals(AuthError.WRONG_CREDENTIALS, errorFor("The password is invalid or the user does not have a password."))
        assertEquals(AuthError.WRONG_CREDENTIALS, errorFor("The supplied auth credential is incorrect, malformed or has expired."))
        assertEquals(AuthError.WRONG_CREDENTIALS, errorFor("[auth/wrong-password]"))
        assertEquals(AuthError.WRONG_CREDENTIALS, errorFor("[auth/invalid-credential]"))
    }

    @Test
    fun `R4 AC8 a weak password, an existing account, the network and too many attempts keep their causes`() {
        assertEquals(AuthError.WEAK_PASSWORD, errorFor("[auth/weak-password] Password should be at least 6 characters"))
        assertEquals(AuthError.ACCOUNT_EXISTS, errorFor("The email address is already in use by another account."))
        assertEquals(AuthError.ACCOUNT_EXISTS, errorFor("[auth/email-already-in-use]"))
        assertEquals(AuthError.NETWORK, errorFor("A network error (such as timeout) has occurred."))
        assertEquals(AuthError.TOO_MANY_ATTEMPTS, errorFor("We have blocked all requests from this device due to unusual activity."))
    }

    @Test
    fun `R4 AC8 a cancelled picker is a cancelled sign-in`() {
        assertEquals(AuthError.CANCELLED, errorFor("activity is cancelled by the user."))
    }

    @Test
    fun `R4 AC8 our own providers are classified by their reason, not by their message`() {
        assertEquals(AuthError.CANCELLED, AuthError.of(SocialAuthUnavailableException(Reason.CANCELLED, "x")))
        assertEquals(AuthError.NOT_CONFIGURED, AuthError.of(SocialAuthUnavailableException(Reason.NOT_CONFIGURED, "x")))
        assertEquals(AuthError.UNAVAILABLE, AuthError.of(SocialAuthUnavailableException(Reason.UNAVAILABLE, "network")))
    }

    @Test
    fun `R4 AC6 an unknown error is a generic message, never its own text`() {
        assertEquals(AuthError.UNKNOWN, errorFor("Something internal broke"))
        assertEquals(AuthError.UNKNOWN, errorFor(null))
    }

    @Test
    fun `R4 AC8 each cause shows its own translated message`() {
        val expected =
            mapOf(
                AuthError.NO_ACCOUNT to Res.string.error_no_account,
                AuthError.WRONG_CREDENTIALS to Res.string.error_wrong_credentials,
                AuthError.WEAK_PASSWORD to Res.string.error_weak_password,
                AuthError.ACCOUNT_EXISTS to Res.string.error_account_exists,
                AuthError.NETWORK to Res.string.error_network,
                AuthError.TOO_MANY_ATTEMPTS to Res.string.error_too_many_attempts,
                AuthError.CANCELLED to Res.string.error_sign_in_cancelled,
                AuthError.NOT_CONFIGURED to Res.string.error_provider_not_configured,
                AuthError.UNAVAILABLE to Res.string.error_sign_in_unavailable,
                AuthError.UNKNOWN to Res.string.error_unknown,
            )

        assertEquals(expected, AuthError.entries.associateWith { it.message })
    }
}
