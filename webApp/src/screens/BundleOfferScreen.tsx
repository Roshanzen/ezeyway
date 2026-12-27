import React from 'react';
import { useApp } from '../state/AppContext';
import { ContextualHeader } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

export function BundleOfferScreen() {
  const { state, getMarket, claimOffer, navigate } = useApp();
  const offer =
    state.offers.find((o) => o.id === state.selectedOfferId && o.template === 'bundle') ??
    state.offers.find((o) => o.template === 'bundle');
  const market = offer ? getMarket(offer.marketId) : undefined;

  if (!offer) return null;

  const items = offer.bundleItems ?? [
    {
      title: '1st Ceremonial Matcha',
      subtitle: 'Oat or whole milk • 12 oz',
      priceLabel: '$6.50',
      icon: 'local_cafe',
    },
    {
      title: '2nd Ceremonial Matcha',
      subtitle: 'Equal or lesser value',
      priceLabel: 'FREE',
      isFree: true,
      icon: 'redeem',
    },
  ];

  return (
    <div className="min-h-screen flex flex-col bg-light-surface dark:bg-dark-surface text-light-on-surface dark:text-dark-on-surface pb-10">
      <ContextualHeader
        title="2-for-1 Bundle"
        backLabel="Back"
        right={
          <span className="inline-flex items-center gap-1 px-3 py-1 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm whitespace-nowrap">
            <Icon name="redeem" className="text-label-lg" />
            <span>2-FOR-1</span>
          </span>
        }
      />

      <main className="flex-1 w-full max-w-xl mx-auto px-4 md:px-6 pt-4 md:pt-6 flex flex-col gap-4 animate-surface-enter">
        {/* Bundle Hero Card */}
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
                  {offer.scheduleLabel}
                </p>
              </div>
            </div>
            <span className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums shrink-0">
              {offer.qrCode}
            </span>
          </header>

          <SmartImage
            src={offer.imageUrl}
            alt={offer.title}
            className="w-full h-48 object-cover rounded-lg"
          />

          <div className="flex flex-col gap-1">
            <h3 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface">
              {offer.title}
            </h3>
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant text-pretty">
              {offer.description}
            </p>
          </div>
        </article>

        {/* Bundle Pairing Breakdown */}
        <section
          aria-label="Included bundle items"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-3"
        >
          <div className="flex items-baseline justify-between">
            <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface">
              What is paired
            </h2>
            <span className="text-label-sm text-success tabular-nums">
              {offer.savingsLabel ?? 'Save $6.50'}
            </span>
          </div>

          <div className="flex flex-col gap-2">
            {items.map((item, idx) => (
              <div
                key={idx}
                className={`rounded-lg p-3 flex items-center justify-between gap-2 ${
                  item.isFree
                    ? 'bg-light-secondary-container dark:bg-dark-secondary-container'
                    : 'bg-light-surface-container-low dark:bg-dark-surface-container'
                }`}
              >
                <div className="flex items-center gap-3 min-w-0">
                  <Icon
                    name={item.icon}
                    className="text-title-md text-light-primary dark:text-dark-primary shrink-0"
                  />
                  <div className="min-w-0">
                    <p
                      className={`text-label-lg truncate ${
                        item.isFree
                          ? 'text-light-on-secondary-container dark:text-dark-on-secondary-container'
                          : 'text-light-on-surface dark:text-dark-on-surface'
                      }`}
                    >
                      {item.title}
                    </p>
                    <p
                      className={`text-label-sm truncate ${
                        item.isFree
                          ? 'text-light-on-secondary-container/80 dark:text-dark-on-secondary-container/80'
                          : 'text-light-on-surface-variant dark:text-dark-on-surface-variant'
                      }`}
                    >
                      {item.subtitle}
                    </p>
                  </div>
                </div>
                <span
                  className={`text-label-lg tabular-nums shrink-0 ${
                    item.isFree
                      ? 'text-light-primary dark:text-dark-primary font-semibold'
                      : 'text-light-on-surface dark:text-dark-on-surface'
                  }`}
                >
                  {item.priceLabel}
                </span>
              </div>
            ))}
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
            <span>{offer.claimedByUser ? '2-for-1 Bundle Activated' : 'Activate 2-for-1 Bundle'}</span>
          </button>

          <button
            type="button"
            onClick={() => navigate('qr_review', { offerId: offer.id })}
            className="w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-lg hover:bg-light-surface-variant transition-colors"
          >
            <Icon name="qr_code_2" className="text-title-md" />
            <span>Review via QR</span>
          </button>
        </div>
      </main>
    </div>
  );
}
