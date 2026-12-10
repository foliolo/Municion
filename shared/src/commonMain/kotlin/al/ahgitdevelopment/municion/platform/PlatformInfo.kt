package al.ahgitdevelopment.municion.platform

enum class AppPlatform { ANDROID, IOS }

/** What the app and the device say about themselves. The feedback form shows it before anything is sent. */
data class DeviceInfo(
    val platform: AppPlatform,
    val appVersion: String,
    val appBuild: String,
    val osVersion: String,
    val deviceModel: String,
)

/**
 * Thin port over the app bundle and the device.
 *
 * Android: PackageManager and Build. iOS: NSBundle, UIDevice and the `uname` machine identifier.
 */
interface PlatformInfo {
    fun deviceInfo(): DeviceInfo

    /** BCP 47 tag of the language the app resolves its texts with, e.g. `es-ES`. */
    fun localeTag(): String
}
