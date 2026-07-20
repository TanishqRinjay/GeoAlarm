import { useEffect, useRef, useState } from 'react';
import { GoogleMap, useJsApiLoader } from '@react-google-maps/api';
import { Geolocation } from '@capacitor/geolocation';
import { config } from '../config';
import { CloseIcon, LocateIcon } from '../icons';

// 'marker' library + AdvancedMarkerElement (not the legacy Marker class) are required for
// vector map rendering with a Map ID — using the legacy Marker silently falls back to raster.
const LIBRARIES: ('places' | 'marker')[] = ['places', 'marker'];
const DEFAULT_CENTER = { lat: 20.5937, lng: 78.9629 }; // India centroid, arbitrary starting view
const MAP_CONTAINER_STYLE = { width: '100%', height: '100%' };

interface Props {
  onPick: (location: { name: string; lat: number; lng: number }) => void;
  onCancel: () => void;
}

function ClearableInput({
  value,
  onChange,
  onClear,
  placeholder,
}: {
  value: string;
  onChange: (value: string) => void;
  onClear: () => void;
  placeholder: string;
}) {
  return (
    <div style={{ position: 'relative' }}>
      <input
        type="text"
        className="input"
        placeholder={placeholder}
        value={value}
        onChange={(e) => onChange(e.target.value)}
        style={{ paddingRight: value ? 40 : undefined }}
      />
      {value && (
        <button
          onClick={onClear}
          aria-label="Clear"
          style={{
            position: 'absolute',
            top: '50%',
            right: 8,
            transform: 'translateY(-50%)',
            background: 'none',
            border: 'none',
            padding: 6,
            display: 'flex',
            color: 'var(--text)',
            cursor: 'pointer',
          }}
        >
          <CloseIcon size={16} />
        </button>
      )}
    </div>
  );
}

