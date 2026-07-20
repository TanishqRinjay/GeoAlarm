import { useEffect, useState } from 'react';
import type { SavedLocation } from '../types/models';
import { getSavedLocations, addSavedLocation, deleteSavedLocation, setArmedState } from '../storage/locationsStore';
import { MapPickerScreen } from './MapPickerScreen';
import { PermissionDisclosureScreen } from './PermissionDisclosureScreen';
import { DebugMockLocationScreen } from './DebugMockLocationScreen';
import { hasRequiredPermissions } from '../permissions';
import { GeoAlarm } from '../plugins/geoAlarmPlugin';
import { config } from '../config';
import { PlusIcon, TrashIcon } from '../icons';

async function armNatively(location: SavedLocation) {
  await GeoAlarm.armLocation({
    id: location.id,
    name: location.name,
    lat: location.lat,
    lng: location.lng,
    outerRadiusMeters: config.outerGeofenceRadiusMeters,
    innerRadiusMeters: config.innerAlarmRadiusMeters,
    pollIntervalMs: config.foregroundPollIntervalMs,
    alarmLoopDurationMs: config.alarmLoopDurationMs,
    autoStopTimeoutMs: config.autoStopTimeoutMs,
  });
}

export function LocationListScreen() {
  const [locations, setLocations] = useState<SavedLocation[]>([]);
  const [showPicker, setShowPicker] = useState(false);
  const [showDebug, setShowDebug] = useState(false);
  const [pendingArmTarget, setPendingArmTarget] = useState<SavedLocation | null>(null);

  const refresh = () => getSavedLocations().then(setLocations);

  useEffect(() => {
    refresh();
  }, []);

  const handlePick = async (location: { name: string; lat: number; lng: number }) => {
    await addSavedLocation(location);
    setShowPicker(false);
    refresh();
  };

  const handleToggleArmed = async (location: SavedLocation) => {
    if (location.armed) {
      await GeoAlarm.disarmLocation({ id: location.id });
      await setArmedState(location.id, false);
      refresh();
      return;
    }
    if (await hasRequiredPermissions()) {
      await armNatively(location);
      await setArmedState(location.id, true);
      refresh();
    } else {
      setPendingArmTarget(location);
    }
  };

  const handleDelete = async (id: string) => {
    await deleteSavedLocation(id);
    refresh();
  };

  if (showPicker) {
    return <MapPickerScreen onPick={handlePick} onCancel={() => setShowPicker(false)} />;
  }

  if (pendingArmTarget) {
    return (
      <PermissionDisclosureScreen
        onComplete={async (granted) => {
          if (granted) {
            await armNatively(pendingArmTarget);
            await setArmedState(pendingArmTarget.id, true);
            refresh();
          }
          setPendingArmTarget(null);
        }}
      />
    );
  }

  if (showDebug) {
    return <DebugMockLocationScreen onBack={() => setShowDebug(false)} />;
  }

  return (
    <div className="screen">
      <div className="screen-header" style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
        <h1>GeoAlarm</h1>
        <button className="btn btn-icon" onClick={() => setShowPicker(true)} aria-label="Add destination">
          <PlusIcon />
        </button>
      </div>

      <div className="screen-body">
        {locations.length === 0 && <p className="empty-state">No saved destinations yet. Tap + to add one.</p>}

        {locations.map((location) => (
          <div className="list-item" key={location.id}>
            <span className="list-item-name">{location.name}</span>
            {location.armed && <span className="badge">Armed</span>}
            <button
              className={location.armed ? 'btn btn-danger' : 'btn btn-primary'}
              onClick={() => handleToggleArmed(location)}
            >
              {location.armed ? 'Disarm' : 'Arm'}
            </button>
            <button className="btn btn-icon" onClick={() => handleDelete(location.id)} aria-label="Delete">
              <TrashIcon />
            </button>
          </div>
        ))}

        {import.meta.env.DEV && (
          <button className="btn" style={{ marginTop: 20 }} onClick={() => setShowDebug(true)}>
            Debug: Mock Location
          </button>
        )}
      </div>
    </div>
  );
}
