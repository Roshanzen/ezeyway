export interface ResolvedAddress {
  locality: string;
  district: string;
  municipality?: string;
  formattedAddress: string;
  latitude: number;
  longitude: number;
  source: 'google' | 'nominatim' | 'cache' | 'fallback';
}

export interface NepalQuickPreset {
  id: string;
  locality: string;
  municipality: string;
  district: string;
  latitude: number;
  longitude: number;
}

export const DEFAULT_KATHMANDU_COORDS = {
  latitude: 27.7172,
  longitude: 85.3240,
};

export const NEPAL_QUICK_PRESETS: NepalQuickPreset[] = [
  { id: 'np-jhamsikhel', locality: 'Jhamsikhel', municipality: 'Lalitpur', district: 'Lalitpur', latitude: 27.6789, longitude: 85.3095 },
  { id: 'np-thamel', locality: 'Thamel', municipality: 'Kathmandu', district: 'Kathmandu', latitude: 27.7154, longitude: 85.3123 },
  { id: 'np-baneshwor', locality: 'New Baneshwor', municipality: 'Kathmandu', district: 'Kathmandu', latitude: 27.6915, longitude: 85.3420 },
  { id: 'np-lokanthali', locality: 'Lokanthali', municipality: 'Madhyapur Thimi', district: 'Bhaktapur', latitude: 27.6744, longitude: 85.3601 },
  { id: 'np-pulchowk', locality: 'Pulchowk', municipality: 'Lalitpur', district: 'Lalitpur', latitude: 27.6782, longitude: 85.3169 },
  { id: 'np-boudha', locality: 'Boudha', municipality: 'Kathmandu', district: 'Kathmandu', latitude: 27.7215, longitude: 85.3620 },
  { id: 'np-patan', locality: 'Patan Dhoka', municipality: 'Lalitpur', district: 'Lalitpur', latitude: 27.6752, longitude: 85.3248 },
  { id: 'np-durbarmarg', locality: 'Durbar Marg', municipality: 'Kathmandu', district: 'Kathmandu', latitude: 27.7107, longitude: 85.3175 },
  { id: 'np-lazimpat', locality: 'Lazimpat', municipality: 'Kathmandu', district: 'Kathmandu', latitude: 27.7218, longitude: 85.3202 },
  { id: 'np-koteshwor', locality: 'Koteshwor', municipality: 'Kathmandu', district: 'Kathmandu', latitude: 27.6781, longitude: 85.3497 },
];

const GEO_CACHE_KEY = 'ezeyway_reverse_geo_cache_v1';
const CUSTOMER_LOCATION_KEY = 'ezeyway_customer_location_v1';
const inflightRequests = new Map<string, Promise<ResolvedAddress>>();
let lastNominatimCallMs = 0;

export interface SavedCustomerLocation {
  lat: number;
  lng: number;
  locality: string;
  district: string;
  accuracyMeters?: number;
  updatedAt?: string;
}

export function loadSavedCustomerLocation(): SavedCustomerLocation | null {
  try {
    const raw = localStorage.getItem(CUSTOMER_LOCATION_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw) as Partial<SavedCustomerLocation>;
    if (!isValidCoordinate(parsed.lat, parsed.lng)) return null;
    return {
      lat: parsed.lat!,
      lng: parsed.lng!,
      locality: typeof parsed.locality === 'string' && parsed.locality.trim() ? parsed.locality.trim() : '',
      district: typeof parsed.district === 'string' && parsed.district.trim() ? parsed.district.trim() : '',
      accuracyMeters: typeof parsed.accuracyMeters === 'number' ? parsed.accuracyMeters : undefined,
      updatedAt: typeof parsed.updatedAt === 'string' ? parsed.updatedAt : undefined,
    };
  } catch {
    return null;
  }
}

export function saveCustomerLocation(loc: SavedCustomerLocation): void {
  if (!isValidCoordinate(loc.lat, loc.lng)) return;
  try {
    localStorage.setItem(
      CUSTOMER_LOCATION_KEY,
      JSON.stringify({
        ...loc,
        updatedAt: new Date().toISOString(),
      }),
    );
  } catch {
    // Ignore storage quota errors
  }
}

