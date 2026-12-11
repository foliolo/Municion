package al.ahgitdevelopment.municion.ads

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Starts the Mobile Ads SDK at most once and never on the caller's thread.
 *
 * The UMP consent callback runs on the main thread during startup; `MobileAds.initialize` does disk
 * and network work there and caused startup ANRs (#61). Google recommends initializing from a
 * background thread, so the call is launched on [scope] (an IO scope in production).
 */
internal class AdsSdkInitializer(
    private val scope: CoroutineScope,
) {
    private val started = AtomicBoolean(false)

    /**
     * Launches [initialize] on [scope] if [canRequestAds] (UMP consent) and it has not been launched
     * before. Returns whether it launched.
     */
    fun initializeIfAllowed(
        canRequestAds: Boolean,
        initialize: () -> Unit,
    ): Boolean {
        if (!canRequestAds || !started.compareAndSet(false, true)) return false
        scope.launch { initialize() }
        return true
    }
}
