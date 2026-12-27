import type { FlashOffersApiResponse } from './FlashOffer';

export function getApiBaseUrl(): string {
  const configured = import.meta.env.VITE_API_BASE_URL?.trim();
  if (configured) {
    return configured.replace(/\/+$/, '');
  }
  return 'http://127.0.0.1:8000';
}

export async function fetchPublicFlashOffers(params: {
  lat?: number | null;
  lng?: number | null;
  radiusKm: number;
  signal?: AbortSignal;
}): Promise<FlashOffersApiResponse> {
  const baseUrl = getApiBaseUrl();
  const qs = new URLSearchParams();
  if (params.lat != null && params.lng != null) {
    qs.set('lat', params.lat.toFixed(6));
    qs.set('lng', params.lng.toFixed(6));
  }
  qs.set('radius_km', String(params.radiusKm));

  const url = `${baseUrl}/api/v1/offers/?${qs.toString()}`;
  const response = await fetch(url, {
    method: 'GET',
    headers: { Accept: 'application/json' },
    signal: params.signal,
  });

  if (!response.ok) {
    throw new Error(`Offers API responded with HTTP ${response.status}`);
  }

  const data = (await response.json()) as FlashOffersApiResponse;
  return {
    count: typeof data.count === 'number' ? data.count : data.results.length,
    radius_km: typeof data.radius_km === 'number' ? data.radius_km : params.radiusKm,
    results: Array.isArray(data.results) ? data.results : [],
  };
}