export function formatGpsAccuracy(accuracyMeters: number): {
  label: string;
  isPrecise: boolean;
} {
  const rounded = Math.max(1, Math.round(accuracyMeters));
  const isPrecise = rounded <= 100;
  return {
    label: isPrecise ? `GPS locked (±${rounded} m)` : `Approximate location (±${rounded} m)`,
    isPrecise,
  };
}

export function formatCoordinates(lat?: number | null, lng?: number | null): string {
  if (lat == null || lng == null || Number.isNaN(lat) || Number.isNaN(lng)) {
    return 'No GPS pinned';
  }
  const latDir = lat >= 0 ? 'N' : 'S';
  const lngDir = lng >= 0 ? 'E' : 'W';
  return `${Math.abs(lat).toFixed(4)}° ${latDir}, ${Math.abs(lng).toFixed(4)}° ${lngDir}`;
}

export function isValidCoordinate(lat?: number | null, lng?: number | null): boolean {
  return (
    typeof lat === 'number' &&
    typeof lng === 'number' &&
    Number.isFinite(lat) &&
    Number.isFinite(lng) &&
    lat >= -90 &&
    lat <= 90 &&
    lng >= -180 &&
    lng <= 180
  );
}

export function haversineDistanceKm(lat1: number, lng1: number, lat2: number, lng2: number): number {
  const R = 6371;
  const dLat = ((lat2 - lat1) * Math.PI) / 180;
  const dLng = ((lng2 - lng1) * Math.PI) / 180;
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos((lat1 * Math.PI) / 180) * Math.cos((lat2 * Math.PI) / 180) * Math.sin(dLng / 2) ** 2;
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(Math.max(0, 1 - a)));
}

export function formatDistanceLabel(km: number): string {
  if (km < 1) {
    return `${Math.max(50, Math.round(km * 1000))} m`;
  }
  return `${km.toFixed(1)} km`;
}

function round4Key(lat: number, lng: number): string {
  return `${lat.toFixed(4)},${lng.toFixed(4)}`;
}

function readCache(): Record<string, ResolvedAddress> {
  try {
    const raw = localStorage.getItem(GEO_CACHE_KEY);
    return raw ? (JSON.parse(raw) as Record<string, ResolvedAddress>) : {};
  } catch {
    return {};
  }
}

function writeCache(key: string, value: ResolvedAddress): void {
  try {
    const current = readCache();
    const keys = Object.keys(current);
    if (keys.length > 80) {
      delete current[keys[0]];
    }
    current[key] = { ...value, source: 'cache' };
    localStorage.setItem(GEO_CACHE_KEY, JSON.stringify(current));
  } catch {
    // Ignore storage quota errors
  }
}

export function inferNearestNepalPreset(lat: number, lng: number): ResolvedAddress {
  let best = NEPAL_QUICK_PRESETS[0];
  let bestKm = Number.POSITIVE_INFINITY;
  for (const preset of NEPAL_QUICK_PRESETS) {
    const km = haversineDistanceKm(lat, lng, preset.latitude, preset.longitude);
    if (km < bestKm) {
      bestKm = km;
      best = preset;
    }
  }
  return {
    locality: best.locality,
    municipality: best.municipality,
    district: best.district,
    formattedAddress: `${best.locality}, ${best.district}`,
    latitude: lat,
    longitude: lng,
    source: 'fallback',
  };
}

function hasValidGoogleKey(): string | null {
  const key = import.meta.env.VITE_GOOGLE_MAPS_API_KEY?.trim() || '';
  if (!key || key.startsWith('YOUR_') || key.startsWith('MY_') || key.length < 16) {
    return null;
  }
  return key;
}

