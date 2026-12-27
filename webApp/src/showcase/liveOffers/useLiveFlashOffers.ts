import { useEffect, useRef, useState } from 'react';
import type { FlashOffer } from './FlashOffer';
import { fetchPublicFlashOffers } from './offersApi';

export interface LiveOffersState {
  offers: FlashOffer[];
  loading: boolean;
  error: string | null;
  isLive: boolean;
}

export function useLiveFlashOffers(params: {
  lat: number | null;
  lng: number | null;
  radiusKm: number;
}): LiveOffersState {
  const [offers, setOffers] = useState<FlashOffer[]>([]);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [isLive, setIsLive] = useState<boolean>(false);
  const requestIdRef = useRef(0);

  useEffect(() => {
    const controller = new AbortController();
    const currentRequestId = ++requestIdRef.current;

    setLoading(true);
    setError(null);

    fetchPublicFlashOffers({
      lat: params.lat,
      lng: params.lng,
      radiusKm: params.radiusKm,
      signal: controller.signal,
    })
      .then((res) => {
        if (controller.signal.aborted || currentRequestId !== requestIdRef.current) return;
        setOffers(res.results);
        setIsLive(true);
        setLoading(false);
      })
      .catch((err: unknown) => {
        if (controller.signal.aborted || currentRequestId !== requestIdRef.current) return;
        const message =
          err instanceof Error ? err.message : 'Unable to reach EZEYWAY live offers API.';
        setError(message);
        setOffers([]);
        setIsLive(false);
        setLoading(false);
      });

    return () => {
      controller.abort();
    };
  }, [params.lat, params.lng, params.radiusKm]);

  return { offers, loading, error, isLive };
}
