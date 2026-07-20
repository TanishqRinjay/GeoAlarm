import { useEffect, useState } from 'react';
import type { SavedLocation } from '../types/models';
import { getSavedLocations } from '../storage/locationsStore';
import { config } from '../config';

/**
 * Dev-only screen (see App.tsx gating on import.meta.env.DEV). GPS is provided by the OS
 * (FusedLocationProviderClient / CLLocationManager), which the app's native plugin reads
 * directly — so "faking" a location means feeding the emulator/simulator itself, not JS.
 * This screen just computes convenient test coordinates and shows the adb/simulator commands.
 */

// Rough meters-per-degree at the given latitude (good enough for short test offsets).
function offsetCoordinate(lat: number, lng: number, metersNorth: number, metersEast: number) {
  const metersPerDegreeLat = 111_320;
  const metersPerDegreeLng = 111_320 * Math.cos((lat * Math.PI) / 180);
  return {
    lat: lat + metersNorth / metersPerDegreeLat,
    lng: lng + metersEast / metersPerDegreeLng,
  };
}

export function DebugMockLocationScreen({ onBack }: { onBack: () => void }) {
  const [locations, setLocations] = useState<SavedLocation[]>([]);

  useEffect(() => {
    getSavedLocations().then(setLocations);
  }, []);

  return (
    <div className="screen">
      <div className="screen-header" style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
        <button className="btn" onClick={onBack}>← Back</button>
        <h1 style={{ fontSize: 20 }}>Debug: Mock Location</h1>
      </div>

      <div className="screen-body">
        <p>
          GPS comes from the OS, not JS. Feed the emulator/simulator directly, then watch this
          app's Android logcat (tag <code>GeoAlarm/*</code>) or Xcode console for distance logs.
        </p>
        <ul>
          <li>
            Android emulator: <code>adb emu geo fix &lt;lng&gt; &lt;lat&gt;</code>
          </li>
          <li>iOS Simulator: Features → Location → Custom Location…</li>
        </ul>

        {locations.map((loc) => {
          const outerPoint = offsetCoordinate(loc.lat, loc.lng, config.outerGeofenceRadiusMeters + 50, 0);
          const insideOuterPoint = offsetCoordinate(loc.lat, loc.lng, config.outerGeofenceRadiusMeters - 50, 0);
          const insideInnerPoint = offsetCoordinate(loc.lat, loc.lng, config.innerAlarmRadiusMeters - 20, 0);

          return (
            <div key={loc.id} className="card" style={{ marginTop: 12 }}>
              <strong style={{ color: 'var(--text-h)' }}>{loc.name}</strong>{' '}
              {loc.armed ? '(armed)' : '(not armed)'}
              <table style={{ marginTop: 8, borderCollapse: 'collapse' }}>
                <tbody>
                  <tr>
                    <td>Destination</td>
                    <td><code>adb emu geo fix {loc.lng} {loc.lat}</code></td>
                  </tr>
                  <tr>
                    <td>Just outside outer radius (should not trigger)</td>
                    <td><code>adb emu geo fix {outerPoint.lng} {outerPoint.lat}</code></td>
                  </tr>
                  <tr>
                    <td>Just inside outer radius (starts foreground service)</td>
                    <td><code>adb emu geo fix {insideOuterPoint.lng} {insideOuterPoint.lat}</code></td>
                  </tr>
                  <tr>
                    <td>Just inside inner radius (fires alarm)</td>
                    <td><code>adb emu geo fix {insideInnerPoint.lng} {insideInnerPoint.lat}</code></td>
                  </tr>
                </tbody>
              </table>
            </div>
          );
        })}
        {locations.length === 0 && <p className="empty-state">No saved locations yet — add one first.</p>}
      </div>
    </div>
  );
}
