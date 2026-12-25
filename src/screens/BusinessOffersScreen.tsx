import React, { useMemo, useState } from 'react';
import { useApp } from '../state/AppContext';
import type { Offer, OfferStatus } from '../types';
import { ShellLayout } from '../components/AppShell';
import { Icon } from '../components/Icon';

function templateMeta(tpl: Offer['template']) {
  switch (tpl) {
    case 'flash':
      return { icon: 'bolt', label: 'Flash Deal', color: 'text-accent' };
    case 'bundle':
      return { icon: 'redeem', label: '2-for-1 Bundle', color: 'text-light-primary dark:text-dark-primary' };
    case 'grand':
      return { icon: 'celebration', label: 'Grand Opening', color: 'text-light-tertiary dark:text-dark-tertiary' };
    case 'loyalty':
      return { icon: 'loyalty', label: 'Loyalty Stamp', color: 'text-light-primary dark:text-dark-primary' };
  }
}

export function BusinessOffersScreen() {
  const { state, getMarket, navigate, openOfferDetail, updateOffer, updateOfferStatus } =
    useApp();
  const [statusFilter, setStatusFilter] = useState<OfferStatus>('live');
  const [editing, setEditing] = useState<Offer | null>(null);
  const [editTitle, setEditTitle] = useState('');
  const [editBadge, setEditBadge] = useState('');
  const [editUntil, setEditUntil] = useState('');

  const myMarketIds = useMemo(
    () => new Set(state.markets.filter((m) => m.ownedByBusiness).map((m) => m.id)),
    [state.markets],
  );

  const bizOffers = useMemo(
    () => state.offers.filter((o) => myMarketIds.has(o.marketId)),
    [state.offers, myMarketIds],
  );

  const counts = useMemo(
    () => ({
      live: bizOffers.filter((o) => o.status === 'live').length,
      scheduled: bizOffers.filter((o) => o.status === 'scheduled').length,
      ended: bizOffers.filter((o) => o.status === 'ended').length,
    }),
    [bizOffers],
  );

  const visible = bizOffers.filter((o) => o.status === statusFilter);

  const openEditor = (offer: Offer) => {
    setEditing(offer);
    setEditTitle(offer.title);
    setEditBadge(offer.badgeLabel);
    setEditUntil(offer.validUntil);
  };

  const handleSaveEdit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!editing) return;
    updateOffer(editing.id, {
      title: editTitle.trim() || editing.title,
      badgeLabel: editBadge.trim() || editing.badgeLabel,
      validUntil: editUntil.trim() || editing.validUntil,
    });
    setEditing(null);
  };

  return (
    <ShellLayout activeTab="biz_offers">
      <div className="flex flex-col gap-4 md:gap-6">
        {/* Page Header + Filter Chips */}
        <section className="flex flex-col gap-3">
          <div className="flex items-center justify-between gap-2">
            <div>
              <h1 className="font-headline text-headline-md text-light-on-surface dark:text-dark-on-surface">
                Active Offers
              </h1>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
                {bizOffers.length} offers across {myMarketIds.size} markets
              </p>
            </div>
            <button
              type="button"
              onClick={() => navigate('biz_studio')}
              className="inline-flex items-center justify-center gap-1.5 px-3.5 py-2.5 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-sm whitespace-nowrap hover:bg-light-primary-container transition-colors"
            >
              <Icon name="add" className="text-title-md" />
              <span>New Offer</span>
            </button>
          </div>

          <div
            className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-0.5"
            role="group"
            aria-label="Filter business offers"
          >
            {(['live', 'scheduled', 'ended'] as OfferStatus[]).map((status) => {
              const active = statusFilter === status;
              const label =
                status === 'live'
                  ? `Live (${counts.live})`
                  : status === 'scheduled'
                  ? `Scheduled (${counts.scheduled})`
                  : `Ended (${counts.ended})`;
              return (
                <button
                  key={status}
                  type="button"
                  aria-pressed={active}
                  onClick={() => setStatusFilter(status)}
                  className={`shrink-0 inline-flex items-center px-3 py-1.5 rounded-full text-label-sm whitespace-nowrap transition-colors duration-120 ${
                    active
                      ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary'
                      : 'bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant'
                  }`}
                >
                  {label}
                </button>
              );
            })}
          </div>
        </section>

        {/* Published Offer Management Cards */}
        {visible.length === 0 ? (
          <div className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-8 text-center">
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant">
              No {statusFilter} offers right now.
            </p>
          </div>
        ) : (
          <section
            aria-label="Published offers list"
            className="grid grid-cols-1 md:grid-cols-2 gap-4"
          >
            {visible.map((offer) => {
              const meta = templateMeta(offer.template);
              const market = getMarket(offer.marketId);
              const badgeCls =
                offer.badgeTone === 'accent'
                  ? 'bg-accent text-on-accent'
                  : offer.badgeTone === 'tertiary'
                  ? 'bg-light-tertiary-container dark:bg-dark-tertiary-container text-light-on-tertiary-container dark:text-dark-on-tertiary-container'
                  : 'bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container';
              return (
                <article
                  key={offer.id}
                  className="w-full rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-3"
                >
                  <header className="flex items-start justify-between gap-2">
                    <button
                      type="button"
                      onClick={() => openOfferDetail(offer.id)}
                      className="flex items-center gap-3 min-w-0 text-left"
                    >
                      <div
                        className={`w-10 h-10 rounded-md bg-light-surface-container-low dark:bg-dark-surface-container flex items-center justify-center shrink-0 ${meta.color}`}
                      >
                        <Icon name={meta.icon} className="text-title-md" />
                      </div>
                      <div className="min-w-0">
                        <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface truncate hover:text-light-primary transition-colors">
                          {offer.title}
                        </h2>
                        <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant truncate">
                          {meta.label} • {market?.name.split(' ')[0] ?? 'Market'}
                        </p>
                      </div>
                    </button>
                    <span className={`px-2.5 py-1 rounded-full text-label-sm tabular-nums whitespace-nowrap shrink-0 ${badgeCls}`}>
                      {offer.badgeLabel}
                    </span>
                  </header>

                  <div className="flex items-center justify-between rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container px-3 py-2 gap-2">
                    <span className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums">
                      {offer.qrCode}
                    </span>
                    <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums truncate">
                      {offer.claimedCount} claimed • {offer.reviewCount} QR reviews
                    </span>
                  </div>

                  <footer className="pt-3 border-t border-light-outline-variant dark:border-dark-outline-variant flex items-center justify-between gap-2">
                    <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
                      {offer.validUntil}
                    </span>
                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => navigate('biz_qr_poster', { offerId: offer.id })}
                        className="px-3 py-1.5 rounded-md bg-light-surface-container-low dark:bg-dark-surface-container text-light-on-surface dark:text-dark-on-surface text-label-sm whitespace-nowrap"
                      >
                        Show QR
                      </button>
                      <button
                        type="button"
                        onClick={() => openEditor(offer)}
                        className="px-3 py-1.5 rounded-md bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm whitespace-nowrap"
                      >
                        Edit
                      </button>
                    </div>
                  </footer>
                </article>
              );
            })}
          </section>
        )}
      </div>

      {/* Edit Offer Modal */}
      {editing && (
        <div
          className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-end md:items-center justify-center p-0 md:p-4"
          onClick={() => setEditing(null)}
        >
          <form
            onSubmit={handleSaveEdit}
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-md rounded-t-2xl md:rounded-2xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-5 flex flex-col gap-4"
          >
            <div className="flex items-center justify-between">
              <h2 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface">
                Edit Offer
              </h2>
              <button
                type="button"
                aria-label="Close"
                onClick={() => setEditing(null)}
                className="text-light-on-surface-variant"
              >
                <Icon name="close" className="text-title-md" />
              </button>
            </div>
            <label className="flex flex-col gap-1">
              <span className="text-label-sm text-light-on-surface-variant">Offer title</span>
              <input
                type="text"
                value={editTitle}
                onChange={(e) => setEditTitle(e.target.value)}
                className="rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface"
              />
            </label>
            <div className="grid grid-cols-2 gap-3">
              <label className="flex flex-col gap-1">
                <span className="text-label-sm text-light-on-surface-variant">Badge</span>
                <input
                  type="text"
                  value={editBadge}
                  onChange={(e) => setEditBadge(e.target.value)}
                  className="rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface"
                />
              </label>
              <label className="flex flex-col gap-1">
                <span className="text-label-sm text-light-on-surface-variant">Valid until</span>
                <input
                  type="text"
                  value={editUntil}
                  onChange={(e) => setEditUntil(e.target.value)}
                  className="rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface"
                />
              </label>
            </div>
            <div className="flex items-center gap-2 pt-1">
              {editing.status === 'live' ? (
                <button
                  type="button"
                  onClick={() => {
                    updateOfferStatus(editing.id, 'ended');
                    setEditing(null);
                  }}
                  className="px-4 py-2.5 rounded-md border border-light-outline-variant text-accent text-label-lg"
                >
                  End Offer
                </button>
              ) : (
                <button
                  type="button"
                  onClick={() => {
                    updateOfferStatus(editing.id, 'live');
                    setEditing(null);
                  }}
                  className="px-4 py-2.5 rounded-md border border-light-outline-variant text-light-primary dark:text-dark-primary text-label-lg"
                >
                  Make Live
                </button>
              )}
              <button
                type="submit"
                className="flex-1 py-2.5 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-lg"
              >
                Save Changes
              </button>
            </div>
          </form>
        </div>
      )}
    </ShellLayout>
  );
}
