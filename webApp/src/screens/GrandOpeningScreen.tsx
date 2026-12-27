import React from 'react';
import { useApp } from '../state/AppContext';
import { ContextualHeader } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

export function GrandOpeningScreen() {
  const { state, getMarket, claimOffer, navigate } = useApp();
  const offer =
    state.offers.find((o) => o.id === state.selectedOfferId && o.template === 'grand') ??
    state.offers.find((o) => o.template === 'grand');
  const market = offer ? getMarket(offer.marketId) : undefined;

  if (!offer) return null;

  return (
    <div className="min-h-screen flex flex-col bg-light-surface dark:bg-dark-surface text-light-on-surface dark:text-dark-on-surface pb-10">
      <ContextualHeader
        title="Grand Opening"
        backLabel="Back"
        right={
          <span className="inline-flex items-center gap-1 px-3 py-1 rounded-full bg-light-tertiary-container dark:bg-dark-tertiary-container text-light-on-tertiary-container dark:text-dark-on-tertiary-container text-label-sm whitespace-nowrap">
            <Icon name="celebration" className="text-label-lg" />
            <span>New Market</span>
          </span>
        }
      />

      <main className="flex-1 w-full max-w-xl mx-auto px-4 md:px-6 pt-4 md:pt-6 flex flex-col gap-4 animate-surface-enter">
        {/* Grand Opening Hero Card */}
        <article className="w-full rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-3">
          <header className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-3 min-w-0">
              <SmartImage
                src={market?.avatarUrl ?? ''}
                alt={`${market?.name ?? 'Market'} logo`}
                className="w-10 h-10 rounded-full object-cover border border-light-outline-variant shrink-0"
              />
              <div className="min-w-0">
                <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface truncate">
                  {market?.name ?? 'Local Market'}
                </h2>
                <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
                  Opening Week • {market?.distanceKm ?? 0.3} km away
                </p>
              </div>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm whitespace-nowrap shrink-0">
              Welcome Gift
            </span>
          </header>

          <SmartImage
            src={offer.imageUrl}
            alt={offer.title}
            className="w-full h-48 object-cover rounded-lg"
          />

          <div className="flex flex-col gap-1">
            <h3 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface text-balance">
              {offer.title}
            </h3>
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant text-pretty">
              {offer.description}
            </p>
          </div>
        </article>

        {/* Visit Details & QR Pass */}
        <section
          aria-label="First visit details"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-3"
        >
          <div className="grid grid-cols-2 gap-3">
            <div className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container p-3 flex flex-col gap-0.5">
              <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Valid Dates
              </span>
              <span className="text-label-lg text-light-on-surface dark:text-dark-on-surface tabular-nums">
                {offer.validDates ?? 'Dec 24 – Dec 31'}
              </span>
            </div>
            <div className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container p-3 flex flex-col gap-0.5">
              <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Store Hours
              </span>
              <span className="text-label-lg text-light-on-surface dark:text-dark-on-surface tabular-nums">
                {offer.storeHours ?? '8 AM – 8 PM'}
              </span>
            </div>
          </div>

          <div className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant p-3 flex items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              <div className="w-12 h-12 rounded-md bg-light-surface-container-lowest dark:bg-dark-surface-container-high border border-light-outline-variant flex items-center justify-center shrink-0">
                <Icon name="qr_code_2" className="text-headline-lg text-light-on-surface dark:text-dark-on-surface" />
              </div>
              <div>
                <p className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                  First-Visit QR Pass
                </p>
                <p className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums">
                  {offer.qrCode}
                </p>
              </div>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm whitespace-nowrap">
              {offer.limitLabel ?? '1 per user'}
            </span>
          </div>
        </section>

        {/* Primary Actions */}
        <div className="flex flex-col gap-2">
          <button
            type="button"
            disabled={offer.claimedByUser}
            onClick={() => claimOffer(offer.id)}
            className={`w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md text-label-lg transition-colors ${
              offer.claimedByUser
                ? 'bg-success text-on-success cursor-default'
                : 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary hover:bg-light-primary-container'
            }`}
          >
            {offer.claimedByUser && <Icon name="check_circle" filled className="text-title-md" />}
            <span>{offer.claimedByUser ? 'Welcome Gift Claimed' : 'Claim Welcome Gift'}</span>
          </button>

          <button
            type="button"
            onClick={() => navigate('qr_review', { offerId: offer.id })}
            className="w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-lg hover:bg-light-surface-variant transition-colors"
          >
            <Icon name="qr_code_scanner" className="text-title-md" />
            <span>Scan QR to Review</span>
          </button>
        </div>
      </main>
    </div>
  );
}
