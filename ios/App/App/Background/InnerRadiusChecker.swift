import CoreLocation
import os.log

protocol InnerRadiusCheckerDelegate: AnyObject {
    func innerRadiusChecker(_ checker: InnerRadiusChecker, didReachInnerRadiusFor location: ArmedLocation)
}

/// Started on outer-region entry. iOS gives limited background execution time per wake —
/// unlike Android's foreground service, this cannot poll indefinitely, so it relies on
/// standard location updates delivered during the wake window plus subsequent region
/// entry/exit events (UIBackgroundModes: location) rather than a persistent loop.
final class InnerRadiusChecker: NSObject {
    private let locationManager = CLLocationManager()
    private var targets: [String: ArmedLocation] = [:]
    weak var delegate: InnerRadiusCheckerDelegate?

    override init() {
        super.init()
        locationManager.delegate = self
        locationManager.allowsBackgroundLocationUpdates = true
        locationManager.pausesLocationUpdatesAutomatically = false
        locationManager.desiredAccuracy = kCLLocationAccuracyNearestTenMeters
    }

    func startChecking(_ target: ArmedLocation) {
        targets[target.id] = target
        locationManager.startUpdatingLocation()
    }

    func stopChecking(id: String) {
        targets.removeValue(forKey: id)
        if targets.isEmpty {
            locationManager.stopUpdatingLocation()
        }
    }
}

extension InnerRadiusChecker: CLLocationManagerDelegate {
    func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let current = locations.last else { return }

        for target in targets.values {
            let targetLocation = CLLocation(latitude: target.lat, longitude: target.lng)
            let distance = current.distance(from: targetLocation)
            os_log("Distance to %{public}@: %{public}fm", target.name, distance)

            if distance <= target.innerRadiusMeters {
                // Alarm audio + dismiss UI wired in a later build step.
                os_log("INNER RADIUS REACHED for %{public}@ (id=%{public}@)", target.name, target.id)
                delegate?.innerRadiusChecker(self, didReachInnerRadiusFor: target)
                stopChecking(id: target.id)
            }
        }
    }
}