async function fetchGoogleReverseGeocode(lat: number, lng: number, apiKey: string): Promise<ResolvedAddress | null> {
  const controller = new AbortController();
  const timeoutId = window.setTimeout(() => controller.abort(), 5000);
  try {
    const url = `https://maps.googleapis.com/maps/api/geocode/json?latlng=${lat.toFixed(6)},${lng.toFixed(6)}&language=en&key=${encodeURIComponent(apiKey)}`;
    const res = await fetch(url, { signal: controller.signal });
    if (!res.ok) return null;
    const data = (await res.json()) as {
      status?: string;
      results?: Array<{
        formatted_address?: string;
        address_components?: Array<{ long_name: string; types: string[] }>;
      }>;
    };
    if (data.status !== 'OK' || !data.results?.length) return null;
    const top = data.results[0];
    const comps = top.address_components ?? [];
    const pick = (...types: string[]) =>
      comps.find((c) => types.some((t) => c.types.includes(t)))?.long_name;

    const fallback = inferNearestNepalPreset(lat, lng);
    const locality =
      pick('sublocality_level_2', 'sublocality_level_1', 'neighborhood', 'route') ??
      fallback.locality;
    const municipality = pick('locality') ?? fallback.municipality;
    const rawDistrict = pick('administrative_area_level_2', 'administrative_area_level_3');
    const district =
      rawDistrict && rawDistrict.toLowerCase() !== locality.toLowerCase()
        ? rawDistrict.replace(/\s+District$/i, '')
        : fallback.district;

    return {
      locality,
      municipality,
      district,
      formattedAddress: top.formatted_address || `${locality}, ${district}`,
      latitude: lat,
      longitude: lng,
      source: 'google',
    };
  } catch {
    return null;
  } finally {
    window.clearTimeout(timeoutId);
  }
}

async function fetchNominatimReverseGeocode(lat: number, lng: number): Promise<ResolvedAddress | null> {
  const elapsed = Date.now() - lastNominatimCallMs;
  if (elapsed < 1100) {
    await new Promise((r) => window.setTimeout(r, 1100 - elapsed));
  }
  lastNominatimCallMs = Date.now();

  const controller = new AbortController();
  const timeoutId = window.setTimeout(() => controller.abort(), 5000);
  try {
    const url = `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${lat.toFixed(6)}&lon=${lng.toFixed(6)}&accept-language=en&addressdetails=1`;
    const res = await fetch(url, {
      signal: controller.signal,
      headers: { Accept: 'application/json' },
    });
    if (!res.ok) return null;
    const data = (await res.json()) as {
      display_name?: string;
      address?: Record<string, string>;
    };
    const addr = data.address ?? {};
    const fallback = inferNearestNepalPreset(lat, lng);

    const locality =
      addr.neighbourhood ||
      addr.suburb ||
      addr.city_district ||
      addr.quarter ||
      addr.residential ||
      addr.village ||
      addr.town ||
      addr.city ||
      addr.hamlet ||
      addr.road ||
      fallback.locality;

    const municipality =
      addr.municipality ||
      addr.city ||
      addr.town ||
      addr.village ||
      fallback.municipality;

    const candidateDistrict = (
      addr.state_district ||
      addr.county ||
      addr.district ||
      ''
    ).replace(/\s+District$/i, '').trim();

    const district =
      candidateDistrict && candidateDistrict.toLowerCase() !== locality.toLowerCase()
        ? candidateDistrict
        : municipality || fallback.district;

    return {
      locality,
      municipality,
      district,
      formattedAddress: `${locality}, ${district}`,
      latitude: lat,
      longitude: lng,
      source: 'nominatim',
    };
  } catch {
    return null;
  } finally {
    window.clearTimeout(timeoutId);
  }
}

