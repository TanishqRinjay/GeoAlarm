import Foundation

struct ArmedLocation: Codable {
    let id: String
    let name: String
    let lat: Double
    let lng: Double
    let outerRadiusMeters: Double
    let innerRadiusMeters: Double
    let pollIntervalMs: Int
    let alarmLoopDurationMs: Int
    let autoStopTimeoutMs: Int
}

/// Persists armed geofences natively so state survives app kill and JS bridge restarts.
final class ArmedLocationStore {
    private let defaults = UserDefaults.standard
    private let key = "geoalarm_armed_locations_json"

    func getAll() -> [ArmedLocation] {
        guard let data = defaults.data(forKey: key) else { return [] }
        return (try? JSONDecoder().decode([ArmedLocation].self, from: data)) ?? []
    }

    func get(_ id: String) -> ArmedLocation? {
        getAll().first { $0.id == id }
    }

    func put(_ location: ArmedLocation) {
        let remaining = getAll().filter { $0.id != location.id }
        save(remaining + [location])
    }

    func remove(_ id: String) {
        save(getAll().filter { $0.id != id })
    }

    func clear() {
        defaults.removeObject(forKey: key)
    }

    private func save(_ locations: [ArmedLocation]) {
        if let data = try? JSONEncoder().encode(locations) {
            defaults.set(data, forKey: key)
        }
    }
}
