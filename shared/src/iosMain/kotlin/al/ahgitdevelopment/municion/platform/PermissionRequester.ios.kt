package al.ahgitdevelopment.municion.platform

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import platform.EventKit.EKAuthorizationStatusFullAccess
import platform.EventKit.EKAuthorizationStatusNotDetermined
import platform.EventKit.EKEntityType
import platform.EventKit.EKEventStore
import platform.Foundation.NSURL
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.registerForRemoteNotifications
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionBadge
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue

// Notifications are requested here, right after authentication (see MainScreen).
@Composable
actual fun rememberPermissionRequester(permission: AppPermission): PermissionRequester =
    when (permission) {
        AppPermission.CALENDAR -> rememberCalendarRequester()
        AppPermission.NOTIFICATIONS -> IosPushPermissionRequester
    }

/**
 * Mirrors the EventKit authorization status, re-read every time the screen resumes (the system
 * prompt and the Settings app both send the app through the background). Undecided: [request]
 * shows the system prompt via [CalendarManager.ensureAccess]. Denied: iOS won't ask again, so
 * [request] opens the app's page in Settings.
 */
@Composable
private fun rememberCalendarRequester(): PermissionRequester {
    val calendarManager = koinInject<CalendarManager>()
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf(calendarStatus()) }
    LifecycleResumeEffect(Unit) {
        status = calendarStatus()
        onPauseOrDispose {}
    }
    return remember(status) {
        object : PermissionRequester {
            override val isGranted: Boolean = status == EKAuthorizationStatusFullAccess

            override fun request() {
                if (status == EKAuthorizationStatusNotDetermined) {
                    scope.launch {
                        calendarManager.ensureAccess()
                        status = calendarStatus()
                    }
                } else {
                    openAppSettings()
                }
            }
        }
    }
}

private fun calendarStatus() = EKEventStore.authorizationStatusForEntityType(EKEntityType.EKEntityTypeEvent)

private fun openAppSettings() {
    val url = NSURL.URLWithString(UIApplicationOpenSettingsURLString) ?: return
    UIApplication.sharedApplication.openURL(url, options = emptyMap<Any?, Any>(), completionHandler = null)
}

/**
 * Requests the iOS notification permission and, once granted, registers with APNs so Firebase
 * Messaging receives the device token (handled in AppDelegate.swift).
 *
 * [isGranted] is reported as `false` because iOS exposes the authorization status asynchronously;
 * this makes MainScreen call [request] after login. [request] is safe to call repeatedly — iOS
 * shows the system prompt only the first time and returns the existing decision afterwards.
 */
private object IosPushPermissionRequester : PermissionRequester {
    override val isGranted: Boolean = false

    override fun request() {
        val options = UNAuthorizationOptionAlert or UNAuthorizationOptionBadge or UNAuthorizationOptionSound
        UNUserNotificationCenter
            .currentNotificationCenter()
            .requestAuthorizationWithOptions(options) { granted, _ ->
                if (granted) {
                    dispatch_async(dispatch_get_main_queue()) {
                        UIApplication.sharedApplication.registerForRemoteNotifications()
                    }
                }
            }
    }
}
