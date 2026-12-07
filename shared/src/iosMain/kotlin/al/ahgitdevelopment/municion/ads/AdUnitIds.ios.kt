package al.ahgitdevelopment.municion.ads

import al.ahgitdevelopment.municion.shared.BuildConfig

// The live/test choice is made at build time in shared/build.gradle.kts (appBuildType), so the
// App Store binary only ever contains the live unit ids and there is no runtime branch here.
actual object AdUnitIds {
    actual val bottomBanner: String = BuildConfig.ADMOB_BOTTOM_BANNER_ID_IOS

    actual val nativeAdvanced: String = BuildConfig.ADMOB_NATIVE_ADVANCED_ID_IOS
}
