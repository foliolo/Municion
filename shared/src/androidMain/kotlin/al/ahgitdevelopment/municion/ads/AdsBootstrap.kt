package al.ahgitdevelopment.municion.ads

import al.ahgitdevelopment.municion.firebase.CrashReporter
import android.app.Activity
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.mp.KoinPlatform

/**
 * App-startup ads wiring (called from MainActivity.onCreate — UMP needs an Activity).
 *
 * Flow: skip entirely if the user removed ads → gather UMP consent → once ads can be requested,
 * initialize MobileAds (once, on a background thread: #61). The banner and the native ad pool load
 * themselves afterwards (the list screens trigger [NativeAdManager.loadAds] once they compose).
 */
object AdsBootstrap {
    private val sdkInitializer = AdsSdkInitializer(CoroutineScope(SupervisorJob() + Dispatchers.IO))

    fun gatherConsentAndInitializeAds(activity: Activity) {
        val koin = KoinPlatform.getKoin()
        val removeAds = koin.get<RemoveAdsManager>()
        if (removeAds.hasRemovedAds.value) return

        val crashReporter = koin.get<CrashReporter>()
        val appContext = activity.applicationContext
        val consentManager = GoogleMobileAdsConsentManager.getInstance(activity)
        consentManager.gatherConsent(activity) { error ->
            error?.let { crashReporter.log("UMP consent error: ${it.errorCode} ${it.message}") }
            sdkInitializer.initializeIfAllowed(consentManager.canRequestAds) {
                MobileAds.initialize(appContext) { _ -> }
            }
        }
    }
}