export function MapPickerScreen({ onPick, onCancel }: Props) {
  const { isLoaded } = useJsApiLoader({
    googleMapsApiKey: config.googleMapsApiKey,
    libraries: LIBRARIES,
  });
  const [pin, setPin] = useState(DEFAULT_CENTER);
  const [name, setName] = useState('');
  const [locating, setLocating] = useState(false);
  const [query, setQuery] = useState('');
  const [predictions, setPredictions] = useState<google.maps.places.AutocompletePrediction[]>([]);
  const [mapReady, setMapReady] = useState(false);
  const mapRef = useRef<google.maps.Map | null>(null);
  const autocompleteServiceRef = useRef<google.maps.places.AutocompleteService | null>(null);
  const placesServiceRef = useRef<google.maps.places.PlacesService | null>(null);
  const markerRef = useRef<google.maps.marker.AdvancedMarkerElement | null>(null);
  // Bundles the Autocomplete keystrokes + the one Place Details call per search into a single
  // billable session (much cheaper than per-request pricing) — reset after each Details call.
  const sessionTokenRef = useRef<google.maps.places.AutocompleteSessionToken | null>(null);

  useEffect(() => {
    if (!isLoaded) return;
    autocompleteServiceRef.current = new google.maps.places.AutocompleteService();
    // A detached div is enough for PlacesService — it doesn't need to be attached to a real map.
    placesServiceRef.current = new google.maps.places.PlacesService(document.createElement('div'));
    sessionTokenRef.current = new google.maps.places.AutocompleteSessionToken();
  }, [isLoaded]);

  // Create the AdvancedMarkerElement imperatively once the map instance is ready — this
  // library version has no JSX wrapper for it, unlike the legacy <Marker>.
  useEffect(() => {
    const map = mapRef.current;
    if (!mapReady || !map) return;

    const marker = new google.maps.marker.AdvancedMarkerElement({
      map,
      position: pin,
      gmpDraggable: true,
    });
    marker.addListener('dragend', () => {
      const position = marker.position;
      if (position) {
        const lat = typeof position.lat === 'function' ? position.lat() : position.lat;
        const lng = typeof position.lng === 'function' ? position.lng() : position.lng;
        setPin({ lat, lng });
      }
    });
    markerRef.current = marker;

    return () => {
      marker.map = null;
      markerRef.current = null;
    };
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [mapReady]);

  // Keep the marker in sync when pin changes from search/current-location/map-click.
  useEffect(() => {
    if (markerRef.current) markerRef.current.position = pin;
  }, [pin]);

  // Debounced prediction fetch — avoids firing a request on every keystroke.
  useEffect(() => {
    if (query.trim().length < 2 || !autocompleteServiceRef.current) {
      setPredictions([]);
      return;
    }
    const timeout = setTimeout(() => {
      autocompleteServiceRef.current?.getPlacePredictions(
        { input: query, sessionToken: sessionTokenRef.current ?? undefined },
        (results) => {
          setPredictions(results ?? []);
        }
      );
    }, 300);
    return () => clearTimeout(timeout);
  }, [query]);

  const handleSelectPrediction = (prediction: google.maps.places.AutocompletePrediction) => {
    setQuery(prediction.description);
    setPredictions([]);
    placesServiceRef.current?.getDetails(
      {
        placeId: prediction.place_id,
        fields: ['name', 'geometry'],
        sessionToken: sessionTokenRef.current ?? undefined,
      },
      (place) => {
        const location = place?.geometry?.location;
        if (location) {
          const next = { lat: location.lat(), lng: location.lng() };
          setPin(next);
          mapRef.current?.panTo(next);
          if (!name && place?.name) setName(place.name);
        }
        // A session ends with the Details call — start a fresh token for the next search.
        sessionTokenRef.current = new google.maps.places.AutocompleteSessionToken();
      }
    );
  };

  const handleUseCurrentLocation = async () => {
    setLocating(true);
    try {
      const position = await Geolocation.getCurrentPosition();
      const next = { lat: position.coords.latitude, lng: position.coords.longitude };
      setPin(next);
      mapRef.current?.panTo(next);
    } catch (err) {
      console.error('Failed to get current location', err);
    } finally {
      setLocating(false);
    }
  };

  if (!isLoaded) return <div className="screen" style={{ padding: 20 }}>Loading map…</div>;

  return (
    <div className="screen" style={{ position: 'fixed', inset: 0 }}>
      <div style={{ flexShrink: 0, padding: 12, position: 'relative' }}>
        <ClearableInput
          value={query}
          onChange={setQuery}
          onClear={() => { setQuery(''); setPredictions([]); }}
          placeholder="Search for a place"
        />
        {predictions.length > 0 && (
          <ul
            className="card"
            style={{
              position: 'absolute',
              top: '100%',
              left: 12,
              right: 12,
              marginTop: 4,
              listStyle: 'none',
              padding: 4,
              zIndex: 10,
              boxShadow: 'var(--shadow)',
              maxHeight: 240,
              overflowY: 'auto',
            }}
          >
            {predictions.map((prediction) => (
              <li
                key={prediction.place_id}
                onClick={() => handleSelectPrediction(prediction)}
                style={{ padding: 12, borderRadius: 'var(--radius-sm)', color: 'var(--text-h)' }}
              >
                {prediction.description}
              </li>
            ))}
          </ul>
        )}
      </div>

      <div style={{ flex: 1, minHeight: 0, position: 'relative' }}>
        <GoogleMap
          mapContainerStyle={MAP_CONTAINER_STYLE}
          center={pin}
          zoom={14}
          options={config.googleMapsMapId ? { mapId: config.googleMapsMapId } : undefined}
          onLoad={(map) => { mapRef.current = map; setMapReady(true); }}
          onClick={(e) => e.latLng && setPin({ lat: e.latLng.lat(), lng: e.latLng.lng() })}
        />

        {/* Maps JavaScript API has no built-in "my location" control (unlike the native
            Android/iOS SDKs) — this is a custom icon-only button standing in for it. */}
        <button
          className="btn btn-icon"
          onClick={handleUseCurrentLocation}
          disabled={locating}
          style={{ position: 'absolute', top: 52, right: 12, background: 'var(--bg)' }}
          aria-label="Use current location"
        >
          <LocateIcon />
        </button>
      </div>

      <div className="card" style={{ flexShrink: 0, margin: 12, borderRadius: 'var(--radius)' }}>
        <ClearableInput
          value={name}
          onChange={setName}
          onClear={() => setName('')}
          placeholder="Name this location"
        />

        <div style={{ marginTop: 10, display: 'flex', gap: 8 }}>
          <button className="btn btn-icon" onClick={onCancel} aria-label="Cancel">
            <CloseIcon />
          </button>
          <button
            className="btn btn-primary"
            style={{ flex: 1 }}
            disabled={!name.trim()}
            onClick={() => onPick({ name: name.trim(), ...pin })}
          >
            Save
          </button>
        </div>
      </div>
    </div>
  );
}
