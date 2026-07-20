export const config = {
  // Google Maps API key for rendering maps and calculating geolocation distances
  // Set via VITE_GOOGLE_MAPS_API_KEY environment variable
  googleMapsApiKey: import.meta.env.VITE_GOOGLE_MAPS_API_KEY as string,

  // Optional Map ID for modern vector-style maps in Google Maps API
  // Create in Cloud Console: Maps Platform -> Map Management
  // Falls back to classic raster style if not set
  googleMapsMapId: import.meta.env.VITE_GOOGLE_MAPS_MAP_ID as string | undefined,

  // Outer geofence radius in meters - used for general area detection
  // Triggers location monitoring when user is within this radius
  outerGeofenceRadiusMeters: 1500,

  // Inner alarm radius in meters - triggers alarm when user enters this zone
  // Must be smaller than outerGeofenceRadiusMeters
  innerAlarmRadiusMeters: 1000,

  // Frequency of location polling in milliseconds when app is in foreground
  // Determines how often location is checked for geofence boundaries
  foregroundPollIntervalMs: 15_000,

  // Duration of each alarm loop cycle in milliseconds
  // Controls how long an alarm notification is shown before auto-dismissing
  alarmLoopDurationMs: 15_000,

  // Auto-stop timeout in milliseconds for the background alarm service
  // Stops monitoring after this duration if user hasn't interacted with alarm
  autoStopTimeoutMs: 15_000,

  // Maximum number of geofence locations that can be armed simultaneously
  // Prevents resource exhaustion from monitoring too many locations at once
  maxConcurrentArmedLocations: 10,
};
