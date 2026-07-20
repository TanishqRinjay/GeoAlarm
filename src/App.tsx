import { useEffect, useState } from 'react';
import { LocationListScreen } from './screens/LocationListScreen';
import { AlarmScreen } from './screens/AlarmScreen';
import { GeoAlarm } from './plugins/geoAlarmPlugin';
import type { AlarmFiredEvent } from './types/models';

function App() {
  const [activeAlarm, setActiveAlarm] = useState<AlarmFiredEvent | null>(null);

  useEffect(() => {
    const firedHandle = GeoAlarm.addListener('alarmFired', (data) => setActiveAlarm(data));
    const dismissedHandle = GeoAlarm.addListener('alarmDismissed', (data) => {
      setActiveAlarm((current) => (current?.id === data.id ? null : current));
    });
    return () => {
      firedHandle.then((h) => h.remove());
      dismissedHandle.then((h) => h.remove());
    };
  }, []);

  if (activeAlarm) {
    return <AlarmScreen alarm={activeAlarm} onDismissed={() => setActiveAlarm(null)} />;
  }

  return <LocationListScreen />;
}

export default App;
