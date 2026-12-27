import React, { useRef, useState } from 'react';
import { Icon } from './Icon';
import { NEPAL_PLACES, reverseGeocodeCoordinates } from '../api/ezeywayApi';

interface StoreGpsMapPickerProps {
  latitude: number;
  longitude: number;
  wardArea: string;
  city: string;
  onChange: (next: {
    latitude: number;
    longitude: number;
    wardArea: string;
    city: string;
  }) => void;
}

export function StoreGpsMapPicker({
  latitude,
  longitude,
  wardArea,
  city,
  onChange,
}: StoreGpsMapPickerProps) {
  const mapRef = useRef<HTMLDivElement | null>(null);
  const [dragging, setDragging] = useState(false);
  const [detecting, setDetecting] = useState(false);
  const [gpsStatus, setGpsStatus] = useState<string | null>(null);

  const applyCoordinates = async (nextLat: number, nextLng: number) => {
    const clampedLat = Math.max(27.60, Math.min(27.80, Number(nextLat.toFixed(5))));
    const clampedLng = Math.max(85.20, Math.min(85.46, Number(nextLng.toFixed(5))));
    const resolved = await reverseGeocodeCoordinates(clampedLat, clampedLng);
    onChange({
      latitude: clampedLat,
      longitude: clampedLng,
      wardArea: resolved.wardArea,
      city: resolved.city,
    });
  };

  const updateFromPointer = (clientX: number, clientY: number) => {
    const el = mapRef.current;
    if (!el) return;
    const rect = el.getBoundingClientRect();
    const relX = Math.max(0.08, Math.min(0.92, (clientX - rect.left) / rect.width));
    const relY = Math.max(0.10, Math.min(0.90, (clientY - rect.top) / rect.height));
    // Map bounding box centered over Kathmandu Valley
    const nextLat = 27.745 - relY * 0.095;
    const nextLng = 85.275 + relX * 0.145;
    void applyCoordinates(nextLat, nextLng);
  };

  const handleDetectGps = () => {
    if (!navigator.geolocation) {
      setGpsStatus('Browser geolocation unavailable — drag the map pin manually.');
      return;
    }
    setDetecting(true);
    setGpsStatus(null);
    navigator.geolocation.getCurrentPosition(
      async (pos) => {
        setDetecting(false);
        await applyCoordinates(pos.coords.latitude, pos.coords.longitude);
        setGpsStatus(`Locked GPS (±${Math.round(pos.coords.accuracy)} m)`);
      },
      () => {
        setDetecting(false);
        setGpsStatus('Location permission denied — using Kathmandu pin. Drag to adjust.');
      },
      { enableHighAccuracy: true, timeout: 6000 },
    );
  };

  const pinLeftPct = Math.max(8, Math.min(92, ((longitude - 85.275) / 0.145) * 100));
  const pinTopPct = Math.max(10, Math.min(90, ((27.745 - latitude) / 0.095) * 100));

  return (
    <div className="rounded-2xl border border-[#E5E1EE] dark:border-[#2F2D45] bg-[#F7F6FA] dark:bg-[#0F101C] p-4 flex flex-col gap-3">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <h3 className="text-sm font-bold text-[#181326] dark:text-white">
            Store GPS Pin &amp; 3 km Reach
          </h3>
          <p className="text-xs text-[#6B667A] dark:text-[#A09CB5]">
            Drag the marker onto your shop entrance so nearby customers find your offers.
          </p>
        </div>
        <button
          type="button"
          onClick={handleDetectGps}
          disabled={detecting}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-full bg-[#5B1EE6] hover:bg-[#6D28D9] text-white text-xs font-bold shadow-xs disabled:opacity-70 transition-colors"
        >
          <Icon name="my_location" className="text-[15px]" />
          <span>{detecting ? 'Detecting GPS...' : 'Detect Store GPS Location'}</span>
        </button>
      </div>

      {/* Interactive Rooftop Pin-Dropper with 3 km Reach Circle */}
      <div
        ref={mapRef}
        role="application"
        aria-label="Interactive store GPS map picker"
        onPointerDown={(e) => {
          setDragging(true);
          e.currentTarget.setPointerCapture(e.pointerId);
          updateFromPointer(e.clientX, e.clientY);
        }}
        onPointerMove={(e) => {
          if (dragging) updateFromPointer(e.clientX, e.clientY);
        }}
        onPointerUp={() => setDragging(false)}
        className="relative w-full h-56 rounded-[14px] overflow-hidden bg-[#161426] border border-[#2F2D45] cursor-crosshair select-none touch-none"
      >
        {/* Kathmandu Valley grid & roads */}
        <svg className="absolute inset-0 w-full h-full opacity-25" aria-hidden="true">
          {[18, 36, 54, 72, 88].map((y) => (
            <line key={`h-${y}`} x1="0%" y1={`${y}%`} x2="100%" y2={`${y}%`} stroke="#A78BFA" strokeWidth="1" />
          ))}
          {[16, 34, 52, 70, 86].map((x) => (
            <line key={`v-${x}`} x1={`${x}%`} y1="0%" x2={`${x}%`} y2="100%" stroke="#A78BFA" strokeWidth="1" />
          ))}
          <path d="M 0 65 Q 160 110 420 75 T 820 120" fill="none" stroke="#8B5CF6" strokeWidth="2.5" />
          <path d="M 140 0 Q 210 110 190 240" fill="none" stroke="#8B5CF6" strokeWidth="2" />
        </svg>

        {/* Reference Nepal neighborhood markers */}
        {NEPAL_PLACES.slice(0, 6).map((place) => {
          const lx = Math.max(8, Math.min(90, ((place.longitude - 85.275) / 0.145) * 100));
          const ly = Math.max(10, Math.min(88, ((27.745 - place.latitude) / 0.095) * 100));
          return (
            <span
              key={place.wardArea}
              style={{ left: `${lx}%`, top: `${ly}%` }}
              className="absolute -translate-x-1/2 -translate-y-1/2 text-[10px] font-medium text-slate-400/75 pointer-events-none"
            >
              {place.wardArea}
            </span>
          );
        })}

        {/* 3 km Local Reach Coverage Circle */}
        <div
          style={{ left: `${pinLeftPct}%`, top: `${pinTopPct}%` }}
          className="absolute -translate-x-1/2 -translate-y-1/2 w-36 h-36 rounded-full bg-[#5B1EE6]/20 border-2 border-dashed border-[#A78BFA]/80 pointer-events-none flex items-end justify-center pb-2"
        >
          <span className="px-2 py-0.5 rounded-full bg-[#161426]/85 text-[10px] font-semibold text-[#E9D5FF]">
            3 km local reach
          </span>
        </div>

        {/* Draggable Storefront Pin Marker */}
        <div
          style={{ left: `${pinLeftPct}%`, top: `${pinTopPct}%` }}
          className="absolute -translate-x-1/2 -translate-y-full pointer-events-none flex flex-col items-center"
        >
          <div className="px-2.5 py-1 rounded-full bg-[#5B1EE6] text-white text-[11px] font-bold shadow-lg flex items-center gap-1 whitespace-nowrap border border-white/30">
            <Icon name="storefront" className="text-[13px]" />
            <span>{wardArea || 'Shop Pin'}</span>
          </div>
          <div className="w-3 h-3 rounded-full bg-[#22C55E] border-2 border-white shadow mt-0.5" />
        </div>

        {/* Coordinate Badge */}
        <div className="absolute bottom-2.5 left-2.5 px-2.5 py-1 rounded-full bg-black/65 text-[11px] font-mono text-white pointer-events-none">
          {latitude.toFixed(4)}° N, {longitude.toFixed(4)}° E
        </div>
      </div>

      {gpsStatus && (
        <p className="text-xs font-medium text-[#5B1EE6] dark:text-[#A78BFA]">{gpsStatus}</p>
      )}

      {/* Auto-filled Ward/Area & City fields */}
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <label className="flex flex-col gap-1">
          <span className="text-xs font-semibold text-[#181326] dark:text-white">
            Ward / Street Area
          </span>
          <input
            type="text"
            value={wardArea}
            onChange={(e) =>
              onChange({ latitude, longitude, wardArea: e.target.value, city })
            }
            placeholder="e.g. Thamel, Ward 26"
            className="rounded-xl bg-white dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] px-3 py-2 text-sm"
          />
        </label>
        <label className="flex flex-col gap-1">
          <span className="text-xs font-semibold text-[#181326] dark:text-white">City</span>
          <input
            type="text"
            value={city}
            onChange={(e) =>
              onChange({ latitude, longitude, wardArea, city: e.target.value })
            }
            placeholder="e.g. Kathmandu"
            className="rounded-xl bg-white dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] px-3 py-2 text-sm"
          />
        </label>
      </div>
    </div>
  );
}
