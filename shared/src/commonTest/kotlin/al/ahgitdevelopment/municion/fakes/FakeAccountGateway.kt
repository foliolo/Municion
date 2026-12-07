package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.domain.usecase.AccountGateway
import al.ahgitdevelopment.municion.domain.usecase.ReauthMethod

/** Scripted [AccountGateway] that records the calls it receives, in order. */
class FakeAccountGateway(
    var linked: Set<ReauthMethod> = emptySet(),
) : AccountGateway {
    val calls = mutableListOf<String>()
    var appleResult: Result<Unit> = Result.success(Unit)
    var deleteResult: Result<Unit> = Result.success(Unit)

    override fun linkedMethods(): Set<ReauthMethod> = linked

    override suspend fun reauthenticateAndRevokeApple(): Result<Unit> {
        calls += "apple"
        return appleResult
    }

    override suspend fun deleteAccount(): Result<Unit> {
        calls += "delete"
        return deleteResult
    }
}
