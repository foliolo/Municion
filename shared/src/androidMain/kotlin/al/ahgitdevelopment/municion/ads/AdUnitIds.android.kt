package al.ahgitdevelopment.municion.ads

import al.ahgitdevelopment.municion.shared.BuildConfig
import android.content.Context
import android.content.pm.ApplicationInfo
import org.koin.mp.KoinPlatform

// Google's official test unit ids. Requested ONLY by debuggable builds, so development never
// generates traffic against the live unit ids (AdMob invalid-traffic policy).
private const val TEST_BANNER_UNIT = "ca-app-pub-3940256099942544/6300978111"
private const val TEST_NATIVE_UNIT = "ca-app-pub-3940256099942544/2247696110"

/**
 * Keys off the APK's own `debuggable` flag — the same signal [al.ahgitdevelopment.municion
 * .purchases.revenueCatApiKey] uses — rather than the `appBuildType` Gradle property. That
 * property is only injected by the fastlane lanes, so a release APK assembled from Android Studio
 * (or any build that forgets `-PappBuildType=release`) would silently request Google's test units:
 * zero revenue, and a store binary whose ad behaviour differs from what users are shown.
 * `FLAG_DEBUGGABLE` is written into the manifest by AGP per build type and cannot be forgotten.
 *
 * Resolved lazily: the object is first touched when an ad loads, long after Koin is started.
 */
actual object AdUnitIds {
    private val isDebuggable: Boolean by lazy {
        val context: Context = KoinPlatform.getKoin().get()
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    actual val bottomBanner: String
        get() = if (isDebuggable) TEST_BANNER_UNIT else BuildConfig.ADMOB_BOTTOM_BANNER_ID_ANDROID

    actual val nativeAdvanced: String
        get() = if (isDebuggable) TEST_NATIVE_UNIT else BuildConfig.ADMOB_NATIVE_ADVANCED_ID_ANDROID
}
