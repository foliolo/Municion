package al.ahgitdevelopment.municion.platform

import androidx.compose.runtime.Composable

/** Runtime permissions Munición asks for. */
enum class AppPermission {
    /** Licence-expiry reminders: WRITE_CALENDAR on Android, full EventKit access on iOS. */
    CALENDAR,

    /** POST_NOTIFICATIONS — FCM notifications (Android 13+). */
    NOTIFICATIONS,
}

/** Reflects whether a permission is granted and lets the UI trigger the system request dialog. */
interface PermissionRequester {
    val isGranted: Boolean

    fun request()
}

/** Used on platforms/versions where the permission is not a runtime concern (iOS, Android < 13). */
object AlwaysGrantedPermissionRequester : PermissionRequester {
    override val isGranted: Boolean = true

    override fun request() = Unit
}

/**
 * Remembers a [PermissionRequester] for [permission]. Android wires the system permission dialog;
 * iOS mirrors the EventKit status for the calendar and asks for push permission via APNs.
 */
@Composable
expect fun rememberPermissionRequester(permission: AppPermission): PermissionRequester
