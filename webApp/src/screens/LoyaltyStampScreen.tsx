import React from 'react';
import { useApp } from '../state/AppContext';
import { ContextualHeader } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

export function LoyaltyStampScreen() {
  const { state, getMarket, scanLoyaltyStamp, redeemLoyaltyReward, navigate } = useApp();
  const card = state.loyaltyCard;
  const market = getMarket(card.marketId);
  const unlocked = card.stamps >= card.goal;
  const remaining = Math.max(0, card.goal - card.stamps);

  return (
    <div className="min-h-screen flex flex-col bg-light-surface dark:bg-dark-surface text-light-on-surface dark:text-dark-on-surface pb-10">
      <ContextualHeader
        title="Loyalty Stamp"
        backLabel="Back"
        right={
          <span className="inline-flex items-center gap-1 px-3 py-1 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm tabular-nums whitespace-nowrap">
            <Icon name="loyalty" className="text-label-lg" />
            <span>
              {card.stamps} / {card.goal} Stamps
            </span>
          </span>
        }
      />

      <main className="flex-1 w-full max-w-xl mx-auto px-4 md:px-6 pt-4 md:pt-6 flex flex-col gap-4 animate-surface-enter">
        {/* Market Loyalty Card */}
        <article className="w-full rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 md:p-5 flex flex-col gap-4">
          <header className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-3 min-w-0">
              <SmartImage
                src={market?.avatarUrl ?? ''}
                alt={`${market?.name ?? 'Market'} logo`}
                className="w-10 h-10 rounded-full object-cover border border-light-outline-variant shrink-0"
              />
              <div className="min-w-0">
                <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface truncate">
                  {market?.name ?? 'Himalayan Bakehouse'}
                </h2>
                <p className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums">
                  {card.cardCode}
                </p>
              </div>
            </div>
            <span
              className={`px-2.5 py-1 rounded-full text-label-sm whitespace-nowrap shrink-0 ${
                unlocked
                  ? 'bg-success text-on-success'
                  : 'bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container'
              }`}
            >
              {unlocked ? 'Unlocked!' : `${remaining} Away`}
            </span>
          </header>

          {/* 5-Stamp Punch Grid */}
          <div
            className="grid grid-cols-5 gap-2"
            role="group"
            aria-label="Loyalty stamp progress"
          >
            {Array.from({ length: card.goal }).map((_, idx) => {
              const num = idx + 1;
              const stamped = num <= card.stamps;
              const isGoalSlot = num === card.goal;
              if (stamped) {
                return (
                  <div
                    key={num}
                    className={`aspect-square rounded-lg flex flex-col items-center justify-center gap-0.5 transition-transform duration-150 ${
                      isGoalSlot
                        ? 'bg-success text-on-success'
                        : 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary'
                    }`}
                  >
                    <Icon
                      name={isGoalSlot ? 'redeem' : 'check_circle'}
                      filled
                      className="text-headline-md"
                    />
                    <span className="font-mono text-label-sm tabular-nums">
                      {isGoalSlot ? 'FREE' : `#${num}`}
                    </span>
                  </div>
                );
              }
              return (
                <div
                  key={num}
                  className="aspect-square rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container border-2 border-dashed border-light-primary/60 dark:border-dark-primary/60 text-light-primary dark:text-dark-primary flex flex-col items-center justify-center gap-0.5"
                >
                  <Icon
                    name={isGoalSlot ? 'redeem' : 'radio_button_unchecked'}
                    className="text-headline-md"
                  />
                  <span className="text-label-sm tabular-nums">
                    {isGoalSlot ? 'FREE' : `#${num}`}
                  </span>
                </div>
              );
            })}
          </div>

          <div className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container p-3 flex items-center gap-3">
            <Icon
              name={unlocked ? 'celebration' : 'bakery_dining'}
              className="text-headline-md text-light-primary dark:text-dark-primary shrink-0"
            />
            <div>
              <p className="text-title-md text-light-on-surface dark:text-dark-on-surface">
                {unlocked
                  ? `Reward unlocked: ${card.rewardTitle}!`
                  : `Next scan unlocks ${card.rewardTitle}`}
              </p>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                {unlocked
                  ? 'Show this card at the checkout counter to redeem.'
                  : 'Scan the counter QR at checkout to stamp & review.'}
              </p>
            </div>
          </div>
        </article>

        {/* Recent QR Stamp Activity */}
        <section
          aria-label="Recent stamp history"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-3"
        >
          <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface">
            Recent QR Scans
          </h2>
          <ul className="flex flex-col divide-y divide-light-outline-variant dark:divide-dark-outline-variant">
            {card.logs.slice(0, 5).map((log) => (
              <li
                key={log.id}
                className="flex items-center justify-between py-2.5 gap-2 first:pt-0 last:pb-0"
              >
                <div className="min-w-0">
                  <p className="text-body-md text-light-on-surface dark:text-dark-on-surface truncate">
                    {log.offerTitle}
                  </p>
                  <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
                    {log.dateLabel} • {log.qrCode}
                  </p>
                </div>
                <span className="shrink-0 px-2.5 py-1 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm tabular-nums">
                  {log.deltaLabel}
                </span>
              </li>
            ))}
          </ul>
        </section>

        {/* Primary Actions */}
        <div className="flex flex-col gap-2">
          {unlocked ? (
            <button
              type="button"
              onClick={redeemLoyaltyReward}
              className="w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md bg-success text-on-success text-label-lg hover:opacity-95 transition-opacity"
            >
              <Icon name="redeem" className="text-title-md" />
              <span>Redeem Free Bakery Box</span>
            </button>
          ) : (
            <button
              type="button"
              onClick={scanLoyaltyStamp}
              className="w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-lg hover:bg-light-primary-container transition-colors"
            >
              <Icon name="qr_code_scanner" className="text-title-md" />
              <span>Scan Counter QR for Stamp</span>
            </button>
          )}
          <button
            type="button"
            onClick={() => navigate('qr_review', { offerId: state.offers[0]?.id ?? 'off-sourdough' })}
            className="w-full inline-flex items-center justify-center gap-2 px-6 py-2.5 rounded-md border border-light-outline-variant dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant text-label-sm hover:bg-light-surface-container-low transition-colors"
          >
            <Icon name="star" className="text-title-md" />
            <span>Write a Verified Review</span>
          </button>
        </div>
      </main>
    </div>
  );
}
