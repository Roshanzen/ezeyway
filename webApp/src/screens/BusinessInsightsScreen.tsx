import React, { useState } from 'react';
import { useApp } from '../state/AppContext';
import { DESIGN_IMAGES } from '../data/seedData';
import { ShellLayout } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

const PHOTO_OPTIONS = [
  { label: 'Bakery', url: DESIGN_IMAGES.offerBakery },
  { label: 'Tea & Coffee', url: DESIGN_IMAGES.offerTea },
  { label: 'Groceries', url: DESIGN_IMAGES.offerGrocery },
  { label: 'Fashion', url: DESIGN_IMAGES.offerFashion },
  { label: 'Services', url: DESIGN_IMAGES.offerService },
];

export function BusinessInsightsScreen() {
  const {
    state,
    toggleStoreOpen,
    updateOfferStatus,
    publishOffer,
    setMerchantScannerOpen,
    navigate,
  } = useApp();

  const [composerOpen, setComposerOpen] = useState(false);
  const [title, setTitle] = useState('Evening Pastry & Chiya Combo');
  const [discount, setDiscount] = useState('30% OFF');
  const [durationHours, setDurationHours] = useState(4);
  const [stockLimit, setStockLimit] = useState('25');
  const [priceOriginal, setPriceOriginal] = useState('NPR 500');
  const [priceCurrent, setPriceCurrent] = useState('NPR 350');
  const [photoUrl, setPhotoUrl] = useState<string>(DESIGN_IMAGES.offerBakery);

  const biz = state.businessSettings;
  const storeOpen = biz.storeOpen ?? true;
  const activeOffers = state.offers.filter((o) => o.status === 'live').length;
  const qrClaimsToday = state.offers.reduce((sum, o) => sum + o.claimedCount, 0);
  const storeViews = state.offers.reduce((sum, o) => sum + (o.viewsCount ?? 180), 0);
  const myMarkets = state.markets.filter((m) => m.ownedByBusiness);
  const defaultMarketId = myMarkets[0]?.id ?? state.markets[0]?.id ?? 'mkt-himalayan';

  const handlePublish = (e: React.FormEvent) => {
    e.preventDefault();
    if (!title.trim()) return;
    publishOffer({
      marketId: defaultMarketId,
      template: 'flash',
      title,
      badgeLabel: discount,
      validUntil: `Ends in ${String(durationHours).padStart(2, '0')}:00:00`,
      description: `Limited ${durationHours}h flash deal (${stockLimit || '25'} passes). Scan counter QR to redeem.`,
      priceOriginal,
      priceCurrent,
      imageUrl: photoUrl,
      stockLimit: Number(stockLimit) || 25,
      countdownSeconds: durationHours * 3600,
    });
    setComposerOpen(false);
  };

  return (
    <ShellLayout activeTab="biz_insights">
      <div className="flex flex-col gap-5">
        {/* Executive Slate Merchant Banner + Active Store Status Toggle */}
        <section className="rounded-2xl bg-[#0F172A] text-white p-5 flex flex-wrap items-center justify-between gap-4 shadow-sm">
          <div className="flex items-center gap-3 min-w-0">
            <SmartImage
              src={biz.logoUrl || DESIGN_IMAGES.marketBakery}
              alt={biz.businessName}
              className="w-12 h-12 rounded-full object-cover border border-white/20 shrink-0"
            />
            <div className="min-w-0">
              <h1 className="font-headline text-xl font-bold truncate">{biz.businessName}</h1>
              <p className="text-xs text-slate-300 truncate">
                {biz.district ?? 'Kathmandu'} · {biz.category ?? 'Food & Bakery'}
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={toggleStoreOpen}
            className={`inline-flex items-center gap-2 px-3.5 py-2 rounded-full text-xs font-bold transition-colors ${
              storeOpen
                ? 'bg-emerald-900/80 text-emerald-200 border border-emerald-500/40'
                : 'bg-amber-900/80 text-amber-200 border border-amber-500/40'
            }`}
          >
            <span className={`w-2 h-2 rounded-full ${storeOpen ? 'bg-emerald-400' : 'bg-amber-400'}`} />
            <span>Storefront: {storeOpen ? 'Open' : 'Paused'}</span>
          </button>
        </section>

        {/* Today's Snapshot Row (3 compact tabular-nums metric cards) */}
        <section aria-label="Today's Snapshot" className="flex flex-col gap-2">
          <h2 className="text-xs font-bold uppercase tracking-wider text-[#64748B] dark:text-[#94A3B8]">
            Today&apos;s Snapshot
          </h2>
          <div className="grid grid-cols-3 gap-3">
            <div className="rounded-2xl bg-white dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] p-4 shadow-xs">
              <p className="text-xs text-[#64748B] dark:text-[#94A3B8]">Active Offers</p>
              <p className="font-headline text-2xl font-extrabold text-[#4F46E5] dark:text-[#818CF8] tabular-nums mt-1">
                {activeOffers}
              </p>
            </div>
            <div className="rounded-2xl bg-white dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] p-4 shadow-xs">
              <p className="text-xs text-[#64748B] dark:text-[#94A3B8]">QR Claims Today</p>
              <p className="font-headline text-2xl font-extrabold text-[#4F46E5] dark:text-[#818CF8] tabular-nums mt-1">
                {qrClaimsToday}
              </p>
            </div>
            <div className="rounded-2xl bg-white dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] p-4 shadow-xs">
              <p className="text-xs text-[#64748B] dark:text-[#94A3B8]">Store Views</p>
              <p className="font-headline text-2xl font-extrabold text-[#4F46E5] dark:text-[#818CF8] tabular-nums mt-1">
                {storeViews}
              </p>
            </div>
          </div>
        </section>

        {/* Primary Action Buttons */}
        <section className="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <button
            type="button"
            onClick={() => setComposerOpen(true)}
            className="w-full py-3.5 px-5 rounded-2xl bg-[#4F46E5] hover:bg-[#4338CA] text-white text-sm font-bold flex items-center justify-center gap-2 shadow-xs transition-colors"
          >
            <Icon name="add_circle" className="text-[20px]" />
            <span>+ Create New Flash Offer</span>
          </button>
          <button
            type="button"
            onClick={() => setMerchantScannerOpen(true)}
            className="w-full py-3.5 px-5 rounded-2xl bg-[#0F172A] hover:bg-[#1E293B] text-white text-sm font-bold flex items-center justify-center gap-2 shadow-xs transition-colors"
          >
            <Icon name="qr_code_scanner" className="text-[20px]" />
            <span>Scan Customer QR</span>
          </button>
        </section>

        {/* Live & Paused Offers with Pause / Resume Switches */}
        <section aria-label="Merchant live offers" className="flex flex-col gap-3">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold">Live &amp; Paused Offers</h2>
            <button
              type="button"
              onClick={() => navigate('biz_offers')}
              className="text-xs font-bold text-[#4F46E5] dark:text-[#818CF8]"
            >
              Manage All ({state.offers.length})
            </button>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
            {state.offers.map((offer) => {
              const isLive = offer.status === 'live';
              return (
                <article
                  key={offer.id}
                  className="rounded-2xl bg-white dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] p-3.5 flex items-center justify-between gap-3 shadow-xs"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <SmartImage
                      src={offer.imageUrl}
                      alt={offer.title}
                      className="w-14 h-14 rounded-xl object-cover shrink-0"
                    />
                    <div className="min-w-0">
                      <p className="text-sm font-bold truncate">{offer.title}</p>
                      <p className="text-xs text-[#64748B] dark:text-[#94A3B8] tabular-nums truncate">
                        {offer.qrCode} · {offer.badgeLabel} · {offer.claimedCount} claims
                      </p>
                      <button
                        type="button"
                        onClick={() => navigate('biz_qr_poster', { offerId: offer.id })}
                        className="text-[11px] font-bold text-[#4F46E5] dark:text-[#818CF8] mt-0.5"
                      >
                        Open QR Standee
                      </button>
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={() => updateOfferStatus(offer.id, isLive ? 'ended' : 'live')}
                    className={`px-3 py-1.5 rounded-full text-xs font-bold shrink-0 transition-colors ${
                      isLive
                        ? 'bg-emerald-50 dark:bg-emerald-950/60 text-emerald-700 dark:text-emerald-300 border border-emerald-200 dark:border-emerald-800'
                        : 'bg-[#F1F5F9] dark:bg-[#0F172A] text-[#64748B] border border-[#E2E8F0] dark:border-[#334155]'
                    }`}
                  >
                    {isLive ? 'Pause' : 'Resume'}
                  </button>
                </article>
              );
            })}
          </div>
        </section>
      </div>

      {/* Quick Offer Composer Modal */}
      {composerOpen && (
        <div
          className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4"
          onClick={() => setComposerOpen(false)}
        >
          <form
            onSubmit={handlePublish}
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-lg rounded-2xl bg-white dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] p-5 flex flex-col gap-3.5 shadow-xl"
          >
            <div className="flex items-center justify-between">
              <div>
                <h2 className="font-headline text-lg font-bold">Create New Flash Offer</h2>
                <p className="text-xs text-[#64748B] dark:text-[#94A3B8]">
                  Publishes immediately with an auto-generated QR #EZ- code
                </p>
              </div>
              <button
                type="button"
                onClick={() => setComposerOpen(false)}
                className="w-8 h-8 rounded-full bg-[#F8FAFC] dark:bg-[#0F172A] flex items-center justify-center"
              >
                <Icon name="close" className="text-[18px]" />
              </button>
            </div>

            <label className="flex flex-col gap-1">
              <span className="text-xs font-semibold">Offer Title</span>
              <input
                type="text"
                value={title}
                onChange={(e) => setTitle(e.target.value)}
                className="rounded-xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] px-3 py-2 text-sm"
              />
            </label>

            <div className="grid grid-cols-3 gap-2.5">
              <label className="flex flex-col gap-1">
                <span className="text-xs font-semibold">Discount %</span>
                <input
                  type="text"
                  value={discount}
                  onChange={(e) => setDiscount(e.target.value)}
                  className="rounded-xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] px-3 py-2 text-sm"
                />
              </label>
              <label className="flex flex-col gap-1">
                <span className="text-xs font-semibold">Duration (hrs)</span>
                <select
                  value={durationHours}
                  onChange={(e) => setDurationHours(Number(e.target.value))}
                  className="rounded-xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] px-3 py-2 text-sm"
                >
                  {[2, 4, 8, 24].map((h) => (
                    <option key={h} value={h}>{h} hours</option>
                  ))}
                </select>
              </label>
              <label className="flex flex-col gap-1">
                <span className="text-xs font-semibold">Stock Limit</span>
                <input
                  type="number"
                  value={stockLimit}
                  onChange={(e) => setStockLimit(e.target.value)}
                  className="rounded-xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] px-3 py-2 text-sm"
                />
              </label>
            </div>

            <div className="grid grid-cols-2 gap-2.5">
              <label className="flex flex-col gap-1">
                <span className="text-xs font-semibold">Original Price</span>
                <input
                  type="text"
                  value={priceOriginal}
                  onChange={(e) => setPriceOriginal(e.target.value)}
                  className="rounded-xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] px-3 py-2 text-sm"
                />
              </label>
              <label className="flex flex-col gap-1">
                <span className="text-xs font-semibold">Offer Price</span>
                <input
                  type="text"
                  value={priceCurrent}
                  onChange={(e) => setPriceCurrent(e.target.value)}
                  className="rounded-xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] px-3 py-2 text-sm"
                />
              </label>
            </div>

            <div className="flex flex-col gap-1.5">
              <span className="text-xs font-semibold">Photo</span>
              <div className="flex items-center gap-2 overflow-x-auto no-scrollbar">
                {PHOTO_OPTIONS.map((opt) => {
                  const active = photoUrl === opt.url;
                  return (
                    <button
                      key={opt.label}
                      type="button"
                      onClick={() => setPhotoUrl(opt.url)}
                      className={`shrink-0 flex flex-col items-center gap-1 p-1 rounded-xl border ${
                        active ? 'border-[#4F46E5] bg-[#E0E7FF]/40' : 'border-[#E2E8F0] dark:border-[#334155]'
                      }`}
                    >
                      <SmartImage src={opt.url} alt={opt.label} className="w-12 h-12 rounded-lg object-cover" />
                      <span className="text-[10px] font-semibold">{opt.label}</span>
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="rounded-xl bg-[#EFE9FE] dark:bg-dark-secondary-container px-3 py-2 flex items-center justify-between gap-2 text-xs">
              <span className="font-semibold text-[#5B1EE6] dark:text-[#A78BFA] flex items-center gap-1.5">
                <Icon name="my_location" className="text-[14px]" />
                <span>
                  Store GPS: {biz.wardArea || 'Thamel'}, {biz.city || biz.district || 'Kathmandu'} (3 km reach)
                </span>
              </span>
              <span className="font-mono text-[10px] text-[#5B1EE6] dark:text-[#E9D5FF]">
                {(biz.latitude ?? 27.7154).toFixed(4)}, {(biz.longitude ?? 85.3123).toFixed(4)}
              </span>
            </div>

            <button
              type="submit"
              className="w-full py-3 rounded-xl bg-[#5B1EE6] hover:bg-[#6D28D9] text-white text-sm font-bold"
            >
              Publish Offer &amp; Generate QR
            </button>
          </form>
        </div>
      )}
    </ShellLayout>
  );
}
