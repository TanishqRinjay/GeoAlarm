import UserNotifications

/// Local notification fallback for iOS, since there's no full-screen-over-lock-screen
/// equivalent to Android's USE_FULL_SCREEN_INTENT. Fires immediately with a "Stop" action;
/// if the app happens to be foregrounded, GeoAlarmPlugin also emits `alarmFired` so the
/// in-app AlarmScreen can show.
final class AlarmNotificationManager: NSObject {
    private static let categoryId = "GEOALARM_ALARM_CATEGORY"
    private static let stopActionId = "GEOALARM_STOP_ACTION"

    var onStopRequested: ((String) -> Void)?

    func setup() {
        let stopAction = UNNotificationAction(
            identifier: Self.stopActionId,
            title: "Stop",
            options: [.foreground]
        )
        let category = UNNotificationCategory(
            identifier: Self.categoryId,
            actions: [stopAction],
            intentIdentifiers: [],
            options: []
        )
        UNUserNotificationCenter.current().setNotificationCategories([category])
        UNUserNotificationCenter.current().delegate = self
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound]) { _, _ in }
    }

    func fire(id: String, name: String) {
        let content = UNMutableNotificationContent()
        content.title = "You've arrived"
        content.body = "You're near \(name)"
        content.sound = .default
        content.categoryIdentifier = Self.categoryId
        content.userInfo = ["locationId": id]

        let request = UNNotificationRequest(identifier: id, content: content, trigger: nil)
        UNUserNotificationCenter.current().add(request)
    }

    func dismiss(id: String) {
        UNUserNotificationCenter.current().removeDeliveredNotifications(withIdentifiers: [id])
    }
}

extension AlarmNotificationManager: UNUserNotificationCenterDelegate {
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        if response.actionIdentifier == Self.stopActionId || response.actionIdentifier == UNNotificationDefaultActionIdentifier {
            if let id = response.notification.request.content.userInfo["locationId"] as? String {
                onStopRequested?(id)
            }
        }
        completionHandler()
    }
}
