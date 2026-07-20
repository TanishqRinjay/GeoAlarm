import type { AlarmFiredEvent } from '../types/models';
import { GeoAlarm } from '../plugins/geoAlarmPlugin';

interface Props {
  alarm: AlarmFiredEvent;
  onDismissed: () => void;
}

export function AlarmScreen({ alarm, onDismissed }: Props) {
  const handleStop = async () => {
    await GeoAlarm.dismissAlarm({ id: alarm.id });
    onDismissed();
  };

  return (
    <div
      style={{
        position: 'fixed',
        inset: 0,
        // Deliberately theme-independent — an urgent alarm screen should look
        // the same regardless of the device's light/dark setting.
        background: '#111318',
        color: '#fff',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        gap: 28,
        zIndex: 1000,
        padding: 24,
        textAlign: 'center',
      }}
    >
      <h1 style={{ color: '#fff', fontSize: 26 }}>You've arrived at {alarm.name}</h1>
      <button
        onClick={handleStop}
        style={{
          fontSize: 20,
          fontWeight: 600,
          padding: '18px 56px',
          borderRadius: 999,
          border: 'none',
          background: '#e5484d',
          color: '#fff',
        }}
      >
        Stop
      </button>
    </div>
  );
}
