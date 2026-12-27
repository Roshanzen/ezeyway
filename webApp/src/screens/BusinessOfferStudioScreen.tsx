import React, { useEffect, useState } from 'react';
import { useApp } from '../state/AppContext';
import type { OfferTemplate } from '../types';
import { ShellLayout } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

interface TemplateMeta {
  id: OfferTemplate;
  name: string;
  subtitle: string;
  icon: string;
  iconColor: string;
  defaultTitle: string;
  defaultBadge: string;
  defaultUntil: string;
  defaultDesc: string;
}

const TEMPLATES: TemplateMeta[] = [
  {
    id: 'flash',
    name: 'Flash Deal',
    subtitle: 'Countdown + % off badge',
    icon: 'bolt',
    iconColor: 'text-light-primary dark:text-dark-primary',
    defaultTitle: 'Himalayan Sourdough Box',
    defaultBadge: '30% OFF',
    defaultUntil: 'Ends in 04:00:00',
    defaultDesc: 'Two stone-oven sourdough rolls straight from the evening batch.',
  },
  {
    id: 'bundle',
    name: 'Buy 1 Get 1',
    subtitle: 'Pair two items at one price',
    icon: 'redeem',
    iconColor: 'text-light-tertiary dark:text-dark-tertiary',
    defaultTitle: 'Spiced Masala Chiya Duo',
    defaultBadge: 'Buy 1 Get 1',
    defaultUntil: 'Ends in 03:00:00',
    defaultDesc: 'Order one Ilam chiya and get a second cup free for a friend.',
  },
  {
    id: 'grand',
    name: 'Grand Opening',
    subtitle: 'Welcome gift for first visits',
    icon: 'celebration',
    iconColor: 'text-accent',
    defaultTitle: 'Mustang Apple Crate Drop',
    defaultBadge: '25% OFF',
    defaultUntil: 'Ends in 06:00:00',
    defaultDesc: 'Celebrate our Kathmandu storefront opening with fresh farm produce.',
  },
  {
    id: 'loyalty',
    name: 'Loyalty Stamp',
    subtitle: '5th QR scan reward free',
    icon: 'loyalty',
    iconColor: 'text-light-primary dark:text-dark-primary',
    defaultTitle: '5-Stamp Bakery Card',
    defaultBadge: 'Active',
    defaultUntil: 'Ongoing',
    defaultDesc: 'Scan at checkout every visit. Your 5th stamp unlocks a free box.',
  },
];

