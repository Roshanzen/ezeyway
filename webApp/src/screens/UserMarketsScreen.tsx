import React, { useState } from 'react';
import { useApp } from '../state/AppContext';
import type { MarketCategory } from '../types';
import { ShellLayout } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

interface UserMarketsScreenProps {
  onOpenScanner: () => void;
}

const FILTERS: ('All' | MarketCategory)[] = [
  'All',
  'Food & Bakery',
  'Tea & Coffee',
  'Groceries',
  'Fashion',
  'Services',
];

export function UserMarketsScreen({ onOpenScanner }: UserMarketsScreenProps) {
  const { state, openOfferDetail, navigate } = useApp();
  const [filter, setFilter] = useState<'All' | MarketCategory>('All');
  const [search, setSearch] = useState('');

  const filtered = state.markets.filter((m) => {
    const matchesCat = filter === 'All' || m.category === filter;
    const matchesQuery =
      !search.trim() ||
      m.name.toLowerCase().includes(search.toLowerCase()) ||
      m.neighborhood.toLowerCase().includes(search.toLowerCase());
    return matchesCat && matchesQuery;
  });

  return (
    <ShellLayout activeTab="user_markets" onOpenScanner={onOpenScanner}>
      <div className="flex flex-col gap-4 md:gap-6">
        <section className="flex flex-col md:flex-row md:items-center justify-between gap-3">
          <div>
            <h1 className="font-headline text-headline-md text-light-on-surface dark:text-dark-on-surface">
              Nearby Map · Kathmandu
            </h1>
            <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
              {state.markets.length} verified stores within 3 km
            </p>
          </div>
          <div className="relative w-full md:w-72">
            <Icon
              name="search"
              className="absolute left-3 top-1/2 -translate-y-1/2 text-title-md text-light-on-surface-variant pointer-events-none"
            />
            <input
              type="search"
              value={search}
              onChange={(e) => setSearch(e.target.value)}
              placeholder="Search markets or street..."
              className="w-full rounded-md bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant pl-10 pr-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface focus:border-light-primary focus:ring-0"
            />
          </div>
        </section>

        <div className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-0.5">
          {FILTERS.map((cat) => {
            const active = filter === cat;
            return (
              <button
                key={cat}
                type="button"
                aria-pressed={active}
                onClick={() => setFilter(cat)}
                className={`shrink-0 px-3 py-1.5 rounded-full text-label-sm whitespace-nowrap transition-colors duration-120 ${
                  active
                    ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary'
                    : 'bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant'
                }`}
              >
                {cat}
              </button>
            );
          })}
        </div>

        <section className="grid grid-cols-1 md:grid-cols-2 gap-4">
          {filtered.map((market) => {
            const liveOffers = state.offers.filter(
              (o) => o.marketId === market.id && o.status === 'live',
            );
            const firstOffer = liveOffers[0];
            return (
              <article
                key={market.id}
                className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-3"
              >
                <header className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-3 min-w-0">
                    <SmartImage
                      src={market.avatarUrl}
                      alt={`${market.name} logo`}
                      className="w-11 h-11 rounded-full object-cover border border-light-outline-variant shrink-0"
                    />
                    <div className="min-w-0">
                      <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface truncate">
                        {market.name}
                      </h2>
                      <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant truncate">
                        {market.category} • {market.neighborhood}
                      </p>
                    </div>
                  </div>
                  <span
                    className={`px-2.5 py-1 rounded-full text-label-sm whitespace-nowrap shrink-0 ${
                      market.badge === 'New'
                        ? 'bg-light-tertiary-container dark:bg-dark-tertiary-container text-light-on-tertiary-container dark:text-dark-on-tertiary-container'
                        : 'bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container'
                    }`}
                  >
                    {market.badge}
                  </span>
                </header>

                {market.coverUrl && (
                  <SmartImage
                    src={market.coverUrl}
                    alt={`${market.name} storefront`}
                    className="w-full h-36 object-cover rounded-lg"
                  />
                )}

                <div className="grid grid-cols-3 gap-2 rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container p-3">
                  <div>
                    <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                      Live Offers
                    </p>
                    <p className="text-title-md text-light-on-surface dark:text-dark-on-surface tabular-nums">
                      {liveOffers.length}
                    </p>
                  </div>
                  <div>
                    <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                      Distance
                    </p>
                    <p className="text-title-md text-light-on-surface dark:text-dark-on-surface tabular-nums">
                      {market.distanceKm} km
                    </p>
                  </div>
                  <div>
                    <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                      Rating
                    </p>
                    <p className="text-title-md text-light-primary dark:text-dark-primary tabular-nums">
                      {market.rating.toFixed(1)} ★
                    </p>
                  </div>
                </div>

                <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                  {market.address} • {market.opens} – {market.closes}
                </p>

                <footer className="pt-3 border-t border-light-outline-variant dark:border-dark-outline-variant flex items-center justify-between gap-2">
                  <span className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums">
                    {market.code}
                  </span>
                  <div className="flex items-center gap-2">
                    {firstOffer && (
                      <button
                        type="button"
                        onClick={() => openOfferDetail(firstOffer.id)}
                        className="px-3 py-1.5 rounded-md bg-light-surface-container-low dark:bg-dark-surface-container text-light-on-surface dark:text-dark-on-surface text-label-sm"
                      >
                        View Offer
                      </button>
                    )}
                    <button
                      type="button"
                      onClick={() =>
                        firstOffer
                          ? navigate('qr_review', { offerId: firstOffer.id })
                          : navigate('user_feed')
                      }
                      className="px-3 py-1.5 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-sm"
                    >
                      Scan QR
                    </button>
                  </div>
                </footer>
              </article>
            );
          })}
        </section>
      </div>
    </ShellLayout>
  );
}
