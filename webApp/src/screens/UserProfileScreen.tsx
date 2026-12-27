import React, { useState } from 'react';
import { useApp } from '../state/AppContext';
import { ShellLayout } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

interface UserProfileScreenProps {
  onOpenScanner: () => void;
}

export function UserProfileScreen({ onOpenScanner }: UserProfileScreenProps) {
  const {
    state,
    getMarket,
    setRole,
    setLanguageRegion,
    signOut,
    toggleDarkMode,
    openOfferDetail,
    navigate,
  } = useApp();

  const [tab, setTab] = useState<'reviews' | 'saved'>('reviews');
  const myReviews = state.reviews.filter((r) => r.createdByCurrentUser);
  const savedOffers = state.offers.filter((o) => o.savedByUser);

  return (
    <ShellLayout activeTab="user_profile" onOpenScanner={onOpenScanner}>
      <div className="max-w-2xl mx-auto flex flex-col gap-4 md:gap-6">
        {/* User Profile Title Box */}
        <section
          aria-label="User profile header"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 md:p-6 flex flex-col gap-4"
        >
          <div className="flex items-center gap-4">
            <SmartImage
              src={state.user.avatarUrl}
              alt={`${state.user.name} profile photo`}
              fallbackIcon="person"
              className="w-16 h-16 rounded-full object-cover border-2 border-light-primary dark:border-dark-primary shrink-0"
            />
            <div className="flex-1 min-w-0 flex flex-col gap-0.5">
              <div className="flex items-center justify-between gap-2">
                <h1 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface truncate">
                  {state.user.name}
                </h1>
                {state.user.verified && (
                  <span className="shrink-0 inline-flex items-center gap-1 px-2.5 py-1 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm">
                    <Icon name="verified" className="text-label-sm" />
                    <span>Verified</span>
                  </span>
                )}
              </div>
              <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant truncate">
                {state.user.handle} • {state.user.district}
              </p>
              <p className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums">
                {state.user.countryCode} {state.user.phone}
              </p>
            </div>
          </div>

          {/* Activity Summary Strip */}
          <div className="grid grid-cols-3 gap-2 rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container p-3">
            <button
              type="button"
              onClick={() => setTab('reviews')}
              className="text-left focus-visible:outline focus-visible:outline-2 focus-visible:outline-light-primary rounded"
            >
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                QR Reviews
              </p>
              <p className="text-title-md text-light-on-surface dark:text-dark-on-surface tabular-nums">
                {myReviews.length + 12}
              </p>
            </button>
            <button
              type="button"
              onClick={() => navigate('offer_loyalty', { offerId: state.offers[0]?.id ?? 'off-sourdough' })}
              className="text-left focus-visible:outline focus-visible:outline-2 focus-visible:outline-light-primary rounded"
            >
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Loyalty
              </p>
              <p className="text-title-md text-light-primary dark:text-dark-primary tabular-nums">
                {state.loyaltyCard.stamps} / {state.loyaltyCard.goal}
              </p>
            </button>
            <button
              type="button"
              onClick={() => setTab('saved')}
              className="text-left focus-visible:outline focus-visible:outline-2 focus-visible:outline-light-primary rounded"
            >
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Saved
              </p>
              <p className="text-title-md text-light-on-surface dark:text-dark-on-surface tabular-nums">
                {savedOffers.length}
              </p>
            </button>
          </div>
        </section>

        {/* My Verified QR Reviews / Saved Offers */}
        <section
          aria-label="Profile activity"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 md:p-6 flex flex-col gap-3"
        >
          <div className="flex items-center justify-between gap-2">
            <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface">
              {tab === 'reviews' ? 'My QR Reviews' : 'Saved Offers'}
            </h2>
            <div className="inline-flex items-center p-0.5 rounded-full bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant">
              <button
                type="button"
                onClick={() => setTab('reviews')}
                className={`px-3 py-1 rounded-full text-label-sm transition-colors ${
                  tab === 'reviews'
                    ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary'
                    : 'text-light-on-surface-variant dark:text-dark-on-surface-variant'
                }`}
              >
                Reviews
              </button>
              <button
                type="button"
                onClick={() => setTab('saved')}
                className={`px-3 py-1 rounded-full text-label-sm transition-colors ${
                  tab === 'saved'
                    ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary'
                    : 'text-light-on-surface-variant dark:text-dark-on-surface-variant'
                }`}
              >
                Saved ({savedOffers.length})
              </button>
            </div>
          </div>

          {tab === 'reviews' ? (
            <div className="flex flex-col gap-3">
              {myReviews.map((rev) => {
                const market = getMarket(rev.marketId);
                return (
                  <article
                    key={rev.id}
                    className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container p-3 flex flex-col gap-1.5"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                        {market?.name ?? 'Local Market'}
                      </span>
                      <span className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums">
                        {rev.qrCode}
                      </span>
                    </div>
                    <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant text-pretty">
                      {rev.rating.toFixed(1)} ★ — {rev.text}
                    </p>
                    {rev.businessReply && (
                      <div className="mt-1 rounded-md bg-light-secondary-container/60 dark:bg-dark-secondary-container/50 px-3 py-2 text-label-sm text-light-on-secondary-container dark:text-dark-on-secondary-container">
                        <span className="font-semibold">Reply from store:</span> {rev.businessReply}
                      </div>
                    )}
                  </article>
                );
              })}
            </div>
          ) : (
            <div className="flex flex-col gap-2.5">
              {savedOffers.length === 0 ? (
                <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant py-4 text-center">
                  Bookmark any offer in the feed to keep it here.
                </p>
              ) : (
                savedOffers.map((offer) => {
                  const market = getMarket(offer.marketId);
                  return (
                    <button
                      key={offer.id}
                      type="button"
                      onClick={() => openOfferDetail(offer.id)}
                      className="w-full rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container p-3 flex items-center justify-between gap-3 text-left hover:bg-light-surface-container dark:hover:bg-dark-surface-container-high transition-colors"
                    >
                      <div className="flex items-center gap-3 min-w-0">
                        <SmartImage
                          src={offer.imageUrl}
                          alt={offer.title}
                          className="w-12 h-12 rounded-lg object-cover shrink-0"
                        />
                        <div className="min-w-0">
                          <p className="text-label-lg text-light-on-surface dark:text-dark-on-surface truncate">
                            {offer.title}
                          </p>
                          <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant truncate">
                            {market?.name} • {offer.badgeLabel}
                          </p>
                        </div>
                      </div>
                      <Icon
                        name="chevron_right"
                        className="text-title-md text-light-on-surface-variant shrink-0"
                      />
                    </button>
                  );
                })
              )}
            </div>
          )}
        </section>

        {/* Preferences & Language/Region */}
        <section className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-4">
          <div className="flex items-center justify-between gap-3">
            <div>
              <p className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                Dark appearance
              </p>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Switch between clean light canvas and dark slate theme
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={state.darkMode}
              aria-label="Toggle dark appearance"
              onClick={toggleDarkMode}
              className={`w-11 h-6 rounded-full p-0.5 flex items-center transition-colors duration-120 shrink-0 ${
                state.darkMode
                  ? 'bg-light-primary dark:bg-dark-primary justify-end'
                  : 'bg-light-surface-variant dark:bg-dark-surface-variant justify-start'
              }`}
            >
              <span className="w-5 h-5 rounded-full bg-white shadow-sm" />
            </button>
          </div>

          <div className="pt-3 border-t border-light-outline-variant dark:border-dark-outline-variant flex items-center justify-between gap-3">
            <div>
              <p className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                Language &amp; Region
              </p>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Currency &amp; local storefront area
              </p>
            </div>
            <select
              aria-label="Language and region"
              value={state.languageRegion}
              onChange={(e) => setLanguageRegion(e.target.value)}
              className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-1.5 text-label-sm font-semibold"
            >
              <option value="English (Nepal)">English (Nepal)</option>
              <option value="नेपाली (Nepali)">नेपाली (Nepali)</option>
              <option value="English (US)">English (US)</option>
            </select>
          </div>
        </section>

        <div className="flex flex-col gap-2">
          <button
            type="button"
            onClick={() => setRole('business')}
            className="w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-lg hover:bg-light-surface-variant dark:hover:bg-dark-surface-variant transition-colors duration-120"
          >
            <Icon name="swap_horiz" className="text-title-md" />
            <span>Switch to Business Studio</span>
          </button>
          <button
            type="button"
            onClick={signOut}
            className="w-full inline-flex items-center justify-center gap-2 px-6 py-2.5 rounded-md border border-light-outline-variant dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant text-label-lg hover:bg-light-surface-container-low dark:hover:bg-dark-surface-container transition-colors duration-120"
          >
            <Icon name="logout" className="text-title-md" />
            <span>Sign Out</span>
          </button>
        </div>
      </div>
    </ShellLayout>
  );
}
