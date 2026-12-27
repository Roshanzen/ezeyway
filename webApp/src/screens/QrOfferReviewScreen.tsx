import React, { useRef, useState } from 'react';
import { useApp } from '../state/AppContext';
import { ContextualHeader } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

const QUICK_TAGS = ['Fresh & Warm', 'Fast Pickup', 'Great Value', 'Friendly Staff'];

export function QrOfferReviewScreen() {
  const { state, getMarket, submitReview } = useApp();
  const offer =
    state.offers.find((o) => o.id === state.selectedOfferId) ?? state.offers[0];
  const market = offer ? getMarket(offer.marketId) : undefined;

  const [rating, setRating] = useState(5);
  const [selectedTags, setSelectedTags] = useState<string[]>([
    'Fresh & Warm',
    'Fast Pickup',
  ]);
  const [reviewText, setReviewText] = useState(
    'Still flaky and warm right out of the oven. Pickup at the counter took less than two minutes.',
  );
  const [photoPreview, setPhotoPreview] = useState<string | null>(null);
  const fileRef = useRef<HTMLInputElement | null>(null);

  if (!offer) return null;

  const toggleTag = (tag: string) => {
    setSelectedTags((prev) =>
      prev.includes(tag) ? prev.filter((t) => t !== tag) : [...prev, tag],
    );
  };

  const handleFileChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        setPhotoPreview(reader.result);
      }
    };
    reader.readAsDataURL(file);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    submitReview({
      offerId: offer.id,
      rating,
      tags: selectedTags,
      text: reviewText,
      photoUrl: photoPreview ?? undefined,
    });
  };

  return (
    <div className="min-h-screen flex flex-col bg-light-surface dark:bg-dark-surface text-light-on-surface dark:text-dark-on-surface pb-10">
      <ContextualHeader
        title="QR Offer Review"
        backLabel="Back to offer feed"
        right={
          <span className="inline-flex items-center gap-1 px-3 py-1 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm whitespace-nowrap">
            <Icon name="verified" className="text-label-lg" />
            <span>Verified QR</span>
          </span>
        }
      />

      <main className="flex-1 w-full max-w-2xl mx-auto px-4 md:px-6 pt-4 md:pt-6 flex flex-col gap-4 animate-surface-enter">
        {/* Scanned Offer Summary Card */}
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
                <p className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums">
                  {offer.qrCode}
                </p>
              </div>
            </div>
            <span className="px-2.5 py-1 rounded-full bg-accent text-on-accent text-label-sm tabular-nums whitespace-nowrap shrink-0">
              {offer.badgeLabel}
            </span>
          </header>

          <SmartImage
            src={offer.imageUrl}
            alt={offer.title}
            className="w-full h-40 object-cover rounded-lg"
          />

          <div>
            <h3 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface">
              {offer.title}
            </h3>
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Scanned in-store • Eligible for verified buyer review
            </p>
          </div>
        </article>

        {/* Direct QR Review Form */}
        <form
          onSubmit={handleSubmit}
          aria-label="Submit QR review"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 md:p-6 flex flex-col gap-4"
        >
          {/* 5-Star Rating Selector */}
          <div className="flex flex-col gap-2">
            <div className="flex items-baseline justify-between">
              <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface">
                Rate this offer
              </h2>
              <span className="text-label-sm text-light-primary dark:text-dark-primary tabular-nums">
                {rating.toFixed(1)} / 5
              </span>
            </div>
            <div
              className="flex items-center gap-2"
              role="radiogroup"
              aria-label="Star rating"
            >
              {[1, 2, 3, 4, 5].map((star) => {
                const active = star <= rating;
                return (
                  <button
                    key={star}
                    type="button"
                    role="radio"
                    aria-checked={star === rating}
                    aria-label={`${star} star${star > 1 ? 's' : ''}`}
                    onClick={() => setRating(star)}
                    className={`p-1 transition-transform duration-120 active:scale-95 ${
                      active
                        ? 'text-warning'
                        : 'text-light-outline-variant dark:text-dark-outline-variant'
                    }`}
                  >
                    <Icon name="star" filled={active} className="text-headline-lg" />
                  </button>
                );
              })}
            </div>
          </div>

          {/* Quick Experience Tags */}
          <div className="flex flex-col gap-2">
            <h3 className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
              What stood out?
            </h3>
            <div className="flex flex-wrap items-center gap-2">
              {QUICK_TAGS.map((tag) => {
                const active = selectedTags.includes(tag);
                return (
                  <button
                    key={tag}
                    type="button"
                    aria-pressed={active}
                    onClick={() => toggleTag(tag)}
                    className={`inline-flex items-center px-3 py-1.5 rounded-full text-label-sm transition-colors duration-120 ${
                      active
                        ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary'
                        : 'bg-light-surface-container-lowest dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant hover:bg-light-surface-container-low dark:hover:bg-dark-surface-container-high'
                    }`}
                  >
                    {tag}
                  </button>
                );
              })}
            </div>
          </div>

          {/* Written Review */}
          <label className="flex flex-col gap-1.5">
            <span className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
              Your review
            </span>
            <textarea
              rows={3}
              required
              value={reviewText}
              onChange={(e) => setReviewText(e.target.value)}
              className="w-full rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface focus:border-light-primary focus:ring-0"
            />
          </label>

          {/* Photo Proof Strip */}
          <input
            ref={fileRef}
            type="file"
            accept="image/*"
            onChange={handleFileChange}
            className="hidden"
          />
          {photoPreview ? (
            <div className="relative rounded-lg overflow-hidden border border-light-outline-variant">
              <img
                src={photoPreview}
                alt="Pickup preview"
                className="w-full h-36 object-cover"
              />
              <button
                type="button"
                aria-label="Remove photo"
                onClick={() => setPhotoPreview(null)}
                className="absolute top-2 right-2 w-8 h-8 rounded-full bg-black/60 text-white flex items-center justify-center"
              >
                <Icon name="close" className="text-title-md" />
              </button>
            </div>
          ) : (
            <button
              type="button"
              onClick={() => fileRef.current?.click()}
              className="w-full rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-dashed border-light-outline-variant dark:border-dark-outline-variant px-3 py-3 flex items-center justify-center gap-2 text-light-on-surface-variant dark:text-dark-on-surface-variant hover:text-light-on-surface dark:hover:text-dark-on-surface transition-colors duration-120"
            >
              <Icon name="add_a_photo" className="text-title-md" />
              <span className="text-label-lg">Add pickup photo</span>
            </button>
          )}

          <button
            type="submit"
            className="w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-lg hover:bg-light-primary-container transition-colors duration-120 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-light-primary"
          >
            <span>Publish Verified Review</span>
          </button>
        </form>
      </main>
    </div>
  );
}
