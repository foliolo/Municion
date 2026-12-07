package al.ahgitdevelopment.municion.fakes

import al.ahgitdevelopment.municion.firebase.CrashReporter

/** Records exceptions instead of sending them to Crashlytics. */
class FakeCrashReporter : CrashReporter() {
    val recorded = mutableListOf<Throwable>()

    override fun log(message: String) = Unit

    override fun recordException(throwable: Throwable) {
        recorded += throwable
    }

    override fun setUserId(userId: String?) = Unit

    override fun setCustomKey(
        key: String,
        value: String,
    ) = Unit

    override fun setEnabled(enabled: Boolean) = Unit
}
