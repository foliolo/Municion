package al.ahgitdevelopment.municion.platform

import androidx.compose.runtime.Composable

/** Runtime permissions Munición asks for. */
enum class AppPermission {
    /** Licence-expiry reminders: WRITE_CALENDAR on Android, full EventKit access on iOS. */
    CALENDAR,
}

/** Reflects whether a permission is granted and lets the UI trigger the system request dialog. */
interface PermissionRequester {
    val isGranted: Boolean

    fun request()
}

/**
 * Remembers a [PermissionRequester] for [permission]. Android wires the system permission dialog;
 * iOS mirrors the EventKit status.
 */
@Composable
expect fun rememberPermissionRequester(permission: AppPermission): PermissionRequester
