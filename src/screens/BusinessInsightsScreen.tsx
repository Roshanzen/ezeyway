import React from 'react';
import { useApp } from '../state/AppContext';
import { ShellLayout } from '../components/AppShell';
import { Icon } from '../components/Icon';

export function BusinessInsightsScreen() {
  const { state, navigate } = useApp();

  const totalScans = state.offers.reduce((sum, o) => sum + o.scansToday, 0) + 323;
  const totalReviews = state.reviews.length + 176;
  const avgRating =
    state.reviews.length > 0
      ? (
          state.reviews.reduce((sum, r) => sum + r.rating, 0) /
          state.reviews.length
        ).toFixed(1)
      : '4.9';
  const unrepliedCount = state.reviews.filter((r) => !r.businessReply).length;

  return (
    <ShellLayout activeTab="biz_insights">
      <div className="flex flex-col gap-4 md:gap-6">
        {/* Page Header */}
        <section className="flex items-baseline justify-between gap-2">
          <div>
            <h1 className="font-headline text-headline-md text-light-on-surface dark:text-dark-on-surface">
              QR &amp; Offer Insights
            </h1>
            <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Last 7 days • All markets
            </p>
          </div>
          <span className="px-3 py-1 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm tabular-nums whitespace-nowrap">
            +18% Scans
          </span>
        </section>

        {/* Glanceable KPI Grid */}
        <section aria-label="Key metrics" className="grid grid-cols-2 md:grid-cols-4 gap-3 md:gap-4">
          <div className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-1">
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Total QR Scans
            </span>
            <span className="font-headline text-headline-lg text-light-on-surface dark:text-dark-on-surface tabular-nums">
              {totalScans}
            </span>
            <span className="text-label-sm text-success tabular-nums">+64 this week</span>
          </div>

          <div className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-1">
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Verified Rating
            </span>
            <span className="font-headline text-headline-lg text-light-primary dark:text-dark-primary tabular-nums">
              {avgRating} ★
            </span>
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
              {totalReviews} QR reviews
            </span>
          </div>

          <div className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-1">
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Active Offers
            </span>
            <span className="font-headline text-headline-lg text-light-on-surface dark:text-dark-on-surface tabular-nums">
              {state.offers.filter((o) => o.status === 'live').length}
            </span>
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
              {state.markets.filter((m) => m.ownedByBusiness).length} markets live
            </span>
          </div>

          <div className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-1">
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Needs Reply
            </span>
            <span className="font-headline text-headline-lg text-accent tabular-nums">
              {unrepliedCount}
            </span>
            <button
              type="button"
              onClick={() => navigate('biz_reviews')}
              className="text-left text-label-sm text-light-primary dark:text-dark-primary hover:underline"
            >
              Open inbox
            </button>
          </div>
        </section>

        <div className="grid grid-cols-1 lg:grid-cols-2 gap-4 items-start">
          {/* Top Performing Template Breakdown */}
          <section
            aria-label="Template performance"
            className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 md:p-5 flex flex-col gap-4"
          >
            <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface">
              Top Offer Templates
            </h2>

            <div className="flex flex-col gap-4">
              <div className="flex flex-col gap-1.5">
                <div className="flex items-center justify-between">
                  <span className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                    Flash Deal
                  </span>
                  <span className="text-label-sm text-light-primary dark:text-dark-primary tabular-nums">
                    68% redemption
                  </span>
                </div>
                <div className="w-full h-2.5 rounded-full bg-light-surface-container-low dark:bg-dark-surface-container overflow-hidden">
                  <div className="h-full w-[68%] rounded-full bg-light-primary dark:bg-dark-primary" />
                </div>
              </div>

              <div className="flex flex-col gap-1.5">
                <div className="flex items-center justify-between">
                  <span className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                    Loyalty Stamp
                  </span>
                  <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
                    52% repeat scans
                  </span>
                </div>
                <div className="w-full h-2.5 rounded-full bg-light-surface-container-low dark:bg-dark-surface-container overflow-hidden">
                  <div className="h-full w-[52%] rounded-full bg-light-secondary dark:bg-dark-secondary" />
                </div>
              </div>

              <div className="flex flex-col gap-1.5">
                <div className="flex items-center justify-between">
                  <span className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                    2-for-1 Bundle
                  </span>
                  <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
                    44% friend referrals
                  </span>
                </div>
                <div className="w-full h-2.5 rounded-full bg-light-surface-container-low dark:bg-dark-surface-container overflow-hidden">
                  <div className="h-full w-[44%] rounded-full bg-light-tertiary dark:bg-dark-tertiary" />
                </div>
              </div>
            </div>

            <button
              type="button"
              onClick={() => navigate('biz_studio')}
              className="w-full py-2.5 rounded-md bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm hover:bg-light-surface-variant transition-colors"
            >
              Launch Another Offer
            </button>
          </section>

          {/* Recent Verified QR Reviews */}
          <section
            aria-label="Recent QR reviews"
            className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 md:p-5 flex flex-col gap-3"
          >
            <div className="flex items-baseline justify-between">
              <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface">
                Recent QR Reviews
              </h2>
              <button
                type="button"
                onClick={() => navigate('biz_reviews')}
                className="inline-flex items-center gap-1 text-label-sm text-light-primary dark:text-dark-primary hover:underline"
              >
                <span>Open Inbox ({unrepliedCount})</span>
                <Icon name="chevron_right" className="text-label-lg" />
              </button>
            </div>

            <div className="flex flex-col gap-2.5">
              {state.reviews.slice(0, 3).map((rev) => (
                <article
                  key={rev.id}
                  onClick={() => navigate('biz_reviews')}
                  className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container p-3 flex flex-col gap-1 cursor-pointer hover:bg-light-surface-container dark:hover:bg-dark-surface-container-high transition-colors"
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-label-lg text-light-on-surface dark:text-dark-on-surface tabular-nums">
                      {rev.authorName} • {rev.rating.toFixed(1)} ★
                    </span>
                    <span className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums">
                      {rev.qrCode}
                    </span>
                  </div>
                  <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant text-pretty">
                    {rev.text}
                  </p>
                </article>
              ))}
            </div>
          </section>
        </div>
      </div>
    </ShellLayout>
  );
}
