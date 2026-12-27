import React from 'react';
import { useApp } from '../state/AppContext';
import { ShellLayout } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

export function BusinessMarketsScreen() {
  const {
    state,
    startCreateMarket,
    startEditMarket,
    setSelectedMarket,
    navigate,
  } = useApp();

  const myMarkets = state.markets.filter((m) => m.ownedByBusiness);
  const totalLiveOffers = state.offers.filter(
    (o) =>
      o.status === 'live' && myMarkets.some((m) => m.id === o.marketId),
  ).length;

  return (
    <ShellLayout activeTab="biz_markets">
      <div className="flex flex-col gap-4 md:gap-6">
        {/* Page Header + List Market Action */}
        <section className="flex items-center justify-between gap-3">
          <div>
            <h1 className="font-headline text-headline-md text-light-on-surface dark:text-dark-on-surface">
              Your Markets
            </h1>
            <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
              {myMarkets.length} active storefronts • {totalLiveOffers} live offers
            </p>
          </div>
          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={() => navigate('biz_profile')}
              aria-label="Business account settings"
              className="inline-flex items-center justify-center w-10 h-10 rounded-md bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant text-light-on-surface dark:text-dark-on-surface hover:bg-light-surface-container-low transition-colors"
            >
              <Icon name="settings" className="text-title-md" />
            </button>
            <button
              type="button"
              onClick={startCreateMarket}
              className="inline-flex items-center justify-center gap-1.5 px-3.5 py-2.5 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-sm whitespace-nowrap hover:bg-light-primary-container transition-colors duration-120"
            >
              <Icon name="add" className="text-title-md" />
              <span>List Market</span>
            </button>
          </div>
        </section>

        {/* Listed Markets */}
        <section
          aria-label="Listed storefronts"
          className="grid grid-cols-1 md:grid-cols-2 gap-4"
        >
          {myMarkets.map((market) => {
            const liveCount = state.offers.filter(
              (o) => o.marketId === market.id && o.status === 'live',
            ).length;
            return (
              <article
                key={market.id}
                className="w-full rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-3"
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

                <div className="grid grid-cols-3 gap-2 rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container p-3">
                  <div>
                    <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                      Live Offers
                    </p>
                    <p className="text-title-md text-light-on-surface dark:text-dark-on-surface tabular-nums">
                      {liveCount}
                    </p>
                  </div>
                  <div>
                    <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                      QR Reviews
                    </p>
                    <p className="text-title-md text-light-on-surface dark:text-dark-on-surface tabular-nums">
                      {market.reviewCount}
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

                <footer className="pt-3 border-t border-light-outline-variant dark:border-dark-outline-variant flex items-center justify-between gap-2">
                  <span className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums">
                    {market.code}
                  </span>
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => startEditMarket(market.id)}
                      className="px-3 py-1.5 rounded-md bg-light-surface-container-low dark:bg-dark-surface-container text-light-on-surface dark:text-dark-on-surface text-label-sm hover:bg-light-surface-container transition-colors whitespace-nowrap"
                    >
                      Edit Store
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        setSelectedMarket(market.id);
                        navigate('biz_studio', { marketId: market.id });
                      }}
                      className="px-3 py-1.5 rounded-md bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm hover:bg-light-surface-variant transition-colors whitespace-nowrap"
                    >
                      Create Offer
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
