import React, { useMemo, useRef, useState } from 'react';
import { MapPin, Navigation, LocateFixed, Sparkles, AlertCircle, Tag } from 'lucide-react';
import { RealStreetMap, type MapMarkerItem } from '../components/maps/RealStreetMap';
import {
  NEPAL_QUICK_PRESETS,
  formatCoordinates,
  formatGpsAccuracy,
  isValidCoordinate,
} from '../utils/geocoding';
import type { FlashOffer } from './liveOffers/FlashOffer';
import { useLiveFlashOffers } from './liveOffers/useLiveFlashOffers';

const RADIUS_OPTIONS_KM = [1, 3, 5] as const;

function formatNprPrice(price: string | number | null | undefined): string {
  if (price == null || price === '') return '';
  const num = Number(price);
  if (!Number.isFinite(num)) return `NPR ${price}`;
  return `NPR ${num.toFixed(2)}`;
}

function formatExpiryLabel(endsAt: string): string {
  const diffMs = new Date(endsAt).getTime() - Date.now();
  if (!Number.isFinite(diffMs) || diffMs <= 0) return 'Ending soon';
  const totalMinutes = Math.floor(diffMs / 60000);
  if (totalMinutes < 60) return `Ends in ${totalMinutes}m`;
  const hours = Math.floor(totalMinutes / 60);
  if (hours < 24) return `Ends in ${hours}h ${totalMinutes % 60}m`;
  const days = Math.floor(hours / 24);
  return `Ends in ${days}d`;
}

