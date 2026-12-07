package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.domain.usecase.AccountGateway
import al.ahgitdevelopment.municion.domain.usecase.ReauthMethod

/** Scripted [AccountGateway] that records the calls it receives, in order. */
class FakeAccountGateway(
    var linked: Set<ReauthMethod> = emptySet(),
) : AccountGateway {
    val calls = mutableListOf<String>()
    var appleResult: Result<Unit> = Result.success(Unit)
    var googleResult: Result<Unit> = Result.success(Unit)
    var passwordResult: Result<Unit> = Result.success(Unit)
    var deleteResult: Result<Unit> = Result.success(Unit)

    override fun linkedMethods(): Set<ReauthMethod> = linked

    override suspend fun reauthenticateAndRevokeApple(): Result<Unit> {
        calls += "apple"
        return appleResult
    }

    override suspend fun reauthenticateWithGoogle(): Result<Unit> {
        calls += "google"
        return googleResult
    }

    override suspend fun reauthenticateWithPassword(password: String): Result<Unit> {
        calls += "password:$password"
        return passwordResult
    }

    override suspend fun deleteAccount(): Result<Unit> {
        calls += "delete"
        return deleteResult
    }
}
