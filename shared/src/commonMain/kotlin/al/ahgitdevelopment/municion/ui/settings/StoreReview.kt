package al.ahgitdevelopment.municion.ui.settings

import al.ahgitdevelopment.municion.platform.AppPlatform

private const val ANDROID_PACKAGE = "al.ahgitdevelopment.municion"
private const val APP_STORE_ID = "6778791673"

/**
 * Review page of the store, in the order to try. Android: the Play Store app, then its web page for devices without
 * it. iOS: the App Store link always opens, in the App Store or in Safari. No in-app review API from a button: both
 * stores ask not to.
 */
fun storeReviewUris(platform: AppPlatform): List<String> =
    when (platform) {
        AppPlatform.ANDROID ->
            listOf(
                "market://details?id=$ANDROID_PACKAGE",
                "https://play.google.com/store/apps/details?id=$ANDROID_PACKAGE",
            )
        AppPlatform.IOS -> listOf("https://apps.apple.com/app/id$APP_STORE_ID?action=write-review")
    }

/**
 * Opens the first of [uris] that an app can handle; returns `false` if none could. [open] throws
 * [IllegalArgumentException] when no app handles a link, as `UriHandler.openUri` does on Android.
 */
fun openFirstUri(
    uris: List<String>,
    open: (String) -> Unit,
): Boolean =
    uris.any { uri ->
        try {
            open(uri)
            true
        } catch (e: IllegalArgumentException) {
            false
        }
    }
