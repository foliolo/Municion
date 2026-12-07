package al.ahgitdevelopment.municion.domain.usecase

import al.ahgitdevelopment.municion.fakes.FakeAccountGateway
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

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
}
