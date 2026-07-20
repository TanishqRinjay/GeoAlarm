import { registerPlugin } from '@capacitor/core';
import type { ArmedGeofence, AlarmFiredEvent, AlarmDismissedEvent } from '../types/models';

export interface ArmLocationOptions {
  id: string;
  name: string;
  lat: number;
  lng: number;
  outerRadiusMeters: number;
  innerRadiusMeters: number;
  pollIntervalMs: number;
  alarmLoopDurationMs: number;
  autoStopTimeoutMs: number;
}

export interface GeoAlarmPlugin {
  armLocation(opts: ArmLocationOptions): Promise<void>;
  disarmLocation(opts: { id: string }): Promise<void>;
  disarmAll(): Promise<void>;
  getArmedLocations(): Promise<{ locations: ArmedGeofence[] }>;
  dismissAlarm(opts: { id: string }): Promise<void>;
  requestForegroundPermission(): Promise<{ granted: boolean }>;
  requestBackgroundPermission(): Promise<{ granted: boolean }>;
  checkPermissionStatus(): Promise<{ foreground: string; background: string }>;
  addListener(
    eventName: 'alarmFired',
    listenerFunc: (data: AlarmFiredEvent) => void
  ): Promise<{ remove: () => Promise<void> }>;
  addListener(
    eventName: 'alarmDismissed',
    listenerFunc: (data: AlarmDismissedEvent) => void
  ): Promise<{ remove: () => Promise<void> }>;
}

export const GeoAlarm = registerPlugin<GeoAlarmPlugin>('GeoAlarm');
