package al.ahgitdevelopment.municion.ui.viewmodel

import al.ahgitdevelopment.municion.auth.AuthError
import al.ahgitdevelopment.municion.resources.Res
import al.ahgitdevelopment.municion.resources.error_enter_email
import al.ahgitdevelopment.municion.resources.error_enter_password
import al.ahgitdevelopment.municion.resources.error_invalid_email
import al.ahgitdevelopment.municion.resources.error_password_min_length
import al.ahgitdevelopment.municion.resources.error_passwords_not_match
import al.ahgitdevelopment.municion.ui.UiText
import al.ahgitdevelopment.municion.util.isValidEmail

private const val MIN_PASSWORD_LENGTH = 6

/**
 * The first problem with the email and password typed to sign in, or null. [confirmPassword] is given
 * when creating or linking an account, and must match [password].
 */
fun credentialsError(
    email: String,
    password: String,
    confirmPassword: String? = null,
): UiText? =
    when {
        email.isBlank() -> UiText(Res.string.error_enter_email)
        !isValidEmail(email) -> UiText(Res.string.error_invalid_email)
        password.isBlank() -> UiText(Res.string.error_enter_password)
        password.length < MIN_PASSWORD_LENGTH -> UiText(Res.string.error_password_min_length, listOf(MIN_PASSWORD_LENGTH))
        confirmPassword != null && password != confirmPassword -> UiText(Res.string.error_passwords_not_match)
        else -> null
    }

/** What the screen says when signing in or linking the account fails with [error]. */
fun authErrorMessage(error: Throwable): UiText = UiText(AuthError.of(error).message)
