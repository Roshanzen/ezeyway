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
  const {
    state,
    getMarket,
    navigate,
    openOfferDetail,
    updateOffer,
    updateOfferStatus,
    bulkUpdateOfferStatus,
  } = useApp();

  const [statusFilter, setStatusFilter] = useState<'all' | OfferStatus>('all');
  const [selectedIds, setSelectedIds] = useState<string[]>([]);
  const [editing, setEditing] = useState<Offer | null>(null);
  const [editTitle, setEditTitle] = useState('');
  const [editBadge, setEditBadge] = useState('');
  const [editUntil, setEditUntil] = useState('');

  const myMarketIds = useMemo(
    () => new Set(state.markets.filter((m) => m.ownedByBusiness).map((m) => m.id)),
    [state.markets],
  );

  const bizOffers = useMemo(() => {
    const owned = state.offers.filter((o) => myMarketIds.has(o.marketId));
    return owned.length > 0 ? owned : state.offers;
  }, [state.offers, myMarketIds]);

  const counts = useMemo(
    () => ({
      all: bizOffers.length,
      live: bizOffers.filter((o) => o.status === 'live').length,
      scheduled: bizOffers.filter((o) => o.status === 'scheduled').length,
      ended: bizOffers.filter((o) => o.status === 'ended').length,
    }),
    [bizOffers],
  );

  const visible = useMemo(
    () => (statusFilter === 'all' ? bizOffers : bizOffers.filter((o) => o.status === statusFilter)),
    [bizOffers, statusFilter],
  );

  const allSelected = visible.length > 0 && visible.every((o) => selectedIds.includes(o.id));

  const toggleSelectAll = () => {
    if (allSelected) {
      setSelectedIds([]);
    } else {
      setSelectedIds(visible.map((o) => o.id));
    }
  };

  const toggleRow = (id: string) => {
    setSelectedIds((prev) => (prev.includes(id) ? prev.filter((x) => x !== id) : [...prev, id]));
  };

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
      <div className="flex flex-col gap-4 md:gap-5">
        {/* Page Header + Filter Chips */}
        <section className="flex flex-col gap-3">
          <div className="flex items-center justify-between gap-2">
            <div>
              <h1 className="font-headline text-headline-md text-light-on-surface dark:text-dark-on-surface">
                Manage Offers
              </h1>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
                {bizOffers.length} offers across {myMarketIds.size} storefronts
              </p>
            </div>
            <button
              type="button"
              onClick={() => navigate('biz_studio')}
              className="inline-flex items-center justify-center gap-1.5 px-4 py-2.5 rounded-xl bg-[#6A0DAD] hover:bg-[#7C3AED] text-white text-label-sm font-bold whitespace-nowrap transition-colors"
            >
              <Icon name="add" className="text-title-md" />
              <span>Create Offer</span>
            </button>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-2">
            <div
              className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-0.5"
              role="group"
              aria-label="Filter business offers"
            >
              {(['all', 'live', 'scheduled', 'ended'] as const).map((status) => {
                const active = statusFilter === status;
                const label =
                  status === 'all'
                    ? `All (${counts.all})`
                    : status === 'live'
                    ? `Live (${counts.live})`
                    : status === 'scheduled'
                    ? `Scheduled (${counts.scheduled})`
                    : `Paused / Ended (${counts.ended})`;
                return (
                  <button
                    key={status}
                    type="button"
                    aria-pressed={active}
                    onClick={() => {
                      setStatusFilter(status);
                      setSelectedIds([]);
                    }}
                    className={`shrink-0 inline-flex items-center px-3.5 py-1.5 rounded-full text-label-sm whitespace-nowrap border transition-colors ${
                      active
                        ? 'bg-[#6A0DAD] text-white border-[#6A0DAD] font-bold'
                        : 'bg-white dark:bg-dark-surface-container-low border-[#E5E7EB] dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant'
                    }`}
                  >
                    {label}
                  </button>
                );
              })}
            </div>

            {selectedIds.length > 0 && (
              <div className="flex items-center gap-2 px-3 py-1.5 rounded-xl bg-[#F3E8FF] dark:bg-dark-secondary-container border border-[#E9D5FF] dark:border-dark-outline-variant">
                <span className="text-label-sm font-bold text-[#6A0DAD] dark:text-dark-on-secondary-container">
                  {selectedIds.length} selected
                </span>
                <button
                  type="button"
                  onClick={() => {
                    bulkUpdateOfferStatus(selectedIds, 'live');
                    setSelectedIds([]);
                  }}
                  className="px-2.5 py-1 rounded-lg bg-[#6A0DAD] text-white text-label-sm font-bold"
                >
                  Activate
                </button>
                <button
                  type="button"
                  onClick={() => {
                    bulkUpdateOfferStatus(selectedIds, 'ended');
                    setSelectedIds([]);
                  }}
                  className="px-2.5 py-1 rounded-lg bg-white dark:bg-dark-surface-container border border-[#E5E7EB] dark:border-dark-outline-variant text-label-sm font-semibold"
                >
                  Pause
                </button>
              </div>
            )}
          </div>
        </section>

        {/* Bulk Offer Management Table */}
        {visible.length === 0 ? (
          <div className="rounded-2xl bg-white dark:bg-dark-surface-container-low border border-[#E5E7EB] dark:border-dark-outline-variant p-8 text-center">
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant">
              No offers match this filter yet.
            </p>
          </div>
        ) : (
          <div className="rounded-2xl bg-white dark:bg-dark-surface-container-low border border-[#E5E7EB] dark:border-dark-outline-variant shadow-xs overflow-hidden">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-[#E5E7EB] dark:border-dark-outline-variant bg-[#F6F7FB] dark:bg-dark-surface-container text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                    <th className="py-3 pl-4 pr-2 w-10">
                      <input
                        type="checkbox"
                        aria-label="Select all offers"
                        checked={allSelected}
                        onChange={toggleSelectAll}
                        className="rounded border-[#E5E7EB] accent-[#6A0DAD]"
                      />
                    </th>
                    <th className="py-3 px-3">Offer</th>
                    <th className="py-3 px-3">QR Code</th>
                    <th className="py-3 px-3">Redemptions</th>
                    <th className="py-3 px-3">Status</th>
                    <th className="py-3 pl-3 pr-4 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#E5E7EB] dark:divide-dark-outline-variant">
                  {visible.map((offer) => {
                    const meta = templateMeta(offer.template);
                    const market = getMarket(offer.marketId);
                    const checked = selectedIds.includes(offer.id);
                    const isLive = offer.status === 'live';

                    return (
                      <tr
                        key={offer.id}
                        className="hover:bg-[#F6F7FB]/70 dark:hover:bg-dark-surface-container/60 transition-colors"
                      >
                        <td className="py-3.5 pl-4 pr-2">
                          <input
                            type="checkbox"
                            aria-label={`Select ${offer.title}`}
                            checked={checked}
                            onChange={() => toggleRow(offer.id)}
                            className="rounded border-[#E5E7EB] accent-[#6A0DAD]"
                          />
                        </td>
                        <td className="py-3.5 px-3">
                          <div className="flex items-center gap-2.5 min-w-[200px]">
                            <div
                              className={`w-9 h-9 rounded-lg bg-[#F6F7FB] dark:bg-dark-surface-container flex items-center justify-center shrink-0 ${meta.color}`}
                            >
                              <Icon name={meta.icon} className="text-[18px]" />
                            </div>
                            <div className="min-w-0">
                              <button
                                type="button"
                                onClick={() => openOfferDetail(offer.id)}
                                className="text-left text-label-lg font-bold hover:text-[#6A0DAD] truncate block"
                              >
                                {offer.title}
                              </button>
                              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant truncate">
                                {market?.name ?? 'Market'} · {offer.badgeLabel} · Ends {offer.validUntil}
                              </p>
                            </div>
                          </div>
                        </td>
                        <td className="py-3.5 px-3 whitespace-nowrap">
                          <span className="inline-flex items-center gap-1 px-2 py-1 rounded-lg bg-[#F3E8FF] dark:bg-dark-secondary-container text-[#6A0DAD] dark:text-dark-on-secondary-container font-mono text-label-sm font-bold">
                            {offer.qrCode}
                          </span>
                        </td>
                        <td className="py-3.5 px-3 whitespace-nowrap text-label-sm tabular-nums">
                          <span className="font-bold text-light-on-surface dark:text-dark-on-surface">
                            {offer.claimedCount} claimed
                          </span>
                          <span className="block text-light-on-surface-variant dark:text-dark-on-surface-variant">
                            {offer.scansToday} scans · {offer.reviewCount} reviews
                          </span>
                        </td>
                        <td className="py-3.5 px-3 whitespace-nowrap">
                          <button
                            type="button"
                            onClick={() => updateOfferStatus(offer.id, isLive ? 'ended' : 'live')}
                            className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-label-sm font-bold ${
                              isLive
                                ? 'bg-emerald-50 dark:bg-emerald-950/60 text-emerald-700 dark:text-emerald-300'
                                : 'bg-light-surface-container dark:bg-dark-surface-container text-light-on-surface-variant'
                            }`}
                          >
                            <span
                              className={`w-1.5 h-1.5 rounded-full ${
                                isLive ? 'bg-emerald-500' : 'bg-gray-400'
                              }`}
                            />
                            <span>{isLive ? 'Active' : offer.status === 'scheduled' ? 'Scheduled' : 'Paused'}</span>
                          </button>
                        </td>
                        <td className="py-3.5 pl-3 pr-4 whitespace-nowrap text-right">
                          <div className="inline-flex items-center gap-1.5">
                            <button
                              type="button"
                              onClick={() => navigate('biz_qr_poster', { offerId: offer.id })}
                              className="px-2.5 py-1.5 rounded-lg bg-[#F6F7FB] dark:bg-dark-surface-container border border-[#E5E7EB] dark:border-dark-outline-variant text-label-sm font-semibold hover:border-[#6A0DAD]"
                            >
                              QR Standee
                            </button>
                            <button
                              type="button"
                              onClick={() => openEditor(offer)}
                              className="px-2.5 py-1.5 rounded-lg bg-[#F3E8FF] dark:bg-dark-secondary-container text-[#6A0DAD] dark:text-dark-on-secondary-container text-label-sm font-bold"
                            >
                              Edit
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </div>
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
            className="w-full max-w-md rounded-t-2xl md:rounded-2xl bg-white dark:bg-dark-surface-container-low border border-[#E5E7EB] dark:border-dark-outline-variant p-5 flex flex-col gap-4"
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
                className="rounded-xl bg-[#F6F7FB] dark:bg-dark-surface-container border border-[#E5E7EB] dark:border-dark-outline-variant px-3 py-2 text-body-md"
              />
            </label>
            <div className="grid grid-cols-2 gap-3">
              <label className="flex flex-col gap-1">
                <span className="text-label-sm text-light-on-surface-variant">Badge</span>
                <input
                  type="text"
                  value={editBadge}
                  onChange={(e) => setEditBadge(e.target.value)}
                  className="rounded-xl bg-[#F6F7FB] dark:bg-dark-surface-container border border-[#E5E7EB] dark:border-dark-outline-variant px-3 py-2 text-body-md"
                />
              </label>
              <label className="flex flex-col gap-1">
                <span className="text-label-sm text-light-on-surface-variant">Valid until</span>
                <input
                  type="text"
                  value={editUntil}
                  onChange={(e) => setEditUntil(e.target.value)}
                  className="rounded-xl bg-[#F6F7FB] dark:bg-dark-surface-container border border-[#E5E7EB] dark:border-dark-outline-variant px-3 py-2 text-body-md"
                />
              </label>
            </div>
            <div className="flex items-center gap-2 pt-1">
              <button
                type="button"
                onClick={() => {
                  updateOfferStatus(editing.id, editing.status === 'live' ? 'ended' : 'live');
                  setEditing(null);
                }}
                className="px-4 py-2.5 rounded-xl border border-[#E5E7EB] dark:border-dark-outline-variant text-label-lg font-semibold"
              >
                {editing.status === 'live' ? 'Pause Offer' : 'Make Live'}
              </button>
              <button
                type="submit"
                className="flex-1 py-2.5 rounded-xl bg-[#6A0DAD] text-white text-label-lg font-bold"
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
