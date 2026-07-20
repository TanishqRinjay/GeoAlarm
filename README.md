# GeoAlarm

A mobile geofencing application that triggers alarms when users enter specified geographic locations. Built with React, Capacitor, and Google Maps.

## Features

- **Location Management**: Add, edit, and manage multiple geolocated alarm points
- **Geofence Monitoring**: Set custom geofence boundaries with outer and inner alarm radii
- **Real-time Alerts**: Get notified when entering a monitored location with local notifications
- **Map Integration**: Visual map-based location picker using Google Maps
- **Cross-platform**: Runs on iOS and Android via Capacitor
- **Permission Management**: Handles location and notification permissions with user disclosure
- **Debug Mode**: Mock location testing for development

## Tech Stack

- **Frontend**: React 19 with TypeScript
- **Mobile Framework**: Capacitor 8 (iOS/Android native bridge)
- **Maps**: Google Maps API with React wrapper
- **Build Tool**: Vite 8
- **Linting**: Oxlint
- **Location Services**: Capacitor Geolocation plugin
- **Notifications**: Capacitor Local Notifications
- **Storage**: Capacitor Preferences (device storage)

## Getting Started

### Prerequisites

- Node.js 18+
- npm or yarn
- Google Maps API key (with Maps and Places APIs enabled)
- Xcode (for iOS) or Android Studio (for Android)

### Installation

1. Clone the repository:
```bash
git clone <repository-url>
cd geoalarm
```

2. Install dependencies:
```bash
npm install
```

3. Create `.env.local` file in the project root with your Google Maps API key:
```env
VITE_GOOGLE_MAPS_API_KEY=your_api_key_here
VITE_GOOGLE_MAPS_MAP_ID=your_map_id_here  # Optional: for vector map styling
```

4. Start the development server:
```bash
npm run dev
```

The app will be available at `http://localhost:5173`

## Build

### Web Build
```bash
npm run build
```

### iOS Build
```bash
npm run build
npx cap copy
npx cap open ios
```

Build and run from Xcode.

### Android Build
```bash
npm run build
npx cap copy
npx cap open android
```

Build and run from Android Studio.

## Project Structure

```
src/
├── App.tsx                      # Main app component with alarm state management
├── config.ts                    # Centralized configuration for geofence settings
├── main.tsx                     # React DOM entry point
├── permissions.ts               # Permission handling and checks
├── icons.tsx                    # UI icon components
├── types/
│   └── models.ts               # TypeScript type definitions
├── plugins/
│   └── geoAlarmPlugin.ts       # Native Capacitor plugin integration
├── storage/
│   └── locationsStore.ts       # Local storage management for saved locations
└── screens/
    ├── LocationListScreen.tsx  # Main list of managed locations
    ├── MapPickerScreen.tsx     # Map-based location selection
    ├── AlarmScreen.tsx         # Active alarm notification UI
    ├── PermissionDisclosureScreen.tsx  # Permission request flow
    └── DebugMockLocationScreen.tsx     # Testing location mocking
```

## Configuration

All app settings are managed in `src/config.ts`:

| Setting | Default | Description |
|---------|---------|-------------|
| `outerGeofenceRadiusMeters` | 1500m | Outer boundary for area detection |
| `innerAlarmRadiusMeters` | 1000m | Inner boundary that triggers alarm |
| `foregroundPollIntervalMs` | 15s | Location check frequency while app is active |
| `alarmLoopDurationMs` | 15s | Alarm notification display duration |
| `autoStopTimeoutMs` | 15s | Auto-stop duration for background monitoring |
| `maxConcurrentArmedLocations` | 10 | Max number of simultaneously monitored locations |

## Development

### Run Linter
```bash
npm run lint
```

### Type Checking
The build process runs TypeScript compilation automatically:
```bash
npm run build
```

## Key Workflows

### Adding a Location
1. Open the app and navigate to the location list
2. Tap "Add Location" to open the map picker
3. Select a location on the map
4. Configure geofence settings (optional)
5. Save location for monitoring

### Arming/Disarming
- Toggle the armed status of any location from the list
- When armed, the location is monitored in the background
- Notifications appear when geofence boundaries are crossed

### Handling Alarms
- When alarm fires, fullscreen notification is displayed
- User can dismiss or snooze the alarm
- Location continues monitoring after alarm dismissal

## Permissions

The app requires:
- **Location**: Continuous access to GPS for geofence monitoring
- **Notifications**: Permission to send local alerts

Permission requests follow best practices with clear disclosure screens explaining why each is needed.

## Notes for Developers

- Location updates continue in the background when app is minimized
- The inner and outer geofence radii work together to reduce false alarms
- Configuration values can be tuned based on device performance and UX feedback
- Mock location screen is available for testing without real GPS movement

## License

Private project
