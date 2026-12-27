import React, { useEffect, useState } from 'react';
import { useApp } from '../state/AppContext';
import { ContextualHeader } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

function formatTimer(totalSeconds: number): string {
  const s = Math.max(0, totalSeconds);
  const hrs = Math.floor(s / 3600);
  const mins = Math.floor((s % 3600) / 60);
  const secs = s % 60;
  return [hrs, mins, secs].map((n) => String(n).padStart(2, '0')).join(':');
}

export function FlashDealScreen() {
  const { state, getMarket, claimOffer, navigate } = useApp();
  const offer =
    state.offers.find((o) => o.id === state.selectedOfferId && o.template === 'flash') ??
    state.offers.find((o) => o.template === 'flash');
  const market = offer ? getMarket(offer.marketId) : undefined;

  const [secondsLeft, setSecondsLeft] = useState(offer?.countdownSeconds ?? 8078);

  useEffect(() => {
    setSecondsLeft(offer?.countdownSeconds ?? 8078);
  }, [offer?.id, offer?.countdownSeconds]);

  useEffect(() => {
    const timer = window.setInterval(() => {
      setSecondsLeft((s) => (s > 0 ? s - 1 : 0));
    }, 1000);
    return () => window.clearInterval(timer);
  }, []);

  if (!offer) return null;

  const remaining = offer.stockRemaining ?? 7;
  const total = offer.stockTotal ?? 25;
  const progressPct = Math.min(100, Math.round(((total - remaining) / Math.max(1, total)) * 100));

  return (
    <div className="min-h-screen flex flex-col bg-light-surface dark:bg-dark-surface text-light-on-surface dark:text-dark-on-surface pb-10">
      <ContextualHeader
        title="Flash Deal"
        backLabel="Back"
        right={
          <span className="inline-flex items-center gap-1 px-3 py-1 rounded-full bg-accent text-on-accent text-label-sm whitespace-nowrap">
            <Icon name="bolt" className="text-label-lg" />
            <span>Live Deal</span>
          </span>
        }
      />

      <main className="flex-1 w-full max-w-xl mx-auto px-4 md:px-6 pt-4 md:pt-6 flex flex-col gap-4 animate-surface-enter">
        {/* Countdown & Stock Banner */}
        <section
          aria-label="Flash deal countdown"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-3"
        >
          <div className="flex items-center justify-between gap-2">
            <div>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Offer ends in
              </p>
              <p className="font-mono text-headline-lg text-accent tabular-nums">
                {formatTimer(secondsLeft)}
              </p>
            </div>
            <div className="text-right">
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Remaining
              </p>
              <p className="text-title-md text-light-on-surface dark:text-dark-on-surface tabular-nums">
                {remaining} of {total} boxes
              </p>
            </div>
          </div>
          <div className="w-full h-2.5 rounded-full bg-light-surface-container-low dark:bg-dark-surface-container overflow-hidden">
            <div
              className="h-full rounded-full bg-accent transition-all duration-300"
              style={{ width: `${progressPct}%` }}
            />
          </div>
        </section>

        {/* Flash Deal Offer Card */}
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
                  {market?.neighborhood ?? 'Downtown'} • {market?.distanceKm ?? 0.4} km away
                </p>
              </div>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-accent text-on-accent text-label-sm tabular-nums whitespace-nowrap shrink-0">
              {offer.badgeLabel}
            </span>
          </header>

          <SmartImage
            src={offer.imageUrl}
            alt={offer.title}
            className="w-full h-48 object-cover rounded-lg"
          />

          <div className="flex flex-col gap-1.5">
            <div className="flex items-baseline justify-between gap-2">
              <h3 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface">
                {offer.title}
              </h3>
              {(offer.priceCurrent || offer.priceOriginal) && (
                <div className="flex items-baseline gap-1.5 tabular-nums shrink-0">
                  <span className="text-title-md text-light-primary dark:text-dark-primary">
                    {offer.priceCurrent ?? '$11.20'}
                  </span>
                  <span className="text-label-sm text-light-on-surface-variant line-through">
                    {offer.priceOriginal ?? '$16.00'}
                  </span>
                </div>
              )}
            </div>
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant text-pretty">
              {offer.description}
            </p>
          </div>

          {/* QR Redemption & Review Pass */}
          <div className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant p-3 flex items-center justify-between gap-3">
            <div className="flex items-center gap-3">
              <div className="w-12 h-12 rounded-md bg-light-surface-container-lowest dark:bg-dark-surface-container-high border border-light-outline-variant flex items-center justify-center shrink-0">
                <Icon name="qr_code_2" className="text-headline-lg text-light-on-surface dark:text-dark-on-surface" />
              </div>
              <div>
                <p className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                  Flash QR Pass
                </p>
                <p className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums">
                  {offer.qrCode}
                </p>
              </div>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm whitespace-nowrap">
              {offer.claimedByUser ? 'Claimed' : 'In-Store'}
            </span>
          </div>
        </article>

        {/* Primary Actions */}
        <div className="flex flex-col gap-2">
          <button
            type="button"
            disabled={offer.claimedByUser}
            onClick={() => claimOffer(offer.id)}
            className={`w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md text-label-lg transition-colors duration-120 ${
              offer.claimedByUser
                ? 'bg-success text-on-success cursor-default'
                : 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary hover:bg-light-primary-container'
            }`}
          >
            {offer.claimedByUser && <Icon name="check_circle" filled className="text-title-md" />}
            <span>{offer.claimedByUser ? 'Flash Deal Claimed' : 'Claim Flash Deal'}</span>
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
