package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.fakes.FakeAccountGateway
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeleteAccountUseCaseTest {
    private val gateway = FakeAccountGateway()
    private val deleteAccount = DeleteAccountUseCase(gateway)

    @Test
    fun `AC16 an Apple user is re-authenticated and revoked before deletion`() =
        runTest {
            gateway.linked = setOf(ReauthMethod.APPLE)

            val result = deleteAccount()

            assertEquals(DeleteAccountResult.Deleted, result)
            assertEquals(listOf("apple", "delete"), gateway.calls)
        }

    @Test
    fun `AC16 an anonymous user is deleted without re-authentication`() =
        runTest {
            val result = deleteAccount()

            assertEquals(DeleteAccountResult.Deleted, result)
            assertEquals(listOf("delete"), gateway.calls)
        }

    @Test
    fun `R2 a failed deletion is reported`() =
        runTest {
            gateway.deleteResult = Result.failure(IllegalStateException("boom"))

            assertEquals(DeleteAccountResult.DeletionFailed, deleteAccount())
        }

    @Test
    fun `AC13 an email user re-authenticates with the password before deletion`() =
        runTest {
            gateway.linked = setOf(ReauthMethod.PASSWORD)

            val result = deleteAccount(password = "s3cret")

            assertEquals(DeleteAccountResult.Deleted, result)
            assertEquals(listOf("password:s3cret", "delete"), gateway.calls)
        }

    @Test
    fun `AC14 a Google user signs in with Google again before deletion`() =
        runTest {
            gateway.linked = setOf(ReauthMethod.GOOGLE)

            val result = deleteAccount()

            assertEquals(DeleteAccountResult.Deleted, result)
            assertEquals(listOf("google", "delete"), gateway.calls)
        }

    @Test
    fun `AC15 a wrong password leaves the account intact`() =
        runTest {
            gateway.linked = setOf(ReauthMethod.PASSWORD)
            gateway.passwordResult = Result.failure(IllegalArgumentException("wrong password"))

            val result = deleteAccount(password = "bad")

            assertEquals(DeleteAccountResult.ReauthenticationFailed(ReauthMethod.PASSWORD), result)
            assertEquals(listOf("password:bad"), gateway.calls)
        }

    @Test
    fun `AC15 an email user without a password is not deleted`() =
        runTest {
            gateway.linked = setOf(ReauthMethod.PASSWORD)

            val result = deleteAccount()

            assertEquals(DeleteAccountResult.ReauthenticationFailed(ReauthMethod.PASSWORD), result)
            assertTrue(gateway.calls.isEmpty())
        }

    @Test
    fun `AC15 a cancelled Google sign-in leaves the account intact`() =
        runTest {
            gateway.linked = setOf(ReauthMethod.GOOGLE)
            gateway.googleResult = Result.failure(IllegalStateException("cancelled"))

            val result = deleteAccount()

            assertEquals(DeleteAccountResult.ReauthenticationFailed(ReauthMethod.GOOGLE), result)
            assertEquals(listOf("google"), gateway.calls)
        }

    @Test
    fun `AC15 a cancelled Apple sign-in leaves the account intact`() =
        runTest {
            gateway.linked = setOf(ReauthMethod.APPLE)
            gateway.appleResult = Result.failure(IllegalStateException("cancelled"))

            val result = deleteAccount()

            assertEquals(DeleteAccountResult.ReauthenticationFailed(ReauthMethod.APPLE), result)
            assertEquals(listOf("apple"), gateway.calls)
        }

    @Test
    fun `AC16 Apple takes precedence over Google and password`() =
        runTest {
            gateway.linked = setOf(ReauthMethod.PASSWORD, ReauthMethod.GOOGLE, ReauthMethod.APPLE)

            assertEquals(ReauthMethod.APPLE, deleteAccount.requiredReauthentication())
            deleteAccount(password = "s3cret")
            assertEquals(listOf("apple", "delete"), gateway.calls)
        }

    @Test
    fun `AC14 Google takes precedence over password`() =
        runTest {
            gateway.linked = setOf(ReauthMethod.PASSWORD, ReauthMethod.GOOGLE)

            assertEquals(ReauthMethod.GOOGLE, deleteAccount.requiredReauthentication())
            deleteAccount(password = "s3cret")
            assertEquals(listOf("google", "delete"), gateway.calls)
        }

    @Test
    fun `AC13 an email-only user needs the password`() {
        gateway.linked = setOf(ReauthMethod.PASSWORD)

        assertEquals(ReauthMethod.PASSWORD, deleteAccount.requiredReauthentication())
    }

    @Test
    fun `AC16 an anonymous user needs no re-authentication`() {
        assertNull(deleteAccount.requiredReauthentication())
    }
}
