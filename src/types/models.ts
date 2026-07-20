export interface SavedLocation {
  id: string;
  name: string;
  lat: number;
  lng: number;
  armed: boolean;
}

export interface ArmedGeofence {
  id: string;
  name: string;
  lat: number;
  lng: number;
}

export interface AlarmFiredEvent {
  id: string;
  name: string;
  lat: number;
  lng: number;
}

export interface AlarmDismissedEvent {
  id: string;
}
