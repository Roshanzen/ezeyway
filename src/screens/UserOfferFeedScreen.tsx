import React, { useMemo, useState } from 'react';
import { useApp } from '../state/AppContext';
import type { MarketCategory, Offer } from '../types';
import { ShellLayout } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

interface UserOfferFeedScreenProps {
  onOpenScanner: () => void;
}

const CATEGORIES: ('All Markets' | MarketCategory)[] = [
  'All Markets',
  'Bakery & Cafe',
  'Tea & Matcha',
  'Organic Grocer',
];

function badgeClass(tone: Offer['badgeTone']) {
  if (tone === 'accent') return 'bg-accent text-on-accent';
  if (tone === 'tertiary') {
    return 'bg-light-tertiary-container dark:bg-dark-tertiary-container text-light-on-tertiary-container dark:text-dark-on-tertiary-container';
  }
  return 'bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container';
}

export function UserOfferFeedScreen({ onOpenScanner }: UserOfferFeedScreenProps) {
  const {
    state,
    getMarket,
    toggleLike,
    toggleSave,
    addComment,
    openOfferDetail,
    navigate,
  } = useApp();

  const [category, setCategory] = useState<'All Markets' | MarketCategory>('All Markets');
  const [mapExpanded, setMapExpanded] = useState(false);
  const [selectedPinMarketId, setSelectedPinMarketId] = useState<string | null>(null);
  const [openCommentsOfferId, setOpenCommentsOfferId] = useState<string | null>(null);
  const [commentDraft, setCommentDraft] = useState('');

  const liveOffers = useMemo(() => {
    return state.offers.filter((offer) => {
      if (offer.status !== 'live') return false;
      if (selectedPinMarketId && offer.marketId !== selectedPinMarketId) return false;
      if (category === 'All Markets') return true;
      const market = getMarket(offer.marketId);
      return market?.category === category;
    });
  }, [state.offers, category, selectedPinMarketId, getMarket]);

  const totalLiveOffers = useMemo(
    () => state.offers.filter((o) => o.status === 'live').length,
    [state.offers],
  );

  const handleCommentSubmit = (offerId: string, e: React.FormEvent) => {
    e.preventDefault();
    if (!commentDraft.trim()) return;
    addComment(offerId, commentDraft);
    setCommentDraft('');
  };

  return (
    <ShellLayout activeTab="user_feed" onOpenScanner={onOpenScanner}>
      <div className="flex flex-col gap-4 md:gap-6">
        {/* Map-and-Feed Hybrid Discovery Strip */}
        <section
          aria-label="Nearby markets map"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-3 md:p-4 flex flex-col gap-3"
        >
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 min-w-0">
              <Icon
                name="location_on"
                className="text-title-md text-light-primary dark:text-dark-primary shrink-0"
              />
              <div className="min-w-0">
                <h1 className="text-title-md text-light-on-surface dark:text-dark-on-surface truncate">
                  Downtown Market District
                </h1>
                <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
                  {state.markets.length} live markets • {totalLiveOffers} offers within 1.2 km
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={() => setMapExpanded((v) => !v)}
              className={`px-3 py-1.5 rounded-full text-label-sm whitespace-nowrap shrink-0 transition-colors duration-120 ${
                mapExpanded
                  ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary'
                  : 'bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container'
              }`}
            >
              {mapExpanded ? 'Hide Map' : 'Map View'}
            </button>
          </div>

          {/* Interactive Neighborhood Map Preview */}
          <div
            className={`relative w-full rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant overflow-hidden transition-all duration-200 ${
              mapExpanded ? 'h-56' : 'h-24'
            }`}
          >
            {/* Subtle street grid lines */}
            <svg
              aria-hidden="true"
              className="absolute inset-0 w-full h-full opacity-40 text-light-outline-variant dark:text-dark-outline-variant"
              viewBox="0 0 400 200"
              preserveAspectRatio="none"
            >
              <path d="M0 55 H400 M0 120 H400 M0 165 H400 M85 0 V200 M205 0 V200 M310 0 V200" stroke="currentColor" strokeWidth="1.5" fill="none" />
              <path d="M40 0 Q160 80 380 185" stroke="currentColor" strokeWidth="3" strokeDasharray="6 4" fill="none" />
            </svg>

            {mapExpanded ? (
              state.markets.map((market) => {
                const selected = selectedPinMarketId === market.id;
                const dotColor =
                  market.highlightColor === 'accent'
                    ? 'bg-accent'
                    : market.highlightColor === 'tertiary'
                    ? 'bg-light-tertiary dark:bg-dark-tertiary'
                    : 'bg-light-primary dark:bg-dark-primary';
                return (
                  <button
                    key={market.id}
                    type="button"
                    style={{ left: `${market.mapX}%`, top: `${market.mapY}%` }}
                    onClick={() =>
                      setSelectedPinMarketId(selected ? null : market.id)
                    }
                    className={`absolute -translate-x-1/2 -translate-y-1/2 inline-flex items-center gap-1.5 rounded-full px-3 py-1.5 border text-label-sm shadow-sm whitespace-nowrap transition-transform duration-120 hover:scale-105 ${
                      selected
                        ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary border-light-primary z-10'
                        : 'bg-light-surface-container-lowest dark:bg-dark-surface-container-low text-light-on-surface dark:text-dark-on-surface border-light-outline-variant dark:border-dark-outline-variant'
                    }`}
                  >
                    <span className={`w-2.5 h-2.5 rounded-full shrink-0 ${selected ? 'bg-white' : dotColor}`} />
                    <span>{market.highlightDeal}</span>
                  </button>
                );
              })
            ) : (
              <div className="relative z-10 h-full flex items-center justify-between gap-2 px-3 md:px-5 overflow-x-auto no-scrollbar">
                {state.markets.map((market) => {
                  const selected = selectedPinMarketId === market.id;
                  const dotColor =
                    market.highlightColor === 'accent'
                      ? 'bg-accent'
                      : market.highlightColor === 'tertiary'
                      ? 'bg-light-tertiary dark:bg-dark-tertiary'
                      : 'bg-light-primary dark:bg-dark-primary';
                  return (
                    <button
                      key={market.id}
                      type="button"
                      onClick={() => setSelectedPinMarketId(selected ? null : market.id)}
                      className={`shrink-0 inline-flex items-center gap-2 rounded-full px-3 py-1.5 border text-label-sm whitespace-nowrap transition-colors duration-120 ${
                        selected
                          ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary border-light-primary'
                          : 'bg-light-surface-container-lowest dark:bg-dark-surface-container-low text-light-on-surface dark:text-dark-on-surface border-light-outline-variant dark:border-dark-outline-variant hover:border-light-primary'
                      }`}
                    >
                      <span className={`w-2.5 h-2.5 rounded-full shrink-0 ${selected ? 'bg-white' : dotColor}`} />
                      <span>{market.highlightDeal}</span>
                    </button>
                  );
                })}
              </div>
            )}
          </div>

          {/* Category Filter Chips */}
          <div
            className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-0.5"
            role="group"
            aria-label="Filter offers by category"
          >
            {CATEGORIES.map((cat) => {
              const active = category === cat && !selectedPinMarketId;
              return (
                <button
                  key={cat}
                  type="button"
                  aria-pressed={active}
                  onClick={() => {
                    setCategory(cat);
                    setSelectedPinMarketId(null);
                  }}
                  className={`shrink-0 inline-flex items-center px-3 py-1.5 rounded-full text-label-sm whitespace-nowrap transition-colors duration-120 ${
                    active
                      ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary'
                      : 'bg-light-surface-container-lowest dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant hover:bg-light-surface-container-low dark:hover:bg-dark-surface-container-high'
                  }`}
                >
                  {cat}
                </button>
              );
            })}
            {selectedPinMarketId && (
              <button
                type="button"
                onClick={() => setSelectedPinMarketId(null)}
                className="shrink-0 inline-flex items-center gap-1 px-3 py-1.5 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm whitespace-nowrap"
              >
                <span>Clear market filter</span>
                <Icon name="close" className="text-label-lg" />
              </button>
            )}
          </div>
        </section>

        {/* Social Offer Feed Cards */}
        {liveOffers.length === 0 ? (
          <div className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-8 text-center flex flex-col items-center gap-2">
            <Icon name="storefront" className="text-display-lg text-light-outline" />
            <h2 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface">
              No live offers here yet
            </h2>
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Try another category filter or clear your selected market.
            </p>
            <button
              type="button"
              onClick={() => {
                setCategory('All Markets');
                setSelectedPinMarketId(null);
              }}
              className="mt-2 px-4 py-2 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-sm"
            >
              Show all offers
            </button>
          </div>
        ) : (
          <section
            aria-label="Local market offers"
            className="grid grid-cols-1 md:grid-cols-2 gap-4 items-start"
          >
            {liveOffers.map((offer) => {
              const market = getMarket(offer.marketId);
              const commentsOpen = openCommentsOfferId === offer.id;
              return (
                <article
                  key={offer.id}
                  className="w-full rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-3"
                >
                  <header className="flex items-center justify-between gap-2">
                    <button
                      type="button"
                      onClick={() => openOfferDetail(offer.id)}
                      className="flex items-center gap-3 min-w-0 text-left"
                    >
                      <SmartImage
                        src={market?.avatarUrl ?? ''}
                        alt={`${market?.name ?? 'Market'} logo`}
                        className="w-10 h-10 rounded-full object-cover border border-light-outline-variant dark:border-dark-outline-variant shrink-0"
                      />
                      <div className="min-w-0">
                        <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface truncate">
                          {market?.name ?? 'Local Market'}
                        </h2>
                        <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums truncate">
                          {offer.scheduleLabel}
                        </p>
                      </div>
                    </button>
                    <span
                      className={`px-2.5 py-1 rounded-full text-label-sm tabular-nums whitespace-nowrap shrink-0 ${badgeClass(
                        offer.badgeTone,
                      )}`}
                    >
                      {offer.badgeLabel}
                    </span>
                  </header>

                  <button
                    type="button"
                    onClick={() => openOfferDetail(offer.id)}
                    className="w-full overflow-hidden rounded-lg group text-left focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-light-primary"
                  >
                    <SmartImage
                      src={offer.imageUrl}
                      alt={offer.title}
                      className="w-full h-48 object-cover rounded-lg group-hover:scale-[1.02] transition-transform duration-200"
                    />
                  </button>

                  <div className="flex flex-col gap-1">
                    <div className="flex items-start justify-between gap-2">
                      <button
                        type="button"
                        onClick={() => openOfferDetail(offer.id)}
                        className="text-left font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface text-balance hover:text-light-primary dark:hover:text-dark-primary transition-colors"
                      >
                        {offer.title}
                      </button>
                      <button
                        type="button"
                        aria-label={offer.savedByUser ? 'Unsave offer' : 'Save offer'}
                        onClick={() => toggleSave(offer.id)}
                        className="p-1 text-light-on-surface-variant dark:text-dark-on-surface-variant hover:text-light-primary dark:hover:text-dark-primary shrink-0"
                      >
                        <Icon
                          name="bookmark"
                          filled={offer.savedByUser}
                          className={`text-title-md ${
                            offer.savedByUser ? 'text-light-primary dark:text-dark-primary' : ''
                          }`}
                        />
                      </button>
                    </div>
                    <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant text-pretty">
                      {offer.description}
                    </p>
                    <div className="flex items-center gap-2 pt-1">
                      <Icon name="star" filled className="text-label-lg text-warning" />
                      <span className="text-label-sm text-light-on-surface dark:text-dark-on-surface tabular-nums">
                        {offer.rating.toFixed(1)} ({offer.reviewCount} QR reviews)
                      </span>
                      <span className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums ml-auto">
                        {offer.qrCode}
                      </span>
                    </div>
                  </div>

                  <footer className="pt-3 border-t border-light-outline-variant dark:border-dark-outline-variant flex items-center justify-between gap-2">
                    <div className="flex items-center gap-4">
                      <button
                        type="button"
                        onClick={() => toggleLike(offer.id)}
                        className={`inline-flex items-center gap-1 text-label-sm transition-colors duration-120 ${
                          offer.likedByUser
                            ? 'text-accent'
                            : 'text-light-on-surface-variant dark:text-dark-on-surface-variant hover:text-accent'
                        }`}
                      >
                        <Icon name="favorite" filled={offer.likedByUser} className="text-title-md" />
                        <span className="tabular-nums">{offer.likes}</span>
                      </button>
                      <button
                        type="button"
                        onClick={() =>
                          setOpenCommentsOfferId(commentsOpen ? null : offer.id)
                        }
                        className={`inline-flex items-center gap-1 text-label-sm transition-colors duration-120 ${
                          commentsOpen
                            ? 'text-light-primary dark:text-dark-primary'
                            : 'text-light-on-surface-variant dark:text-dark-on-surface-variant hover:text-light-on-surface dark:hover:text-dark-on-surface'
                        }`}
                      >
                        <Icon name="chat_bubble" filled={commentsOpen} className="text-title-md" />
                        <span className="tabular-nums">{offer.comments.length}</span>
                      </button>
                    </div>
                    <button
                      type="button"
                      onClick={() => navigate('qr_review', { offerId: offer.id })}
                      className="inline-flex items-center justify-center gap-1.5 px-3 py-2 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-sm whitespace-nowrap hover:bg-light-primary-container transition-colors duration-120"
                    >
                      <Icon name="qr_code_2" className="text-title-md" />
                      <span>Review via QR</span>
                    </button>
                  </footer>

                  {/* Expandable Comments Drawer */}
                  {commentsOpen && (
                    <div className="pt-3 border-t border-light-outline-variant/60 dark:border-dark-outline-variant/60 flex flex-col gap-2.5">
                      {offer.comments.length === 0 ? (
                        <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                          No comments yet. Be the first to share a pickup tip.
                        </p>
                      ) : (
                        <ul className="flex flex-col gap-2">
                          {offer.comments.map((c) => (
                            <li
                              key={c.id}
                              className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container px-3 py-2 text-body-md"
                            >
                              <div className="flex items-center justify-between gap-2">
                                <span className="text-label-sm font-semibold text-light-on-surface dark:text-dark-on-surface">
                                  {c.author}
                                </span>
                                <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                                  {c.createdAt}
                                </span>
                              </div>
                              <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant">
                                {c.text}
                              </p>
                            </li>
                          ))}
                        </ul>
                      )}
                      <form
                        onSubmit={(e) => handleCommentSubmit(offer.id, e)}
                        className="flex items-center gap-2"
                      >
                        <input
                          type="text"
                          value={commentDraft}
                          onChange={(e) => setCommentDraft(e.target.value)}
                          placeholder="Add a quick note..."
                          className="flex-1 min-w-0 rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface focus:border-light-primary focus:ring-0"
                        />
                        <button
                          type="submit"
                          className="px-3 py-2 rounded-md bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm whitespace-nowrap"
                        >
                          Post
                        </button>
                      </form>
                    </div>
                  )}
                </article>
              );
            })}
          </section>
        )}
      </div>
    </ShellLayout>
  );
}
