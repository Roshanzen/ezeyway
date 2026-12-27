import React, { useEffect, useMemo, useState } from 'react';
import { QRCodeSVG } from 'qrcode.react';
import { useApp } from '../state/AppContext';
import type { MarketCategory, Offer } from '../types';
import { ShellLayout } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

interface UserOfferFeedScreenProps {
  onOpenScanner: () => void;
}

const CATEGORY_OPTIONS: { id: 'All' | MarketCategory; label: string; icon: string }[] = [
  { id: 'All', label: 'All', icon: 'grid_view' },
  { id: 'Food & Bakery', label: 'Food & Bakery', icon: 'bakery_dining' },
  { id: 'Tea & Coffee', label: 'Tea & Coffee', icon: 'emoji_food_beverage' },
  { id: 'Groceries', label: 'Groceries', icon: 'local_grocery_store' },
  { id: 'Fashion', label: 'Fashion', icon: 'checkroom' },
  { id: 'Services', label: 'Services', icon: 'build' },
];

const AREAS = [
  { label: 'Kathmandu', radiusKm: 3 },
  { label: 'Thamel', radiusKm: 2 },
  { label: 'Lalitpur', radiusKm: 3 },
  { label: 'Kathmandu Valley', radiusKm: 5 },
];

function formatCountdown(totalSeconds: number): string {
  const safe = Math.max(60, totalSeconds);
  const h = Math.floor(safe / 3600);
  const m = Math.floor((safe % 3600) / 60);
  const s = safe % 60;
  return `Ends in ${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

export function UserOfferFeedScreen({ onOpenScanner }: UserOfferFeedScreenProps) {
  const {
    state,
    getMarket,
    toggleSave,
    openOfferDetail,
    claimOffer,
    navigate,
  } = useApp();

  const [category, setCategory] = useState<'All' | MarketCategory>('All');
  const [areaIdx, setAreaIdx] = useState(0);
  const [searchQuery, setSearchQuery] = useState('');
  const [elapsedSeconds, setElapsedSeconds] = useState(0);
  const [modalOfferId, setModalOfferId] = useState<string | null>(null);

  useEffect(() => {
    const id = window.setInterval(() => setElapsedSeconds((prev) => prev + 1), 1000);
    return () => window.clearInterval(id);
  }, []);

  const currentArea = AREAS[areaIdx] ?? AREAS[0];

  const allLiveOffers = useMemo(
    () => state.offers.filter((o) => o.status === 'live'),
    [state.offers],
  );

  const liveOffers = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return allLiveOffers.filter((offer) => {
      const market = getMarket(offer.marketId);
      const catMatch = category === 'All' || market?.category === category;
      const radiusMatch = (market?.distanceKm ?? 1) <= currentArea.radiusKm;
      const qMatch =
        !q ||
        offer.title.toLowerCase().includes(q) ||
        offer.description.toLowerCase().includes(q) ||
        offer.qrCode.toLowerCase().includes(q) ||
        offer.badgeLabel.toLowerCase().includes(q) ||
        (market?.name.toLowerCase().includes(q) ?? false) ||
        (market?.neighborhood.toLowerCase().includes(q) ?? false);
      return catMatch && radiusMatch && qMatch;
    });
  }, [allLiveOffers, category, currentArea.radiusKm, searchQuery, getMarket]);

  const modalOffer = useMemo(
    () => (modalOfferId ? state.offers.find((o) => o.id === modalOfferId) ?? null : null),
    [modalOfferId, state.offers],
  );

  return (
    <ShellLayout activeTab="user_feed" onOpenScanner={onOpenScanner}>
      {/* Row 2 Context & Search (Customer Mode Only) */}
      <section
        aria-label="Location and search"
        className="bg-white dark:bg-[#1E293B] border-b border-[#E2E8F0] dark:border-[#334155] px-4 sm:px-6 py-3"
      >
        <div className="flex flex-wrap items-center gap-2.5">
          <div className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-[#EDE9FE] dark:bg-[#312E81] border border-[#E2E8F0] dark:border-[#334155] shrink-0">
            <Icon name="location_on" className="text-[16px] text-[#6D28D9] dark:text-[#A78BFA]" />
            <select
              aria-label="Location and radius"
              value={areaIdx}
              onChange={(e) => setAreaIdx(Number(e.target.value))}
              className="bg-transparent text-xs font-bold text-[#0F172A] dark:text-white focus:outline-none cursor-pointer"
            >
              {AREAS.map((area, idx) => (
                <option key={area.label} value={idx} className="text-[#0F172A]">
                  {area.label} · Within {area.radiusKm} km
                </option>
              ))}
            </select>
          </div>

          <div className="relative flex-1 min-w-[200px]">
            <Icon
              name="search"
              className="absolute left-3.5 top-1/2 -translate-y-1/2 text-[18px] text-[#64748B] pointer-events-none"
            />
            <input
              type="search"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search local stores, food, or deals..."
              className="w-full rounded-full bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] pl-10 pr-9 py-2 text-sm text-[#0F172A] dark:text-white focus:border-[#6D28D9] focus:outline-none"
            />
            {searchQuery && (
              <button
                type="button"
                aria-label="Clear search"
                onClick={() => setSearchQuery('')}
                className="absolute right-3 top-1/2 -translate-y-1/2 text-[#64748B]"
              >
                <Icon name="close" className="text-[17px]" />
              </button>
            )}
          </div>
        </div>
      </section>

      <div className="px-4 sm:px-6 pt-4 flex flex-col gap-5">
        {/* Interactive Story / Offer Reels */}
        <section aria-label="Live flash reels" className="flex flex-col gap-2.5">
          <div className="flex items-center justify-between">
            <h2 className="text-sm font-bold text-[#0F172A] dark:text-white">Live Flash Reels</h2>
            <span className="text-xs font-semibold text-[#6D28D9] dark:text-[#A78BFA]">
              {allLiveOffers.length} active near {currentArea.label}
            </span>
          </div>
          <div className="flex items-center gap-3 overflow-x-auto no-scrollbar pb-1">
            {allLiveOffers.map((offer) => {
              const market = getMarket(offer.marketId);
              return (
                <button
                  key={`reel-${offer.id}`}
                  type="button"
                  onClick={() => setModalOfferId(offer.id)}
                  className="shrink-0 flex flex-col items-center gap-1.5 w-[76px] group"
                >
                  <div className="relative p-[2.5px] rounded-full bg-gradient-to-tr from-[#6D28D9] to-[#E11D48]">
                    <div className="p-0.5 rounded-full bg-white dark:bg-[#0F172A]">
                      <SmartImage
                        src={offer.imageUrl}
                        alt={offer.title}
                        className="w-14 h-14 rounded-full object-cover group-hover:scale-105 transition-transform"
                      />
                    </div>
                    <span className="absolute -bottom-1 left-1/2 -translate-x-1/2 px-1.5 py-0.5 rounded-full bg-[#E11D48] text-white text-[9px] font-extrabold whitespace-nowrap">
                      {offer.badgeLabel}
                    </span>
                  </div>
                  <span className="text-[11px] font-semibold truncate w-full text-center">
                    {market?.name.split(' ')[0] ?? 'Store'}
                  </span>
                </button>
              );
            })}
          </div>
        </section>

        {/* Horizontal Category Chips */}
        <section
          aria-label="Categories"
          className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-0.5"
        >
          {CATEGORY_OPTIONS.map((cat) => {
            const active = category === cat.id;
            return (
              <button
                key={cat.id}
                type="button"
                aria-pressed={active}
                onClick={() => setCategory(cat.id)}
                className={`shrink-0 inline-flex items-center gap-1.5 px-3.5 py-2 rounded-full text-xs border transition-colors whitespace-nowrap ${
                  active
                    ? 'bg-[#6D28D9] text-white border-[#6D28D9] font-bold shadow-xs'
                    : 'bg-white dark:bg-[#1E293B] border-[#E2E8F0] dark:border-[#334155] text-[#0F172A] dark:text-[#F8FAFC] hover:border-[#6D28D9]'
                }`}
              >
                <Icon
                  name={cat.icon}
                  className={`text-[15px] ${active ? 'text-white' : 'text-[#6D28D9] dark:text-[#A78BFA]'}`}
                />
                <span>{cat.label}</span>
              </button>
            );
          })}
        </section>

        {/* Editorial Offer Cards Grid */}
        {liveOffers.length === 0 ? (
          <div className="rounded-2xl bg-white dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] p-10 text-center flex flex-col items-center gap-2 shadow-xs">
            <Icon name="search_off" className="text-display-lg text-[#6D28D9]" />
            <h2 className="font-headline text-headline-sm font-bold">No offers within this filter</h2>
            <p className="text-body-md text-[#64748B] dark:text-[#94A3B8]">
              Try expanding your distance radius or resetting category filters.
            </p>
            <button
              type="button"
              onClick={() => {
                setCategory('All');
                setAreaIdx(3);
                setSearchQuery('');
              }}
              className="mt-2 px-4 py-2 rounded-xl bg-[#6D28D9] text-white text-xs font-bold"
            >
              Show All Deals
            </button>
          </div>
        ) : (
          <section
            aria-label="Hyper-local deals"
            className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-5 items-start"
          >
            {liveOffers.map((offer) => {
              const market = getMarket(offer.marketId);
              const timerText = formatCountdown((offer.countdownSeconds ?? 7200) - elapsedSeconds);
              return (
                <article
                  key={offer.id}
                  className="rounded-2xl bg-white dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] shadow-xs hover:shadow-md transition-shadow overflow-hidden flex flex-col"
                >
                  {/* Card Header: Avatar, Store Name, Verified, Distance & ETA, Save Bookmark */}
                  <header className="px-4 py-3 flex items-center justify-between gap-2">
                    <button
                      type="button"
                      onClick={() => setModalOfferId(offer.id)}
                      className="flex items-center gap-2.5 min-w-0 text-left"
                    >
                      <SmartImage
                        src={market?.avatarUrl ?? ''}
                        alt={market?.name ?? 'Store'}
                        className="w-10 h-10 rounded-full object-cover border border-[#E2E8F0] dark:border-[#334155] shrink-0"
                      />
                      <div className="min-w-0">
                        <div className="flex items-center gap-1">
                          <span className="text-sm font-bold truncate">
                            {market?.name ?? 'Local Store'}
                          </span>
                          {market?.verified !== false && (
                            <Icon name="verified" className="text-[15px] text-[#6D28D9] dark:text-[#A78BFA] shrink-0" />
                          )}
                        </div>
                        <p className="text-[11px] text-[#64748B] dark:text-[#94A3B8] tabular-nums truncate">
                          {market?.distanceKm ?? 0.4} km · {market?.etaMinutes ?? 10} min
                        </p>
                      </div>
                    </button>

                    <button
                      type="button"
                      aria-label={offer.savedByUser ? 'Unsave offer' : 'Save offer'}
                      onClick={() => toggleSave(offer.id)}
                      className={`w-9 h-9 rounded-full flex items-center justify-center bg-[#F8FAFC] dark:bg-[#0F172A] ${
                        offer.savedByUser ? 'text-[#6D28D9] dark:text-[#A78BFA]' : 'text-[#64748B]'
                      }`}
                    >
                      <Icon name="bookmark" filled={offer.savedByUser} className="text-[18px]" />
                    </button>
                  </header>

                  {/* Media Banner: Rich Product Visual + Discount Badge + Live Countdown Timer */}
                  <div className="px-3.5">
                    <div
                      onClick={() => setModalOfferId(offer.id)}
                      className="relative h-44 w-full rounded-xl overflow-hidden cursor-pointer group"
                    >
                      <SmartImage
                        src={offer.imageUrl}
                        alt={offer.title}
                        className="w-full h-full object-cover group-hover:scale-[1.03] transition-transform duration-200"
                      />
                      <div className="absolute inset-0 bg-gradient-to-t from-black/55 via-transparent to-black/10" />

                      <span className="absolute top-2.5 left-2.5 px-2.5 py-1 rounded-full bg-[#E11D48] text-white text-[11px] font-extrabold">
                        {offer.badgeLabel}
                      </span>

                      <div className="absolute bottom-2.5 left-2.5 inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-[#0F172A]/85 backdrop-blur-xs border border-white/20 text-white text-[11px] font-bold tabular-nums">
                        <Icon name="timer" className="text-[14px] text-amber-400" />
                        <span>{timerText}</span>
                      </div>
                    </div>
                  </div>

                  {/* Card Footer: Title, NPR Price (crossed out -> deal), Claim Offer / Get QR */}
                  <footer className="p-4 flex flex-col gap-3 flex-1">
                    <button
                      type="button"
                      onClick={() => setModalOfferId(offer.id)}
                      className="text-left font-headline text-[17px] leading-snug font-bold hover:text-[#6D28D9] dark:hover:text-[#A78BFA] line-clamp-2"
                    >
                      {offer.title}
                    </button>

                    <div className="mt-auto flex items-center justify-between gap-2">
                      <div className="flex flex-col">
                        <div className="flex items-baseline gap-1.5">
                          {offer.priceOriginal && (
                            <span className="text-xs text-[#64748B] line-through tabular-nums">
                              {offer.priceOriginal}
                            </span>
                          )}
                          <span className="text-[17px] font-extrabold text-[#6D28D9] dark:text-[#A78BFA] tabular-nums">
                            {offer.priceCurrent ?? offer.badgeLabel}
                          </span>
                        </div>
                        <span className="text-[11px] text-[#64748B] dark:text-[#94A3B8] tabular-nums">
                          {offer.reviewCount === 0
                            ? `New Offer · ${offer.qrCode}`
                            : `★ ${offer.rating.toFixed(1)} (${offer.reviewCount}) · ${offer.qrCode}`}
                        </span>
                      </div>

                      <button
                        type="button"
                        onClick={() => {
                          claimOffer(offer.id);
                          setModalOfferId(offer.id);
                        }}
                        className="inline-flex items-center gap-1.5 px-3.5 py-2.5 rounded-xl bg-[#6D28D9] hover:bg-[#7C3AED] text-white text-xs font-bold whitespace-nowrap transition-colors"
                      >
                        <Icon name="qr_code_2" className="text-[16px]" />
                        <span>Claim Offer / Get QR</span>
                      </button>
                    </div>
                  </footer>
                </article>
              );
            })}
          </section>
        )}
      </div>

      {modalOffer && (
        <VoucherDetailModal
          offer={modalOffer}
          marketName={getMarket(modalOffer.marketId)?.name ?? 'Local Store'}
          onClose={() => setModalOfferId(null)}
          onOpenDetails={() => {
            const id = modalOffer.id;
            setModalOfferId(null);
            openOfferDetail(id);
          }}
          onScanReview={() => {
            const id = modalOffer.id;
            setModalOfferId(null);
            navigate('qr_review', { offerId: id });
          }}
        />
      )}
    </ShellLayout>
  );
}

function VoucherDetailModal({
  offer,
  marketName,
  onClose,
  onOpenDetails,
  onScanReview,
}: {
  offer: Offer;
  marketName: string;
  onClose: () => void;
  onOpenDetails: () => void;
  onScanReview: () => void;
}) {
  return (
    <div
      className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label={offer.title}
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-md rounded-2xl bg-white dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] shadow-xl overflow-hidden animate-surface-enter"
      >
        <div className="relative h-44 w-full">
          <SmartImage src={offer.imageUrl} alt={offer.title} className="w-full h-full object-cover" />
          <div className="absolute inset-0 bg-gradient-to-t from-black/70 via-black/15 to-transparent" />
          <button
            type="button"
            aria-label="Close"
            onClick={onClose}
            className="absolute top-3 right-3 w-9 h-9 rounded-full bg-black/55 text-white flex items-center justify-center"
          >
            <Icon name="close" className="text-title-md" />
          </button>
          <div className="absolute bottom-3 left-4 right-4 text-white flex items-end justify-between gap-2">
            <div>
              <p className="text-xs text-white/85">{marketName}</p>
              <h2 className="font-headline text-lg font-bold">{offer.title}</h2>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-[#E11D48] text-xs font-extrabold shrink-0">
              {offer.badgeLabel}
            </span>
          </div>
        </div>

        <div className="p-5 flex flex-col gap-4">
          <div className="rounded-2xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] p-4 flex items-center gap-4">
            <div className="p-2 rounded-xl bg-white border border-[#E2E8F0] shrink-0">
              <QRCodeSVG value={`https://ezeyway.app/r/${offer.qrSlug}`} size={96} />
            </div>
            <div className="min-w-0 flex flex-col gap-1">
              <span className="text-xs text-[#64748B] dark:text-[#94A3B8]">Counter QR Voucher</span>
              <span className="font-mono text-base font-extrabold text-[#6D28D9] dark:text-[#A78BFA]">
                {offer.qrCode}
              </span>
              <span className="text-xs text-[#64748B] dark:text-[#94A3B8]">
                {offer.priceCurrent ?? offer.badgeLabel} · Show at counter to redeem
              </span>
            </div>
          </div>

          <div className="grid grid-cols-2 gap-2.5">
            <button
              type="button"
              onClick={onOpenDetails}
              className="py-2.5 px-3 rounded-xl border border-[#E2E8F0] dark:border-[#334155] text-xs font-bold"
            >
              Offer Details
            </button>
            <button
              type="button"
              onClick={onScanReview}
              className="py-2.5 px-3 rounded-xl bg-[#6D28D9] hover:bg-[#7C3AED] text-white text-xs font-bold"
            >
              Scan &amp; Review
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
