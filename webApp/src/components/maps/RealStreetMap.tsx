import React, { useEffect, useMemo, useRef, useState } from 'react';
import { GoogleMap, MarkerF, CircleF, useJsApiLoader } from '@react-google-maps/api';
import { MapContainer, TileLayer, Marker, Circle, Popup, useMap, useMapEvents } from 'react-leaflet';
import L from 'leaflet';

export interface MapMarkerItem {
  id: string;
  lat: number;
  lng: number;
  title: string;
  subtitle?: string;
  badgeLabel?: string;
  distanceLabel?: string;
  selected?: boolean;
}

export interface RealStreetMapProps {
  center: { lat: number; lng: number };
  zoom?: number;
  markers?: MapMarkerItem[];
  userLocation?: { lat: number; lng: number; label?: string } | null;
  draggablePin?: { lat: number; lng: number; label?: string } | null;
  radiusMeters?: number | null;
  circleCenter?: { lat: number; lng: number } | null;
  onPinChange?: (lat: number, lng: number) => void;
  onMarkerClick?: (markerId: string) => void;
  onMapCenterChange?: (lat: number, lng: number) => void;
  className?: string;
  heightClassName?: string;
}

const GOOGLE_CLEAN_STYLES = [
  { featureType: 'poi.business', stylers: [{ visibility: 'off' }] },
  { featureType: 'poi.attraction', stylers: [{ visibility: 'off' }] },
  { featureType: 'transit.station', stylers: [{ visibility: 'simplified' }] },
];

const OSM_FALLBACK_URL = 'https://tile.openstreetmap.org/{z}/{x}/{y}.png';
const OSM_ATTRIBUTION = '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors';
const CARTO_ATTRIBUTION = '&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> &copy; CARTO';

function getValidCartoApiKey(): string {
  const key = import.meta.env.VITE_CARTO_API_KEY?.trim() || '';
  if (!key || key.startsWith('YOUR_') || key.startsWith('MY_') || key.length < 8) {
    return '';
  }
  return key;
}

function getCartoVoyagerUrl(apiKey: string): string {
  return `https://basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}.png?key=${encodeURIComponent(apiKey)}`;
}

function getValidGoogleMapsKey(): string {
  const key = import.meta.env.VITE_GOOGLE_MAPS_API_KEY?.trim() || '';
  if (!key || key.startsWith('YOUR_') || key.startsWith('MY_') || key.length < 16) {
    return '';
  }
  return key;
}

