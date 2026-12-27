import React, { useRef, useState } from 'react';
import { useApp } from '../state/AppContext';
import type { MarketCategory } from '../types';
import { ContextualHeader } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { StoreGpsMapPicker } from '../components/StoreGpsMapPicker';

const CATEGORIES: MarketCategory[] = [
  'Food & Bakery',
  'Tea & Coffee',
  'Groceries',
  'Fashion',
  'Services',
];

export function ListNewMarketScreen() {
  const { state, saveMarket } = useApp();
  const existing = state.editingMarketId
    ? state.markets.find((m) => m.id === state.editingMarketId)
    : undefined;

  const [name, setName] = useState(existing?.name ?? 'Patan Artisan Roasters');
  const [category, setCategory] = useState<MarketCategory>(
    existing?.category ?? 'Food & Bakery',
  );
  const [address, setAddress] = useState(
    existing?.address ?? '24 Jhamsikhel Road, Kathmandu',
  );
  const [opens, setOpens] = useState(existing?.opens ?? '7:00 AM');
  const [closes, setCloses] = useState(existing?.closes ?? '6:00 PM');
  const [coverPreview, setCoverPreview] = useState<string | null>(
    existing?.coverUrl ?? null,
  );
  const [latitude, setLatitude] = useState<number>(
    existing?.latitude ?? state.businessSettings.latitude ?? 27.7154,
  );
  const [longitude, setLongitude] = useState<number>(
    existing?.longitude ?? state.businessSettings.longitude ?? 85.3123,
  );
  const [wardArea, setWardArea] = useState<string>(
    existing?.wardArea ?? state.businessSettings.wardArea ?? 'Thamel',
  );
  const [city, setCity] = useState<string>(
    existing?.city ?? state.businessSettings.city ?? 'Kathmandu',
  );
  const fileRef = useRef<HTMLInputElement | null>(null);

  const initials = name
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0]?.toUpperCase() ?? '')
    .join('');

  const handleFile = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') setCoverPreview(reader.result);
    };
    reader.readAsDataURL(file);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) return;
    saveMarket({
      id: existing?.id,
      name: name.trim(),
      category,
      address: address.trim(),
      opens: opens.trim(),
      closes: closes.trim(),
      coverUrl: coverPreview ?? undefined,
      latitude,
      longitude,
      wardArea,
      city,
    });
  };

  return (
    <div className="min-h-screen flex flex-col bg-light-surface dark:bg-dark-surface text-light-on-surface dark:text-dark-on-surface pb-10">
      <ContextualHeader
        title={existing ? 'Edit Market' : 'List New Market'}
        backLabel="Back to markets"
        right={
          <span className="font-mono text-mono-md px-2.5 py-1 rounded-full bg-white/15 text-white tabular-nums whitespace-nowrap">
            {existing ? existing.code : 'STORE #NEW'}
          </span>
        }
      />

      <form
        onSubmit={handleSubmit}
        className="flex-1 w-full max-w-2xl mx-auto px-4 md:px-6 pt-4 md:pt-6 flex flex-col gap-4 animate-surface-enter"
      >
        {/* Storefront Photo Upload */}
        <section
          aria-label="Storefront media"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-3"
        >
          <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface">
            Storefront Photo &amp; Logo
          </h2>
          <input
            ref={fileRef}
            type="file"
            accept="image/*"
            onChange={handleFile}
            className="hidden"
          />
          {coverPreview ? (
            <div className="relative rounded-lg overflow-hidden border border-light-outline-variant">
              <img
                src={coverPreview}
                alt="Market storefront preview"
                className="w-full h-36 object-cover"
              />
              <button
                type="button"
                onClick={() => fileRef.current?.click()}
                className="absolute bottom-2 right-2 px-3 py-1.5 rounded-full bg-black/70 text-white text-label-sm"
              >
                Change Photo
              </button>
            </div>
          ) : (
            <button
              type="button"
              onClick={() => fileRef.current?.click()}
              className="w-full h-32 rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container border border-dashed border-light-outline-variant dark:border-dark-outline-variant flex flex-col items-center justify-center gap-1 text-light-on-surface-variant dark:text-dark-on-surface-variant hover:text-light-on-surface transition-colors"
            >
              <Icon name="add_photo_alternate" className="text-headline-md" />
              <span className="text-label-lg">Upload market cover photo</span>
              <span className="text-label-sm">Shown in User Offer Feed</span>
            </button>
          )}
        </section>

        {/* Market Details Form */}
        <section
          aria-label="Market details"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-3"
        >
          <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface">
            Market Details
          </h2>

          <label className="flex flex-col gap-1">
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Market name
            </span>
            <input
              type="text"
              required
              value={name}
              onChange={(e) => setName(e.target.value)}
              className="w-full rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface focus:border-light-primary focus:ring-0"
            />
          </label>

          <div className="flex flex-col gap-1">
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Category
            </span>
            <div className="flex flex-wrap gap-2">
              {CATEGORIES.map((cat) => {
                const active = category === cat;
                return (
                  <button
                    key={cat}
                    type="button"
                    aria-pressed={active}
                    onClick={() => setCategory(cat)}
                    className={`px-3 py-1.5 rounded-full text-label-sm transition-colors ${
                      active
                        ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary'
                        : 'bg-light-surface-container-lowest dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant'
                    }`}
                  >
                    {cat}
                  </button>
                );
              })}
            </div>
          </div>

          <label className="flex flex-col gap-1">
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Neighborhood address
            </span>
            <input
              type="text"
              required
              value={address}
              onChange={(e) => setAddress(e.target.value)}
              className="w-full rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface focus:border-light-primary focus:ring-0"
            />
          </label>

          <div className="grid grid-cols-2 gap-3">
            <label className="flex flex-col gap-1">
              <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Opens
              </span>
              <input
                type="text"
                value={opens}
                onChange={(e) => setOpens(e.target.value)}
                className="w-full rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface tabular-nums focus:border-light-primary focus:ring-0"
              />
            </label>
            <label className="flex flex-col gap-1">
              <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Closes
              </span>
              <input
                type="text"
                value={closes}
                onChange={(e) => setCloses(e.target.value)}
                className="w-full rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface tabular-nums focus:border-light-primary focus:ring-0"
              />
            </label>
          </div>

          <StoreGpsMapPicker
            latitude={latitude}
            longitude={longitude}
            wardArea={wardArea}
            city={city}
            onChange={(next) => {
              setLatitude(next.latitude);
              setLongitude(next.longitude);
              setWardArea(next.wardArea);
              setCity(next.city);
              setAddress(`${next.wardArea}, ${next.city}`);
            }}
          />

          {/* Auto-Assigned Counter QR */}
          <div className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant p-3 flex items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              <Icon
                name="qr_code_2"
                className="text-headline-md text-light-primary dark:text-dark-primary"
              />
              <div>
                <p className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                  Master Counter QR
                </p>
                <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                  Ready to print after listing
                </p>
              </div>
            </div>
            <span className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums">
              {existing ? existing.code.replace('STORE ', '') : `#${initials || 'MK'}-${String(state.markets.length + 1).padStart(2, '0')}`}
            </span>
          </div>

          <button
            type="submit"
            className="w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-lg hover:bg-light-primary-container transition-colors"
          >
            <span>{existing ? 'Save Market Changes' : 'Publish Market'}</span>
          </button>
        </section>
      </form>
    </div>
  );
}
