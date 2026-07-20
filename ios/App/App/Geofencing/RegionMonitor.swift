import CoreLocation

protocol RegionMonitorDelegate: AnyObject {
    func regionMonitor(_ monitor: RegionMonitor, didEnterRegionForId id: String)
    func regionMonitor(_ monitor: RegionMonitor, didExitRegionForId id: String)
}

/// Wraps CLLocationManager region monitoring for outer-radius geofences.
/// iOS caps monitored regions at 20 system-wide, well above the ~5-10 concurrent target.
final class RegionMonitor: NSObject {
    private let locationManager = CLLocationManager()
    weak var delegate: RegionMonitorDelegate?

    override init() {
        super.init()
        locationManager.delegate = self
        locationManager.allowsBackgroundLocationUpdates = true
        locationManager.pausesLocationUpdatesAutomatically = false
    }

    func requestWhenInUseAuthorization() {
        locationManager.requestWhenInUseAuthorization()
    }

    func requestAlwaysAuthorization() {
        locationManager.requestAlwaysAuthorization()
    }

    var authorizationStatus: CLAuthorizationStatus {
        locationManager.authorizationStatus
    }

    func startMonitoring(id: String, lat: Double, lng: Double, radiusMeters: Double) {
        let region = CLCircularRegion(
            center: CLLocationCoordinate2D(latitude: lat, longitude: lng),
            radius: radiusMeters,
            identifier: id
        )
        region.notifyOnEntry = true
        region.notifyOnExit = true
        locationManager.startMonitoring(for: region)
    }

    func stopMonitoring(id: String) {
        if let region = locationManager.monitoredRegions.first(where: { $0.identifier == id }) {
            locationManager.stopMonitoring(for: region)
        }
    }

    func stopMonitoringAll() {
        locationManager.monitoredRegions.forEach { locationManager.stopMonitoring(for: $0) }
    }
}

extension RegionMonitor: CLLocationManagerDelegate {
    func locationManager(_ manager: CLLocationManager, didEnterRegion region: CLRegion) {
        delegate?.regionMonitor(self, didEnterRegionForId: region.identifier)
    }

    func locationManager(_ manager: CLLocationManager, didExitRegion region: CLRegion) {
        delegate?.regionMonitor(self, didExitRegionForId: region.identifier)
    }
}