function escapeHtml(text: string): string {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function createYouIcon(label = 'You'): L.DivIcon {
  return L.divIcon({
    className: 'ez-you-marker',
    html: `<div style="display:flex;align-items:center;gap:4px;transform:translate(-50%,-50%);background:#143D30;color:#fff;padding:3px 8px 3px 5px;border-radius:9999px;border:2px solid #fff;box-shadow:0 4px 12px rgba(0,0,0,0.28);font-size:11px;font-weight:700;white-space:nowrap;">
      <span style="width:8px;height:8px;border-radius:9999px;background:#22C55E;display:inline-block;"></span>
      <span>${escapeHtml(label)}</span>
    </div>`,
    iconSize: [0, 0],
    iconAnchor: [0, 0],
  });
}

function createStorePinIcon(marker: MapMarkerItem): L.DivIcon {
  const bg = marker.selected ? '#5B1EE6' : '#FFFFFF';
  const fg = marker.selected ? '#FFFFFF' : '#181326';
  const border = marker.selected ? '#FFFFFF' : '#5B1EE6';
  const badge = marker.badgeLabel
    ? `<span style="background:${marker.selected ? 'rgba(255,255,255,0.2)' : '#EFE9FE'};color:${marker.selected ? '#FFFFFF' : '#5B1EE6'};padding:1px 6px;border-radius:9999px;font-size:10px;font-weight:800;">${escapeHtml(marker.badgeLabel)}</span>`
    : '';
  return L.divIcon({
    className: 'ez-store-marker',
    html: `<div style="transform:translate(-50%,-100%);display:flex;flex-direction:column;align-items:center;cursor:pointer;">
      <div style="display:flex;align-items:center;gap:5px;background:${bg};color:${fg};border:2px solid ${border};border-radius:9999px;padding:4px 9px;box-shadow:0 6px 16px rgba(91,30,230,0.24);font-size:11px;font-weight:700;white-space:nowrap;">
        <span>${escapeHtml(marker.title)}</span>
        ${badge}
      </div>
      <div style="width:8px;height:8px;border-radius:9999px;background:#5B1EE6;border:2px solid #fff;margin-top:2px;"></div>
    </div>`,
    iconSize: [0, 0],
    iconAnchor: [0, 0],
  });
}

function createDraggableVendorIcon(label = 'Store Pin'): L.DivIcon {
  return L.divIcon({
    className: 'ez-vendor-draggable-pin',
    html: `<div style="transform:translate(-50%,-100%);display:flex;flex-direction:column;align-items:center;cursor:grab;">
      <div style="background:#5B1EE6;color:#FFFFFF;border:2px solid #FFFFFF;border-radius:9999px;padding:5px 11px;box-shadow:0 8px 20px rgba(91,30,230,0.40);font-size:11px;font-weight:800;white-space:nowrap;">
        ${escapeHtml(label)}
      </div>
      <div style="width:12px;height:12px;border-radius:9999px;background:#22C55E;border:2.5px solid #FFFFFF;box-shadow:0 2px 6px rgba(0,0,0,0.35);margin-top:2px;"></div>
    </div>`,
    iconSize: [0, 0],
    iconAnchor: [0, 0],
  });
}

function LeafletLifecycleHelper({
  center,
  zoom,
  onPinChange,
  onMapCenterChange,
}: {
  center: { lat: number; lng: number };
  zoom: number;
  onPinChange?: (lat: number, lng: number) => void;
  onMapCenterChange?: (lat: number, lng: number) => void;
}) {
  const map = useMap();
  const prevCenterRef = useRef<{ lat: number; lng: number; zoom: number } | null>(null);

  // Recalculate size whenever container transitions inside drawers, tabs, or modals
  useEffect(() => {
    const t1 = window.setTimeout(() => map.invalidateSize(), 60);
    const t2 = window.setTimeout(() => map.invalidateSize(), 280);
    const container = map.getContainer();
    let observer: ResizeObserver | null = null;
    if (typeof ResizeObserver !== 'undefined' && container) {
      observer = new ResizeObserver(() => map.invalidateSize());
      observer.observe(container);
    }
    return () => {
      window.clearTimeout(t1);
      window.clearTimeout(t2);
      observer?.disconnect();
    };
  }, [map]);

  useEffect(() => {
    const prev = prevCenterRef.current;
    if (
      !prev ||
      Math.abs(prev.lat - center.lat) > 0.00005 ||
      Math.abs(prev.lng - center.lng) > 0.00005 ||
      prev.zoom !== zoom
    ) {
      map.setView([center.lat, center.lng], zoom, { animate: Boolean(prev) });
      prevCenterRef.current = { lat: center.lat, lng: center.lng, zoom };
    }
  }, [center.lat, center.lng, zoom, map]);

  useMapEvents({
    click(e) {
      onPinChange?.(e.latlng.lat, e.latlng.lng);
    },
    moveend() {
      const c = map.getCenter();
      onMapCenterChange?.(c.lat, c.lng);
    },
  });

  return null;
}

function LeafletStreetMapView({
  center,
  zoom = 15,
  markers = [],
  userLocation,
  draggablePin,
  radiusMeters,
  circleCenter,
  onPinChange,
  onMarkerClick,
  onMapCenterChange,
  heightClassName = 'h-[260px]',
  className = '',
}: RealStreetMapProps) {
  const cartoApiKey = getValidCartoApiKey();
  const cartoVoyagerUrl = cartoApiKey ? getCartoVoyagerUrl(cartoApiKey) : '';
  const [useOsmFallback, setUseOsmFallback] = useState(!cartoVoyagerUrl);
  const tileErrorsRef = useRef(0);

  // Detect CARTO HTTP 200 "API KEY REQUIRED" placeholder tiles (~2049 bytes) on Kathmandu center
  useEffect(() => {
    if (!cartoApiKey) {
      setUseOsmFallback(true);
      return;
    }
    let cancelled = false;
    const probeUrl = `https://basemaps.cartocdn.com/rastertiles/voyager/15/24149/13870.png?key=${encodeURIComponent(cartoApiKey)}`;
    fetch(probeUrl, { method: 'GET' })
      .then(async (res) => {
        if (cancelled) return;
        if (!res.ok) {
          setUseOsmFallback(true);
          return;
        }
        const blob = await res.blob();
        if (!cancelled && blob.size <= 2500) {
          setUseOsmFallback(true);
        }
      })
      .catch(() => {
        if (!cancelled) setUseOsmFallback(true);
      });
    return () => {
      cancelled = true;
    };
  }, [cartoApiKey]);

  const activeTileUrl = useOsmFallback || !cartoVoyagerUrl ? OSM_FALLBACK_URL : cartoVoyagerUrl;
  const activeAttribution = useOsmFallback || !cartoVoyagerUrl ? OSM_ATTRIBUTION : CARTO_ATTRIBUTION;

  const effectiveCircleCenter = circleCenter ?? (draggablePin ? { lat: draggablePin.lat, lng: draggablePin.lng } : center);

  const youIcon = useMemo(() => createYouIcon(userLocation?.label || 'You'), [userLocation?.label]);
  const vendorIcon = useMemo(() => createDraggableVendorIcon(draggablePin?.label || 'Store Pin'), [draggablePin?.label]);

  return (
    <div className={`relative w-full ${heightClassName} rounded-[14px] overflow-hidden border border-[#E5E1EE] dark:border-[#2F2D45] bg-[#EDEAE2] ${className}`}>
      <MapContainer
        center={[center.lat, center.lng]}
        zoom={zoom}
        scrollWheelZoom
        dragging
        touchZoom
        className="w-full h-full z-0"
      >
        <TileLayer
          key={useOsmFallback || !cartoVoyagerUrl ? 'osm-fallback' : 'carto-voyager'}
          url={activeTileUrl}
          attribution={activeAttribution}
          maxZoom={19}
          eventHandlers={{
            tileerror: () => {
              tileErrorsRef.current += 1;
              if (!useOsmFallback && tileErrorsRef.current >= 2) {
                setUseOsmFallback(true);
              }
            },
          }}
        />

        <LeafletLifecycleHelper
          center={center}
          zoom={zoom}
          onPinChange={onPinChange}
          onMapCenterChange={onMapCenterChange}
        />

        {radiusMeters && radiusMeters > 0 && (
          <Circle
            center={[effectiveCircleCenter.lat, effectiveCircleCenter.lng]}
            radius={radiusMeters}
            pathOptions={{
              color: '#5B1EE6',
              weight: 1.5,
              dashArray: '6 5',
              fillColor: '#5B1EE6',
              fillOpacity: 0.11,
            }}
          />
        )}

        {userLocation && (
          <Marker position={[userLocation.lat, userLocation.lng]} icon={youIcon} interactive={false} />
        )}

        {markers.map((m) => (
          <Marker
            key={m.id}
            position={[m.lat, m.lng]}
            icon={createStorePinIcon(m)}
            zIndexOffset={m.selected ? 1000 : 0}
            eventHandlers={{
              click: () => onMarkerClick?.(m.id),
            }}
          >
            <Popup>
              <div className="text-xs">
                <p className="font-bold text-[#181326]">{m.title}</p>
                {m.subtitle && <p className="text-[#6B667A]">{m.subtitle}</p>}
                {m.distanceLabel && <p className="font-semibold text-[#5B1EE6] mt-0.5">{m.distanceLabel}</p>}
              </div>
            </Popup>
          </Marker>
        ))}

        {draggablePin && (
          <Marker
            position={[draggablePin.lat, draggablePin.lng]}
            icon={vendorIcon}
            draggable={Boolean(onPinChange)}
            eventHandlers={{
              dragend: (e) => {
                const pos = e.target.getLatLng();
                onPinChange?.(pos.lat, pos.lng);
              },
            }}
          />
        )}
      </MapContainer>
    </div>
  );
}

function GoogleStreetMapView({
  apiKey,
  onFallbackToLeaflet,
  center,
  zoom = 15,
  markers = [],
  userLocation,
  draggablePin,
  radiusMeters,
  circleCenter,
  onPinChange,
  onMarkerClick,
  heightClassName = 'h-[260px]',
  className = '',
}: RealStreetMapProps & { apiKey: string; onFallbackToLeaflet: () => void }) {
  const { isLoaded, loadError } = useJsApiLoader({
    id: 'ezeyway-google-maps-script',
    googleMapsApiKey: apiKey,
  });
  const mapRef = useRef<google.maps.Map | null>(null);

  useEffect(() => {
    const win = window as Window & { gm_authFailure?: () => void };
    const previous = win.gm_authFailure;
    win.gm_authFailure = () => {
      onFallbackToLeaflet();
    };
    return () => {
      win.gm_authFailure = previous;
    };
  }, [onFallbackToLeaflet]);

  useEffect(() => {
    if (loadError) {
      onFallbackToLeaflet();
    }
  }, [loadError, onFallbackToLeaflet]);

  useEffect(() => {
    if (isLoaded) return;
    const timer = window.setTimeout(() => {
      if (!isLoaded) {
        onFallbackToLeaflet();
      }
    }, 6000);
    return () => window.clearTimeout(timer);
  }, [isLoaded, onFallbackToLeaflet]);

  useEffect(() => {
    mapRef.current?.panTo(center);
  }, [center]);

  if (!isLoaded) {
    return (
      <div className={`w-full ${heightClassName} rounded-[14px] border border-[#E5E1EE] bg-[#F7F6FA] flex items-center justify-center text-xs font-semibold text-[#6B667A] ${className}`}>
        Loading Google Maps...
      </div>
    );
  }

  const effectiveCircleCenter = circleCenter ?? (draggablePin ? { lat: draggablePin.lat, lng: draggablePin.lng } : center);

  return (
    <div className={`relative w-full ${heightClassName} rounded-[14px] overflow-hidden border border-[#E5E1EE] ${className}`}>
      <GoogleMap
        mapContainerStyle={{ width: '100%', height: '100%' }}
        center={center}
        zoom={zoom}
        onLoad={(map) => {
          mapRef.current = map;
        }}
        onClick={(e) => {
          if (e.latLng && onPinChange) {
            onPinChange(e.latLng.lat(), e.latLng.lng());
          }
        }}
        options={{
          disableDefaultUI: true,
          zoomControl: true,
          gestureHandling: 'greedy',
          styles: GOOGLE_CLEAN_STYLES,
        }}
      >
        {radiusMeters && radiusMeters > 0 && (
          <CircleF
            center={effectiveCircleCenter}
            radius={radiusMeters}
            options={{
              strokeColor: '#5B1EE6',
              strokeOpacity: 0.75,
              strokeWeight: 1.5,
              fillColor: '#5B1EE6',
              fillOpacity: 0.12,
              clickable: false,
            }}
          />
        )}

        {userLocation && (
          <MarkerF
            position={{ lat: userLocation.lat, lng: userLocation.lng }}
            label={{ text: userLocation.label || 'You', color: '#FFFFFF', fontWeight: 'bold', fontSize: '11px' }}
          />
        )}

        {markers.map((m) => (
          <MarkerF
            key={m.id}
            position={{ lat: m.lat, lng: m.lng }}
            zIndex={m.selected ? 1000 : 1}
            title={`${m.title}${m.distanceLabel ? ` · ${m.distanceLabel}` : ''}`}
            label={m.badgeLabel ? { text: m.badgeLabel, color: '#FFFFFF', fontWeight: 'bold', fontSize: '10px' } : undefined}
            onClick={() => onMarkerClick?.(m.id)}
          />
        ))}

        {draggablePin && (
          <MarkerF
            position={{ lat: draggablePin.lat, lng: draggablePin.lng }}
            draggable={Boolean(onPinChange)}
            onDragEnd={(e) => {
              if (e.latLng && onPinChange) {
                onPinChange(e.latLng.lat(), e.latLng.lng());
              }
            }}
          />
        )}
      </GoogleMap>
    </div>
  );
}

export function RealStreetMap(props: RealStreetMapProps) {
  const googleKey = getValidGoogleMapsKey();
  const [forceLeaflet, setForceLeaflet] = useState(!googleKey);

  if (forceLeaflet || !googleKey) {
    return <LeafletStreetMapView {...props} />;
  }

  return (
    <GoogleStreetMapView
      {...props}
      apiKey={googleKey}
      onFallbackToLeaflet={() => setForceLeaflet(true)}
    />
  );
}