export function InteractiveGeoSimulator() {
  const [selectedPresetId, setSelectedPresetId] = useState(NEPAL_QUICK_PRESETS[1].id); // Thamel
  const [radiusKm, setRadiusKm] = useState<(typeof RADIUS_OPTIONS_KM)[number]>(5);
  const [selectedOfferId, setSelectedOfferId] = useState<string | null>(null);
  const [customCenter, setCustomCenter] = useState<{
    lat: number;
    lng: number;
    label: string;
    accuracyLabel: string;
  } | null>(null);
  const [gpsLoading, setGpsLoading] = useState(false);
  const [gpsError, setGpsError] = useState<string | null>(null);
  const cardRefs = useRef<Record<string, HTMLButtonElement | null>>({});

  const activePreset =
    NEPAL_QUICK_PRESETS.find((p) => p.id === selectedPresetId) ?? NEPAL_QUICK_PRESETS[0];

  const userCenter = customCenter
    ? { lat: customCenter.lat, lng: customCenter.lng }
    : { lat: activePreset.latitude, lng: activePreset.longitude };

  const activeAreaLabel = customCenter
    ? customCenter.label
    : `${activePreset.locality}, ${activePreset.district}`;

  const { offers, loading, error, isLive } = useLiveFlashOffers({
    lat: userCenter.lat,
    lng: userCenter.lng,
    radiusKm,
  });

  const markers: MapMarkerItem[] = useMemo(() => {
    const seen = new Set<string>();
    const list: MapMarkerItem[] = [];
    for (const offer of offers) {
      if (seen.has(offer.id)) continue;
      if (!isValidCoordinate(offer.latitude, offer.longitude)) continue;
      seen.add(offer.id);
      list.push({
        id: offer.id,
        lat: offer.latitude!,
        lng: offer.longitude!,
        title: `📍 ${offer.store_name}`,
        subtitle: `${offer.locality}${offer.district ? `, ${offer.district}` : ''}`,
        badgeLabel: offer.discount_label,
        distanceLabel: offer.distance_label,
        selected: selectedOfferId === offer.id,
      });
    }
    return list;
  }, [offers, selectedOfferId]);

  const distinctLiveStores = useMemo(
    () => new Set(offers.map((o) => o.store_id)).size,
    [offers],
  );

  const focusedOffer: FlashOffer | null =
    offers.find((o) => o.id === selectedOfferId) ?? null;

  const mapCenter =
    focusedOffer && isValidCoordinate(focusedOffer.latitude, focusedOffer.longitude)
      ? { lat: focusedOffer.latitude!, lng: focusedOffer.longitude! }
      : userCenter;

  const handleMarkerClick = (offerId: string) => {
    setSelectedOfferId(offerId);
    const el = cardRefs.current[offerId];
    if (el) {
      el.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
    }
  };

  const handleTryDeviceGps = () => {
    if (!navigator.geolocation) {
      setGpsError('Device geolocation is unavailable in this browser. Pick any Kathmandu Valley area chip above.');
      return;
    }
    setGpsLoading(true);
    setGpsError(null);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setGpsLoading(false);
        const acc = formatGpsAccuracy(pos.coords.accuracy);
        setCustomCenter({
          lat: pos.coords.latitude,
          lng: pos.coords.longitude,
          label: 'Your Browser GPS',
          accuracyLabel: acc.label,
        });
        setSelectedOfferId(null);
      },
      (err) => {
        setGpsLoading(false);
        if (err.code === err.PERMISSION_DENIED) {
          setGpsError('Location permission denied. Select a neighborhood chip above to discover live offers.');
        } else {
          setGpsError('Unable to lock device GPS right now. Select a neighborhood chip above instead.');
        }
      },
      { enableHighAccuracy: true, timeout: 10000 },
    );
  };

  return (
    <section id="discover" className="scroll-mt-20 py-16 md:py-24 px-4 sm:px-6 lg:px-8">
      <div className="max-w-7xl mx-auto">
        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4 mb-8">
          <div>
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#EFE9FE] dark:bg-[#2E2252] text-[#5B1EE6] dark:text-[#A78BFA] text-xs font-bold mb-3">
              <Sparkles className="w-3.5 h-3.5" />
              {isLive && !error ? 'Live Django API · Real Merchant Offers' : 'Nearby Flash Offer Discovery'}
            </span>
            <h2 className="font-['Outfit'] text-3xl md:text-4xl font-bold text-[#181326] dark:text-white tracking-tight">
              Hyperlocal Discovery Within 1 km, 3 km &amp; 5 km
            </h2>
            <p className="mt-2 text-[#6B667A] dark:text-[#A09CB5] max-w-2xl">
              Browse active flash offers fetched directly from EZEYWAY&apos;s Django REST API using real
              Haversine distance filtering on interactive Kathmandu Valley street maps.
            </p>
          </div>

          <button
            type="button"
            onClick={handleTryDeviceGps}
            disabled={gpsLoading}
            className="inline-flex items-center justify-center gap-2 px-4 py-2.5 rounded-full bg-[#5B1EE6] hover:bg-[#7C3AED] text-white text-sm font-bold shadow-sm transition-colors disabled:opacity-70 shrink-0"
          >
            <LocateFixed className="w-4 h-4" />
            <span>{gpsLoading ? 'Locating...' : 'Try My Location'}</span>
          </button>
        </div>

        {/* Controls Card */}
        <div className="rounded-2xl bg-white dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] p-4 sm:p-5 shadow-xs mb-6 flex flex-col gap-4">
          <div className="flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-2">
              <span className="text-xs font-bold uppercase tracking-wider text-[#6B667A] dark:text-[#A09CB5] mr-1">
                Area:
              </span>
              {NEPAL_QUICK_PRESETS.slice(0, 6).map((preset) => {
                const active = !customCenter && selectedPresetId === preset.id;
                return (
                  <button
                    key={preset.id}
                    type="button"
                    onClick={() => {
                      setCustomCenter(null);
                      setSelectedPresetId(preset.id);
                      setSelectedOfferId(null);
                      setGpsError(null);
                    }}
                    className={`px-3.5 py-1.5 rounded-full text-xs font-bold border transition-all ${
                      active
                        ? 'bg-[#5B1EE6] text-white border-[#5B1EE6]'
                        : 'bg-[#F7F6FA] dark:bg-[#0F101C] text-[#181326] dark:text-white border-[#E5E1EE] dark:border-[#2F2D45] hover:border-[#5B1EE6]'
                    }`}
                  >
                    {preset.locality}
                  </button>
                );
              })}
            </div>

            <div className="flex items-center gap-2">
              <span className="text-xs font-bold uppercase tracking-wider text-[#6B667A] dark:text-[#A09CB5]">
                Radius:
              </span>
              <div className="inline-flex rounded-full bg-[#F7F6FA] dark:bg-[#0F101C] p-1 border border-[#E5E1EE] dark:border-[#2F2D45]">
                {RADIUS_OPTIONS_KM.map((km) => {
                  const active = radiusKm === km;
                  return (
                    <button
                      key={km}
                      type="button"
                      onClick={() => {
                        setRadiusKm(km);
                        setSelectedOfferId(null);
                      }}
                      className={`px-3.5 py-1 rounded-full text-xs font-bold transition-colors ${
                        active
                          ? 'bg-[#5B1EE6] text-white shadow-xs'
                          : 'text-[#6B667A] dark:text-[#A09CB5] hover:text-[#181326] dark:hover:text-white'
                      }`}
                    >
                      {km} km
                    </button>
                  );
                })}
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2 text-xs text-[#6B667A] dark:text-[#A09CB5] pt-2 border-t border-[#E5E1EE] dark:border-[#2F2D45]">
            <span className="inline-flex items-center gap-1.5 font-semibold text-[#181326] dark:text-white">
              <MapPin className="w-3.5 h-3.5 text-[#5B1EE6]" />
              {activeAreaLabel} ·{' '}
              <span className="font-mono font-normal text-[#6B667A] dark:text-[#A09CB5]">
                {formatCoordinates(userCenter.lat, userCenter.lng)}
              </span>
            </span>

            {error ? (
              <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-red-600 text-white font-semibold">
                <AlertCircle className="w-3.5 h-3.5" />
                Live API unavailable
              </span>
            ) : loading ? (
              <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-[#EFE9FE] dark:bg-[#2E2252] text-[#5B1EE6] dark:text-[#A78BFA] font-semibold">
                Loading live offers...
              </span>
            ) : (
              <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-[#143D30] text-white font-semibold">
                <span className="w-2 h-2 rounded-full bg-[#22C55E] animate-pulse" />
                {distinctLiveStores} live {distinctLiveStores === 1 ? 'store' : 'stores'} within {radiusKm} km
              </span>
            )}
          </div>

          {!error && isLive && (
            <p className="text-xs font-medium text-[#15803D] dark:text-emerald-300 bg-emerald-50 dark:bg-emerald-950/30 border border-emerald-200 dark:border-emerald-900 rounded-xl px-3 py-2">
              Live GPS ({formatCoordinates(userCenter.lat, userCenter.lng)}) — showing real active flash deals from EZEYWAY stores
              {customCenter ? ` (${customCenter.accuracyLabel})` : ''}.
            </p>
          )}

          {gpsError && (
            <p className="text-xs font-medium text-[#5B1EE6] dark:text-[#A78BFA] bg-[#F5F2FF] dark:bg-[#2E2252]/60 border border-[#E5E1EE] dark:border-[#2F2D45] rounded-xl px-3 py-2">
              {gpsError}
            </p>
          )}
        </div>

        {/* Map + Results Grid */}
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">
          <div className="lg:col-span-7 flex flex-col gap-3">
            <RealStreetMap
              center={mapCenter}
              zoom={radiusKm === 1 ? 15 : radiusKm === 3 ? 13 : 12}
              heightClassName="h-[380px] sm:h-[430px]"
              userLocation={{ lat: userCenter.lat, lng: userCenter.lng, label: 'You' }}
              markers={markers}
              radiusMeters={radiusKm * 1000}
              circleCenter={userCenter}
              onMarkerClick={handleMarkerClick}
            />
          </div>

          <div className="lg:col-span-5 flex flex-col gap-3 max-h-[455px] overflow-y-auto pr-1">
            {loading ? (
              Array.from({ length: 3 }).map((_, idx) => (
                <div
                  key={idx}
                  className="rounded-2xl bg-white dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] p-3.5 flex gap-3 animate-pulse"
                >
                  <div className="w-20 h-20 rounded-xl bg-[#E5E1EE] dark:bg-[#2F2D45] shrink-0" />
                  <div className="flex-1 flex flex-col justify-between py-1">
                    <div className="h-3 w-28 rounded bg-[#E5E1EE] dark:bg-[#2F2D45]" />
                    <div className="h-4 w-44 rounded bg-[#E5E1EE] dark:bg-[#2F2D45]" />
                    <div className="h-3 w-32 rounded bg-[#E5E1EE] dark:bg-[#2F2D45]" />
                  </div>
                </div>
              ))
            ) : error ? (
              <div className="h-full min-h-[260px] rounded-2xl bg-white dark:bg-[#191A2B] border border-red-200 dark:border-red-900 p-6 flex flex-col items-center justify-center text-center gap-2">
                <AlertCircle className="w-8 h-8 text-red-600" />
                <h3 className="font-bold text-[#181326] dark:text-white">
                  Unable to load live offers
                </h3>
                <p className="text-xs text-[#6B667A] dark:text-[#A09CB5] max-w-xs">{error}</p>
                <p className="text-[11px] font-semibold text-red-600 dark:text-red-400">
                  Make sure the Django API server is running and CORS allows this origin.
                </p>
              </div>
            ) : offers.length === 0 ? (
              <div className="h-full min-h-[260px] rounded-2xl bg-white dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] p-6 flex flex-col items-center justify-center text-center">
                <MapPin className="w-8 h-8 text-[#5B1EE6] mb-3" />
                <h3 className="font-bold text-[#181326] dark:text-white">
                  No active flash offers nearby
                </h3>
                <p className="text-sm text-[#6B667A] dark:text-[#A09CB5] mt-1 mb-4">
                  Try expanding the radius to 5 km or selecting another neighborhood above.
                </p>
                {radiusKm < 5 && (
                  <button
                    type="button"
                    onClick={() => setRadiusKm(5)}
                    className="px-4 py-2 rounded-full bg-[#5B1EE6] text-white text-xs font-bold hover:bg-[#7C3AED]"
                  >
                    Expand to 5 km
                  </button>
                )}
              </div>
            ) : (
              offers.map((offer) => {
                const selected = selectedOfferId === offer.id;
                const locationText = [offer.locality, offer.district].filter(Boolean).join(', ');
                return (
                  <button
                    key={offer.id}
                    ref={(el) => {
                      cardRefs.current[offer.id] = el;
                    }}
                    type="button"
                    onClick={() => setSelectedOfferId(offer.id)}
                    className={`w-full text-left rounded-2xl bg-white dark:bg-[#191A2B] border p-3.5 flex gap-3 transition-all ${
                      selected
                        ? 'border-[#5B1EE6] ring-2 ring-[#EFE9FE] dark:ring-[#5B1EE6]/30 shadow-md'
                        : 'border-[#E5E1EE] dark:border-[#2F2D45] hover:border-[#5B1EE6]/60'
                    }`}
                  >
                    {offer.image_url ? (
                      <img
                        src={offer.image_url}
                        alt={offer.title}
                        className="w-20 h-20 rounded-xl object-cover shrink-0 border border-[#E5E1EE] dark:border-[#2F2D45]"
                        loading="lazy"
                        onError={(e) => {
                          e.currentTarget.style.display = 'none';
                        }}
                      />
                    ) : (
                      <div className="w-20 h-20 rounded-xl shrink-0 bg-gradient-to-br from-[#5B1EE6] to-[#7C3AED] text-white flex items-center justify-center">
                        <Tag className="w-7 h-7 opacity-90" />
                      </div>
                    )}

                    <div className="min-w-0 flex-1 flex flex-col justify-between">
                      <div>
                        <div className="flex items-center justify-between gap-2">
                          <span className="text-xs font-bold text-[#5B1EE6] dark:text-[#A78BFA] truncate">
                            {offer.store_name}
                          </span>
                          <span className="px-2 py-0.5 rounded-full bg-[#E11D48] text-white text-[10px] font-extrabold shrink-0">
                            {offer.discount_label}
                          </span>
                        </div>
                        <p className="font-bold text-sm text-[#181326] dark:text-white truncate mt-0.5">
                          {offer.title}
                        </p>
                        <p className="text-[11px] text-[#6B667A] dark:text-[#A09CB5] mt-0.5">
                          {formatExpiryLabel(offer.ends_at)} · {offer.remaining_slots} left
                        </p>
                      </div>
                      <div className="flex items-center justify-between gap-2 mt-2 text-xs">
                        <span className="inline-flex items-center gap-1 text-[#6B667A] dark:text-[#A09CB5] truncate">
                          <Navigation className="w-3 h-3 text-[#5B1EE6] shrink-0" />
                          <span className="truncate">
                            {offer.distance_label ? `${offer.distance_label} · ` : ''}
                            {locationText}
                          </span>
                        </span>
                        <span className="font-extrabold text-[#181326] dark:text-white tabular-nums shrink-0">
                          {formatNprPrice(offer.deal_price)}
                        </span>
                      </div>
                    </div>
                  </button>
                );
              })
            )}
          </div>
        </div>
      </div>
    </section>
  );
}
