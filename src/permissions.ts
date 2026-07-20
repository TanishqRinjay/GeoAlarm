import { Geolocation } from '@capacitor/geolocation';
import { GeoAlarm } from './plugins/geoAlarmPlugin';

export async function hasRequiredPermissions(): Promise<boolean> {
  const foreground = await Geolocation.checkPermissions();
  if (foreground.location !== 'granted') return false;

  try {
    const { background } = await GeoAlarm.checkPermissionStatus();
    return background === 'granted';
  } catch {
    // Native GeoAlarm plugin not implemented yet.
    return false;
  }
}
