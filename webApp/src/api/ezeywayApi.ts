export const EZEYWAY_API_BASE_URL = 'https://ezeyway.com/api/v1';

export const EZEYWAY_ENDPOINTS = {
  vendorLogin: `${EZEYWAY_API_BASE_URL}/auth/vendor/login/`,
  vendorRegister: `${EZEYWAY_API_BASE_URL}/auth/vendor/register/`,
  customerLogin: `${EZEYWAY_API_BASE_URL}/auth/customer/login/`,
  stores: `${EZEYWAY_API_BASE_URL}/stores/`,
  vendors: `${EZEYWAY_API_BASE_URL}/vendors/`,
  offers: `${EZEYWAY_API_BASE_URL}/offers/`,
  reels: `${EZEYWAY_API_BASE_URL}/reels/`,
  reverseGeo: `${EZEYWAY_API_BASE_URL}/geo/reverse/`,
  verifyQr: `${EZEYWAY_API_BASE_URL}/qr/verify/`,
} as const;

export interface VendorAuthSession {
  role: 'business';
  apiBaseUrl: string;
  endpoint: string;
}

export function buildVendorAuthSession(isSignUp: boolean): VendorAuthSession {
  return {
    role: 'business',
    apiBaseUrl: EZEYWAY_API_BASE_URL,
    endpoint: isSignUp ? EZEYWAY_ENDPOINTS.vendorRegister : EZEYWAY_ENDPOINTS.vendorLogin,
  };
}

export interface NepalPlace {
  wardArea: string;
  city: string;
  latitude: number;
  longitude: number;
}

export const NEPAL_PLACES: NepalPlace[] = [
  { wardArea: 'Thamel', city: 'Kathmandu', latitude: 27.7154, longitude: 85.3123 },
  { wardArea: 'New Baneshwor', city: 'Kathmandu', latitude: 27.6915, longitude: 85.3420 },
  { wardArea: 'Lokanthali', city: 'Bhaktapur', latitude: 27.6744, longitude: 85.3601 },
  { wardArea: 'Jhamsikhel', city: 'Lalitpur', latitude: 27.6789, longitude: 85.3095 },
  { wardArea: 'Patan Dhoka', city: 'Lalitpur', latitude: 27.6752, longitude: 85.3248 },
  { wardArea: 'Durbar Marg', city: 'Kathmandu', latitude: 27.7107, longitude: 85.3175 },
  { wardArea: 'Lazimpat', city: 'Kathmandu', latitude: 27.7218, longitude: 85.3202 },
  { wardArea: 'Pulchowk', city: 'Lalitpur', latitude: 27.6782, longitude: 85.3169 },
  { wardArea: 'Boudha', city: 'Kathmandu', latitude: 27.7215, longitude: 85.3620 },
];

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

export function buildOffersFeedUrl(
  lat: number,
  lng: number,
  radiusKm = 3.0,
  ordering: 'distance' | 'popularity' = 'distance',
): string {
  return `${EZEYWAY_ENDPOINTS.offers}?lat=${lat.toFixed(4)}&lng=${lng.toFixed(4)}&radius_km=${radiusKm}&ordering=${ordering}`;
}

export function buildReelsFeedUrl(
  lat: number,
  lng: number,
  radiusKm = 3.0,
  ordering: 'distance' | 'popularity' = 'distance',
): string {
  return `${EZEYWAY_ENDPOINTS.reels}?lat=${lat.toFixed(4)}&lng=${lng.toFixed(4)}&radius_km=${radiusKm}&ordering=${ordering}`;
}

export function buildVendorsFeedUrl(
  lat: number,
  lng: number,
  radiusKm = 3.0,
  ordering: 'distance' | 'popularity' = 'distance',
): string {
  return `${EZEYWAY_ENDPOINTS.vendors}?lat=${lat.toFixed(4)}&lng=${lng.toFixed(4)}&radius_km=${radiusKm}&ordering=${ordering}`;
}

export function buildReverseGeoUrl(lat: number, lng: number): string {
  return `${EZEYWAY_ENDPOINTS.reverseGeo}?lat=${lat.toFixed(4)}&lng=${lng.toFixed(4)}`;
}

export function inferLocalNepalArea(lat: number, lng: number): { wardArea: string; city: string } {
  let best = NEPAL_PLACES[0];
  let minKm = Number.POSITIVE_INFINITY;
  for (const place of NEPAL_PLACES) {
    const km = haversineDistanceKm(lat, lng, place.latitude, place.longitude);
    if (km < minKm) {
      minKm = km;
      best = place;
    }
  }
  return { wardArea: best.wardArea, city: best.city };
}

export async function reverseGeocodeCoordinates(
  lat: number,
  lng: number,
): Promise<{ wardArea: string; city: string; source: 'api' | 'local' }> {
  const local = inferLocalNepalArea(lat, lng);
  try {
    const controller = new AbortController();
    const timer = window.setTimeout(() => controller.abort(), 1600);
    const res = await fetch(buildReverseGeoUrl(lat, lng), { signal: controller.signal });
    window.clearTimeout(timer);
    if (res.ok) {
      const data = (await res.json()) as { ward_area?: string; city?: string };
      if (data.ward_area || data.city) {
        return {
          wardArea: data.ward_area || local.wardArea,
          city: data.city || local.city,
          source: 'api',
        };
      }
    }
  } catch {
    // Graceful local fallback when backend geo service is unreachable
  }
  return { ...local, source: 'local' };
}
