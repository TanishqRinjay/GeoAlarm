import { Preferences } from '@capacitor/preferences';
import type { SavedLocation } from '../types/models';

const STORAGE_KEY = 'geoalarm.savedLocations';

async function readAll(): Promise<SavedLocation[]> {
  const { value } = await Preferences.get({ key: STORAGE_KEY });
  return value ? JSON.parse(value) : [];
}

async function writeAll(locations: SavedLocation[]): Promise<void> {
  await Preferences.set({ key: STORAGE_KEY, value: JSON.stringify(locations) });
}

export async function getSavedLocations(): Promise<SavedLocation[]> {
  return readAll();
}

export async function addSavedLocation(
  location: Omit<SavedLocation, 'id' | 'armed'>
): Promise<SavedLocation> {
  const locations = await readAll();
  const newLocation: SavedLocation = { ...location, id: crypto.randomUUID(), armed: false };
  await writeAll([...locations, newLocation]);
  return newLocation;
}

export async function deleteSavedLocation(id: string): Promise<void> {
  const locations = await readAll();
  await writeAll(locations.filter((l) => l.id !== id));
}

export async function setArmedState(id: string, armed: boolean): Promise<void> {
  const locations = await readAll();
  await writeAll(locations.map((l) => (l.id === id ? { ...l, armed } : l)));
}
