import { useState } from 'react';
import { Geolocation } from '@capacitor/geolocation';
import { GeoAlarm } from '../plugins/geoAlarmPlugin';

type Step = 'foreground-rationale' | 'background-rationale' | 'done';

interface Props {
  onComplete: (granted: boolean) => void;
}

export function PermissionDisclosureScreen({ onComplete }: Props) {
  const [step, setStep] = useState<Step>('foreground-rationale');

  const requestForeground = async () => {
    const result = await Geolocation.requestPermissions({ permissions: ['location'] });
    if (result.location !== 'granted') {
      onComplete(false);
      return;
    }
    setStep('background-rationale');
  };

  const requestBackground = async () => {
    try {
      const { granted } = await GeoAlarm.requestBackgroundPermission();
      onComplete(granted);
    } catch {
      // Native GeoAlarm plugin not implemented yet — treat as not granted.
      onComplete(false);
    }
  };

  const isForeground = step === 'foreground-rationale';

  return (
    <div className="screen" style={{ justifyContent: 'center', alignItems: 'center', padding: 24 }}>
      <div className="card" style={{ maxWidth: 360, textAlign: 'center' }}>
        <h2>{isForeground ? 'Location access needed' : 'Background location needed'}</h2>
        <p>
          {isForeground
            ? "GeoAlarm needs your location to know when you're near a saved destination."
            : 'To wake you up near your destination even when the app is closed, GeoAlarm needs "Allow all the time" location access. You can change this later in system settings.'}
        </p>
        <button
          className="btn btn-primary"
          style={{ marginTop: 16, width: '100%' }}
          onClick={isForeground ? requestForeground : requestBackground}
        >
          {isForeground ? 'Continue' : 'Allow background location'}
        </button>
      </div>
    </div>
  );
}
