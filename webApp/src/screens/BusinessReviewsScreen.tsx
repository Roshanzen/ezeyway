import React, { useMemo, useState } from 'react';
import { useApp } from '../state/AppContext';
import { ShellLayout } from '../components/AppShell';
import { Icon } from '../components/Icon';

type FilterMode = 'needs_reply' | 'all' | 'five_star';

export function BusinessReviewsScreen() {
  const { state, getOffer, replyToReview } = useApp();
  const [filter, setFilter] = useState<FilterMode>('needs_reply');
  const [activeReplyId, setActiveReplyId] = useState<string | null>(
    state.reviews.find((r) => !r.businessReply)?.id ?? null,
  );
  const [drafts, setDrafts] = useState<Record<string, string>>({
    'rev-1': 'Thanks Maya! Glad you caught the morning batch.',
  });

  const needsReplyCount = useMemo(
    () => state.reviews.filter((r) => !r.businessReply).length,
    [state.reviews],
  );

  const avgRating =
    state.reviews.length > 0
      ? (
          state.reviews.reduce((sum, r) => sum + r.rating, 0) /
          state.reviews.length
        ).toFixed(1)
      : '4.9';

  const filtered = useMemo(() => {
    if (filter === 'needs_reply') return state.reviews.filter((r) => !r.businessReply);
    if (filter === 'five_star') return state.reviews.filter((r) => r.rating >= 5);
    return state.reviews;
  }, [state.reviews, filter]);

  const handleSend = (reviewId: string) => {
    const text = (drafts[reviewId] ?? '').trim();
    if (!text) return;
    replyToReview(reviewId, text);
    setActiveReplyId(null);
  };

  return (
    <ShellLayout activeTab="biz_reviews">
      <div className="max-w-3xl flex flex-col gap-4">
        <div className="flex items-center justify-between gap-2">
          <div>
            <h1 className="font-headline text-headline-md">QR Reviews &amp; Customers</h1>
            <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Verified counter redemptions &amp; customer feedback
            </p>
          </div>
          <span className="px-3 py-1 rounded-full bg-[#F3E8FF] dark:bg-dark-secondary-container text-[#6A0DAD] dark:text-dark-on-secondary-container text-label-sm font-bold tabular-nums whitespace-nowrap">
            {avgRating} ★ ({state.reviews.length + 176})
          </span>
        </div>
        {/* Filter Chips */}
        <div
          className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-0.5"
          role="group"
          aria-label="Filter reviews"
        >
          {[
            { id: 'needs_reply' as FilterMode, label: `Needs Reply (${needsReplyCount})` },
            { id: 'all' as FilterMode, label: 'All Verified' },
            { id: 'five_star' as FilterMode, label: '5 Stars' },
          ].map((item) => {
            const active = filter === item.id;
            return (
              <button
                key={item.id}
                type="button"
                aria-pressed={active}
                onClick={() => setFilter(item.id)}
                className={`shrink-0 inline-flex items-center px-3 py-1.5 rounded-full text-label-sm whitespace-nowrap transition-colors duration-120 ${
                  active
                    ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary'
                    : 'bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant'
                }`}
              >
                {item.label}
              </button>
            );
          })}
        </div>

        {filtered.length === 0 ? (
          <div className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-8 text-center flex flex-col items-center gap-2">
            <Icon name="check_circle" className="text-display-lg text-success" />
            <p className="text-title-md text-light-on-surface dark:text-dark-on-surface">
              All caught up!
            </p>
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Every verified QR review has received a business reply.
            </p>
          </div>
        ) : (
          <div className="flex flex-col gap-3">
            {filtered.map((rev) => {
              const offer = getOffer(rev.offerId);
              const isOpen = activeReplyId === rev.id;
              return (
                <article
                  key={rev.id}
                  className="w-full rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-3"
                >
                  <header className="flex items-center justify-between gap-2">
                    <div className="min-w-0">
                      <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface tabular-nums truncate">
                        {rev.authorName} • {rev.rating.toFixed(1)} ★
                      </h2>
                      <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant truncate">
                        {offer?.title ?? 'Market Offer'} • {rev.timeAgo}
                      </p>
                    </div>
                    <span className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums shrink-0">
                      {rev.qrCode}
                    </span>
                  </header>

                  <p className="text-body-md text-light-on-surface dark:text-dark-on-surface text-pretty">
                    {rev.text}
                  </p>

                  {rev.tags.length > 0 && (
                    <div className="flex flex-wrap gap-1.5">
                      {rev.tags.map((tag) => (
                        <span
                          key={tag}
                          className="px-2.5 py-0.5 rounded-full bg-light-surface-container-low dark:bg-dark-surface-container text-light-on-surface-variant dark:text-dark-on-surface-variant text-label-sm"
                        >
                          {tag}
                        </span>
                      ))}
                    </div>
                  )}

                  {rev.businessReply ? (
                    <div className="pt-2 border-t border-light-outline-variant dark:border-dark-outline-variant">
                      <div className="rounded-lg bg-light-secondary-container/60 dark:bg-dark-secondary-container/50 p-3 flex flex-col gap-0.5">
                        <div className="flex items-center justify-between text-label-sm text-light-on-secondary-container dark:text-dark-on-secondary-container">
                          <span className="font-semibold">Your reply</span>
                          <span>{rev.repliedAt ?? 'Sent'}</span>
                        </div>
                        <p className="text-body-md text-light-on-secondary-container dark:text-dark-on-secondary-container">
                          {rev.businessReply}
                        </p>
                      </div>
                    </div>
                  ) : isOpen ? (
                    <div className="flex flex-col gap-2 pt-3 border-t border-light-outline-variant dark:border-dark-outline-variant">
                      <input
                        type="text"
                        value={drafts[rev.id] ?? ''}
                        onChange={(e) =>
                          setDrafts((prev) => ({ ...prev, [rev.id]: e.target.value }))
                        }
                        placeholder="Write a warm thank-you reply..."
                        className="w-full rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface focus:border-light-primary focus:ring-0"
                      />
                      <div className="flex items-center gap-2">
                        <button
                          type="button"
                          onClick={() => setActiveReplyId(null)}
                          className="px-4 py-2 rounded-md border border-light-outline-variant text-label-sm text-light-on-surface-variant"
                        >
                          Cancel
                        </button>
                        <button
                          type="button"
                          onClick={() => handleSend(rev.id)}
                          className="flex-1 inline-flex items-center justify-center px-4 py-2 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-lg hover:bg-light-primary-container transition-colors"
                        >
                          Send Business Reply
                        </button>
                      </div>
                    </div>
                  ) : (
                    <footer className="pt-2 border-t border-light-outline-variant dark:border-dark-outline-variant flex items-center justify-end">
                      <button
                        type="button"
                        onClick={() => setActiveReplyId(rev.id)}
                        className="px-3.5 py-1.5 rounded-md bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm"
                      >
                        Reply
                      </button>
                    </footer>
                  )}
                </article>
              );
            })}
          </div>
        )}
      </div>
    </ShellLayout>
  );
}
