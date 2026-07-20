import Capacitor
import CoreLocation

@objc(GeoAlarmPlugin)
public class GeoAlarmPlugin: CAPPlugin {
    private let store = ArmedLocationStore()
    private let regionMonitor = RegionMonitor()
    private let innerRadiusChecker = InnerRadiusChecker()
    private let notificationManager = AlarmNotificationManager()
    // Keyed by location id so multiple alarms firing close together don't clobber each other's audio.
    private var audioPlayers: [String: AlarmAudioPlayer] = [:]

    override public func load() {
        regionMonitor.delegate = self
        innerRadiusChecker.delegate = self
        notificationManager.setup()
        notificationManager.onStopRequested = { [weak self] id in
            self?.stopAlarm(id: id)
        }
    }

    private func stopAlarm(id: String) {
        audioPlayers.removeValue(forKey: id)?.stop()
        notificationManager.dismiss(id: id)
        notifyListeners("alarmDismissed", data: ["id": id])
    }

    @objc func armLocation(_ call: CAPPluginCall) {
        guard
            let id = call.getString("id"),
            let name = call.getString("name"),
            let lat = call.getDouble("lat"),
            let lng = call.getDouble("lng"),
            let outerRadiusMeters = call.getDouble("outerRadiusMeters"),
            let innerRadiusMeters = call.getDouble("innerRadiusMeters"),
            let pollIntervalMs = call.getInt("pollIntervalMs"),
            let alarmLoopDurationMs = call.getInt("alarmLoopDurationMs"),
            let autoStopTimeoutMs = call.getInt("autoStopTimeoutMs")
        else {
            call.reject("Missing required arguments")
            return
        }

        let location = ArmedLocation(
            id: id, name: name, lat: lat, lng: lng,
            outerRadiusMeters: outerRadiusMeters, innerRadiusMeters: innerRadiusMeters,
            pollIntervalMs: pollIntervalMs, alarmLoopDurationMs: alarmLoopDurationMs,
            autoStopTimeoutMs: autoStopTimeoutMs
        )
        store.put(location)
        regionMonitor.startMonitoring(id: id, lat: lat, lng: lng, radiusMeters: outerRadiusMeters)
        call.resolve()
    }

    @objc func disarmLocation(_ call: CAPPluginCall) {
        guard let id = call.getString("id") else {
            call.reject("id is required")
            return
        }
        store.remove(id)
        regionMonitor.stopMonitoring(id: id)
        innerRadiusChecker.stopChecking(id: id)
        call.resolve()
    }

    @objc func disarmAll(_ call: CAPPluginCall) {
        regionMonitor.stopMonitoringAll()
        store.clear()
        call.resolve()
    }

    @objc func getArmedLocations(_ call: CAPPluginCall) {
        let locations = store.getAll().map { l -> [String: Any] in
            ["id": l.id, "name": l.name, "lat": l.lat, "lng": l.lng]
        }
        call.resolve(["locations": locations])
    }

    @objc func dismissAlarm(_ call: CAPPluginCall) {
        guard let id = call.getString("id") else {
            call.reject("id is required")
            return
        }
        stopAlarm(id: id)
        call.resolve()
    }

    @objc func requestForegroundPermission(_ call: CAPPluginCall) {
        regionMonitor.requestWhenInUseAuthorization()
        call.resolve(["granted": isForegroundGranted()])
    }

    @objc func requestBackgroundPermission(_ call: CAPPluginCall) {
        regionMonitor.requestAlwaysAuthorization()
        call.resolve(["granted": isBackgroundGranted()])
    }

    @objc func checkPermissionStatus(_ call: CAPPluginCall) {
        call.resolve([
            "foreground": isForegroundGranted() ? "granted" : "prompt",
            "background": isBackgroundGranted() ? "granted" : "prompt"
        ])
    }

    private func isForegroundGranted() -> Bool {
        let status = regionMonitor.authorizationStatus
        return status == .authorizedWhenInUse || status == .authorizedAlways
    }

    private func isBackgroundGranted() -> Bool {
        regionMonitor.authorizationStatus == .authorizedAlways
    }
}

extension GeoAlarmPlugin: RegionMonitorDelegate {
    func regionMonitor(_ monitor: RegionMonitor, didEnterRegionForId id: String) {
        guard let target = store.get(id) else { return }
        innerRadiusChecker.startChecking(target)
    }

    func regionMonitor(_ monitor: RegionMonitor, didExitRegionForId id: String) {
        innerRadiusChecker.stopChecking(id: id)
    }
}

extension GeoAlarmPlugin: InnerRadiusCheckerDelegate {
    func innerRadiusChecker(_ checker: InnerRadiusChecker, didReachInnerRadiusFor location: ArmedLocation) {
        let player = AlarmAudioPlayer()
        audioPlayers[location.id] = player
        player.play(autoStopTimeoutMs: location.autoStopTimeoutMs) { [weak self] in
            self?.audioPlayers.removeValue(forKey: location.id)
            self?.notificationManager.dismiss(id: location.id)
            self?.notifyListeners("alarmDismissed", data: ["id": location.id])
        }
        notificationManager.fire(id: location.id, name: location.name)
        notifyListeners("alarmFired", data: [
            "id": location.id, "name": location.name, "lat": location.lat, "lng": location.lng
        ])
    }
}