export function BusinessOfferStudioScreen() {
  const {
    state,
    setStudioTemplate,
    setSelectedMarket,
    startCreateMarket,
    publishOffer,
    navigate,
  } = useApp();

  const myMarkets = state.markets.filter((m) => m.ownedByBusiness);
  const activeMarket =
    myMarkets.find((m) => m.id === state.selectedMarketId) ?? myMarkets[0];
  const selectedMeta =
    TEMPLATES.find((t) => t.id === state.studioTemplate) ?? TEMPLATES[0];

  const [title, setTitle] = useState(selectedMeta.defaultTitle);
  const [badgeLabel, setBadgeLabel] = useState(selectedMeta.defaultBadge);
  const [validUntil, setValidUntil] = useState(selectedMeta.defaultUntil);
  const [description, setDescription] = useState(selectedMeta.defaultDesc);

  useEffect(() => {
    setTitle(selectedMeta.defaultTitle);
    setBadgeLabel(selectedMeta.defaultBadge);
    setValidUntil(selectedMeta.defaultUntil);
    setDescription(selectedMeta.defaultDesc);
  }, [selectedMeta.id, selectedMeta.defaultTitle, selectedMeta.defaultBadge, selectedMeta.defaultUntil, selectedMeta.defaultDesc]);

  const qrPrefix =
    selectedMeta.id === 'loyalty' ? 'CARD #EZ-901' : 'QR #EZ-710';

  const handlePublish = (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeMarket || !title.trim()) return;
    publishOffer({
      marketId: activeMarket.id,
      template: state.studioTemplate,
      title,
      badgeLabel,
      validUntil,
      description,
    });
  };

  const handlePreviewTemplate = () => {
    const map: Record<OfferTemplate, 'offer_flash' | 'offer_bundle' | 'offer_grand' | 'offer_loyalty'> = {
      flash: 'offer_flash',
      bundle: 'offer_bundle',
      grand: 'offer_grand',
      loyalty: 'offer_loyalty',
    };
    const matchingOffer = state.offers.find((o) => o.template === state.studioTemplate);
    navigate(map[state.studioTemplate], { offerId: matchingOffer?.id });
  };

  return (
    <ShellLayout activeTab="biz_studio">
      <div className="flex flex-col gap-4 md:gap-6">
        {/* Active Market Listing Selector */}
        <section
          aria-label="Active business market"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-3 md:p-4 flex items-center justify-between gap-3"
        >
          <div className="flex items-center gap-3 min-w-0">
            <SmartImage
              src={activeMarket?.avatarUrl ?? ''}
              alt={`${activeMarket?.name ?? 'Market'} logo`}
              className="w-11 h-11 rounded-full object-cover border border-light-outline-variant shrink-0"
            />
            <div className="min-w-0">
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Active Market
              </p>
              <select
                aria-label="Select active market"
                value={activeMarket?.id ?? ''}
                onChange={(e) => setSelectedMarket(e.target.value)}
                className="border-0 bg-transparent p-0 pr-6 text-title-md text-light-on-surface dark:text-dark-on-surface focus:ring-0 max-w-full"
              >
                {myMarkets.map((m) => (
                  <option key={m.id} value={m.id} className="text-light-on-surface">
                    {m.name}
                  </option>
                ))}
              </select>
            </div>
          </div>
          <button
            type="button"
            onClick={startCreateMarket}
            className="shrink-0 inline-flex items-center gap-1 px-3 py-2 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm whitespace-nowrap"
          >
            <Icon name="add" className="text-label-lg" />
            <span>List Market</span>
          </button>
        </section>

        <div className="grid grid-cols-1 lg:grid-cols-2 gap-4 md:gap-6 items-start">
          {/* Step 1: Choose Offer Template */}
          <section aria-label="Offer templates" className="flex flex-col gap-3">
            <div className="flex items-baseline justify-between gap-2">
              <h1 className="font-headline text-headline-md text-light-on-surface dark:text-dark-on-surface">
                Choose Offer Template
              </h1>
              <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Step 1 of 2
              </span>
            </div>

            <div className="grid grid-cols-2 gap-3 items-stretch">
              {TEMPLATES.map((tpl) => {
                const selected = state.studioTemplate === tpl.id;
                return (
                  <button
                    key={tpl.id}
                    type="button"
                    aria-pressed={selected}
                    onClick={() => setStudioTemplate(tpl.id)}
                    className={`h-full text-left rounded-xl p-3.5 md:p-4 flex flex-col justify-between gap-4 transition-colors duration-120 ${
                      selected
                        ? 'bg-light-secondary-container dark:bg-dark-secondary-container border-2 border-light-primary dark:border-dark-primary'
                        : 'bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant hover:border-light-primary'
                    }`}
                  >
                    <header className="w-full flex items-center justify-between gap-2">
                      <Icon name={tpl.icon} className={`text-headline-md ${tpl.iconColor}`} />
                      {selected ? (
                        <span className="px-2 py-0.5 rounded-full bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-sm whitespace-nowrap">
                          Selected
                        </span>
                      ) : (
                        <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                          Template
                        </span>
                      )}
                    </header>
                    <div>
                      <h2
                        className={`text-title-md ${
                          selected
                            ? 'text-light-on-secondary-container dark:text-dark-on-secondary-container'
                            : 'text-light-on-surface dark:text-dark-on-surface'
                        }`}
                      >
                        {tpl.name}
                      </h2>
                      <p
                        className={`text-label-sm ${
                          selected
                            ? 'text-light-on-secondary-container/80 dark:text-dark-on-secondary-container/80'
                            : 'text-light-on-surface-variant dark:text-dark-on-surface-variant'
                        }`}
                      >
                        {tpl.subtitle}
                      </p>
                    </div>
                  </button>
                );
              })}
            </div>

            <button
              type="button"
              onClick={handlePreviewTemplate}
              className="w-full inline-flex items-center justify-center gap-2 py-2.5 rounded-md border border-light-outline-variant dark:border-dark-outline-variant bg-light-surface-container-lowest dark:bg-dark-surface-container-low text-light-primary dark:text-dark-primary text-label-lg hover:bg-light-surface-container-low transition-colors"
            >
              <Icon name="visibility" className="text-title-md" />
              <span>Preview {selectedMeta.name} Screen</span>
            </button>
          </section>

          {/* Step 2: Customize Offer & Generate QR */}
          <form
            onSubmit={handlePublish}
            aria-label="Customize offer"
            className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 md:p-5 flex flex-col gap-4"
          >
            {activeMarket && (
              <div className="rounded-xl bg-[#EFE9FE] dark:bg-dark-secondary-container px-3 py-2 flex items-center justify-between gap-2 text-xs">
                <span className="font-semibold text-[#5B1EE6] dark:text-[#A78BFA] flex items-center gap-1.5">
                  <Icon name="my_location" className="text-[15px]" />
                  <span>
                    Inherits Store GPS: {activeMarket.wardArea || activeMarket.neighborhood}, {activeMarket.city || 'Kathmandu'}
                  </span>
                </span>
                <span className="font-mono text-[11px] text-[#5B1EE6] dark:text-[#E9D5FF]">
                  {(activeMarket.latitude ?? 27.7154).toFixed(4)}, {(activeMarket.longitude ?? 85.3123).toFixed(4)}
                </span>
              </div>
            )}
            <div className="flex items-baseline justify-between gap-2">
              <h2 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface">
                Customize {selectedMeta.name}
              </h2>
              <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Step 2 of 2
              </span>
            </div>

            <div className="flex flex-col gap-3">
              <label className="flex flex-col gap-1">
                <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                  Offer title
                </span>
                <input
                  type="text"
                  required
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  className="w-full rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface focus:border-light-primary focus:ring-0"
                />
              </label>

              <div className="grid grid-cols-2 gap-3">
                <label className="flex flex-col gap-1">
                  <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                    Discount badge
                  </span>
                  <input
                    type="text"
                    value={badgeLabel}
                    onChange={(e) => setBadgeLabel(e.target.value)}
                    className="w-full rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface tabular-nums focus:border-light-primary focus:ring-0"
                  />
                </label>
                <label className="flex flex-col gap-1">
                  <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                    Valid until
                  </span>
                  <input
                    type="text"
                    value={validUntil}
                    onChange={(e) => setValidUntil(e.target.value)}
                    className="w-full rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface tabular-nums focus:border-light-primary focus:ring-0"
                  />
                </label>
              </div>

              <label className="flex flex-col gap-1">
                <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                  Description
                </span>
                <textarea
                  rows={2}
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  className="w-full rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface focus:border-light-primary focus:ring-0"
                />
              </label>

              {/* Auto-Generated QR Review Pass */}
              <div className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant p-3 flex items-center justify-between gap-3">
                <div className="flex items-center gap-3">
                  <div className="w-12 h-12 rounded-md bg-light-surface-container-lowest dark:bg-dark-surface-container-high border border-light-outline-variant flex items-center justify-center shrink-0">
                    <Icon name="qr_code_2" className="text-headline-lg text-light-on-surface dark:text-dark-on-surface" />
                  </div>
                  <div>
                    <p className="text-title-md text-light-on-surface dark:text-dark-on-surface">
                      Counter Review QR
                    </p>
                    <p className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums">
                      {qrPrefix}
                    </p>
                  </div>
                </div>
                <span className="px-2.5 py-1 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm whitespace-nowrap">
                  Ready
                </span>
              </div>

              <button
                type="submit"
                className="w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-lg hover:bg-light-primary-container transition-colors duration-120"
              >
                <span>Publish Offer</span>
              </button>
            </div>
          </form>
        </div>
      </div>
    </ShellLayout>
  );
}
