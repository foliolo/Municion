import UIKit
import FirebaseMessaging
import UserNotifications

/// iOS push wiring, attached via `@UIApplicationDelegateAdaptor` in `iOSApp`.
///
/// The app does not ask for the notification permission nor call `registerForRemoteNotifications()`
/// today: no visible feature uses push, and App Review flags a prompt without one. This delegate is
/// kept so push works again as soon as a feature requests the permission and registers with APNs:
/// it only reacts to the resulting system callbacks, feeding the APNs token to Firebase Messaging
/// and displaying notifications.
///
/// Ordering: Firebase is configured in `iOSApp.init()` (App Check + `FirebaseApp.configure`). We do
/// NOT touch `Messaging` at launch — the first `Messaging` call happens in
/// `didRegisterForRemoteNotificationsWithDeviceToken`, which can only fire after an explicit
/// `registerForRemoteNotifications()`, so Firebase is guaranteed to be configured by then. Only the
/// (Firebase-independent) `UNUserNotificationCenter` delegate is set at launch.
final class AppDelegate: NSObject, UIApplicationDelegate, MessagingDelegate, UNUserNotificationCenterDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        return true
    }

    // APNs device token -> Firebase Messaging. Reached only after registering, so Firebase is configured.
    func application(
        _ application: UIApplication,
        didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data
    ) {
        Messaging.messaging().delegate = self
        Messaging.messaging().apnsToken = deviceToken
    }

    func application(
        _ application: UIApplication,
        didFailToRegisterForRemoteNotificationsWithError error: Error
    ) {
        #if DEBUG
        NSLog("APNs registration failed: %@", error.localizedDescription)
        #endif
    }

    // FCM registration token. Console/topic campaigns don't need it server-side, so the token is
    // only logged in debug builds — printing it in release would leak a push credential into the
    // device console, where any app-adjacent log reader could pick it up.
    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        #if DEBUG
        NSLog("FCM registration token: %@", fcmToken ?? "nil")
        #endif
    }

    // Show notifications while the app is in the foreground.
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .badge, .sound])
    }

    // Handle a tap on a delivered notification.
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        completionHandler()
    }
}