export async function reverseGeocode(lat: number, lng: number): Promise<ResolvedAddress> {
  if (!isValidCoordinate(lat, lng)) {
    return inferNearestNepalPreset(DEFAULT_KATHMANDU_COORDS.latitude, DEFAULT_KATHMANDU_COORDS.longitude);
  }

  const key = round4Key(lat, lng);
  const cached = readCache()[key];
  if (cached) {
    return { ...cached, latitude: lat, longitude: lng };
  }

  const existing = inflightRequests.get(key);
  if (existing) {
    return existing;
  }

  const promise = (async () => {
    const googleKey = hasValidGoogleKey();
    if (googleKey) {
      const fromGoogle = await fetchGoogleReverseGeocode(lat, lng, googleKey);
      if (fromGoogle) {
        writeCache(key, fromGoogle);
        return fromGoogle;
      }
    }

    const fromNominatim = await fetchNominatimReverseGeocode(lat, lng);
    if (fromNominatim) {
      writeCache(key, fromNominatim);
      return fromNominatim;
    }

    return inferNearestNepalPreset(lat, lng);
  })();

  inflightRequests.set(key, promise);
  try {
    return await promise;
  } finally {
    inflightRequests.delete(key);
  }
}

export interface NepalSearchResult {
  id: string;
  label: string;
  locality: string;
  district: string;
  municipality?: string;
  latitude: number;
  longitude: number;
  source: 'nominatim' | 'preset';
}

export async function searchNepalLocationsRemote(query: string): Promise<NepalSearchResult[]> {
  const clean = query.trim();
  const presetMatches: NepalSearchResult[] = searchNepalAreas(clean).map((p) => ({
    id: p.id,
    label: `${p.locality}, ${p.district}`,
    locality: p.locality,
    district: p.district,
    municipality: p.municipality,
    latitude: p.latitude,
    longitude: p.longitude,
    source: 'preset',
  }));

  if (clean.length < 2) {
    return presetMatches;
  }

  const elapsed = Date.now() - lastNominatimCallMs;
  if (elapsed < 1100) {
    await new Promise((r) => window.setTimeout(r, 1100 - elapsed));
  }
  lastNominatimCallMs = Date.now();

  const controller = new AbortController();
  const timeoutId = window.setTimeout(() => controller.abort(), 5000);
  try {
    const url = `https://nominatim.openstreetmap.org/search?format=jsonv2&q=${encodeURIComponent(clean)}&countrycodes=np&addressdetails=1&limit=6&accept-language=en`;
    const res = await fetch(url, {
      signal: controller.signal,
      headers: { Accept: 'application/json' },
    });
    if (!res.ok) return presetMatches;
    const rows = (await res.json()) as Array<{
      place_id: number;
      lat: string;
      lon: string;
      display_name?: string;
      address?: Record<string, string>;
    }>;
    const mapped: NepalSearchResult[] = [];
    for (const row of rows) {
      const lat = Number(row.lat);
      const lng = Number(row.lon);
      if (!isValidCoordinate(lat, lng)) continue;
      const addr = row.address ?? {};
      const locality =
        addr.neighbourhood ||
        addr.suburb ||
        addr.city_district ||
        addr.quarter ||
        addr.residential ||
        addr.village ||
        addr.town ||
        addr.city ||
        clean;
      const municipality = addr.municipality || addr.city || addr.town || addr.village;
      const rawDistrict = (addr.state_district || addr.county || addr.district || '')
        .replace(/\s+District$/i, '')
        .trim();
      const district =
        rawDistrict && rawDistrict.toLowerCase() !== locality.toLowerCase()
          ? rawDistrict
          : municipality || locality;
      mapped.push({
        id: `nom-${row.place_id}`,
        label: row.display_name || `${locality}, ${district}`,
        locality,
        district,
        municipality,
        latitude: lat,
        longitude: lng,
        source: 'nominatim',
      });
    }
    return mapped.length > 0 ? mapped : presetMatches;
  } catch {
    return presetMatches;
  } finally {
    window.clearTimeout(timeoutId);
  }
}

export function searchNepalAreas(query: string): NepalQuickPreset[] {
  const clean = query.trim().toLowerCase();
  if (!clean) return NEPAL_QUICK_PRESETS.slice(0, 6);
  return NEPAL_QUICK_PRESETS.filter(
    (p) =>
      p.locality.toLowerCase().includes(clean) ||
      p.municipality.toLowerCase().includes(clean) ||
      p.district.toLowerCase().includes(clean),
  );
}
