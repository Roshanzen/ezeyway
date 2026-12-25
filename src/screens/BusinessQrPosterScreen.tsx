import React, { useState } from 'react';
import { QRCodeSVG } from 'qrcode.react';
import { useApp } from '../state/AppContext';
import { ContextualHeader } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

export function BusinessQrPosterScreen() {
  const { state, getMarket, navigate, pushToast } = useApp();
  const [copied, setCopied] = useState(false);

  const offer =
    state.offers.find((o) => o.id === state.selectedOfferId) ?? state.offers[0];
  const market = offer ? getMarket(offer.marketId) : undefined;

  if (!offer) return null;

  const qrUrl = `bazaarbox.app/r/${offer.qrSlug}`;
  const fullUrl = `https://${qrUrl}`;

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(fullUrl);
    } catch {
      // Fallback gracefully if clipboard unavailable in iframe
    }
    setCopied(true);
    pushToast('QR review link copied!', 'success');
    window.setTimeout(() => setCopied(false), 2000);
  };

  const handleSharePrint = () => {
    pushToast('Opening printable counter poster...');
    window.setTimeout(() => window.print(), 200);
  };

  return (
    <div className="min-h-screen flex flex-col bg-light-surface dark:bg-dark-surface text-light-on-surface dark:text-dark-on-surface pb-10">
      <ContextualHeader
        title="Counter QR Poster"
        backLabel="Back to offers"
        right={
          <span className="font-mono text-mono-md px-2.5 py-1 rounded-full bg-white/15 text-white tabular-nums whitespace-nowrap">
            {offer.qrCode}
          </span>
        }
      />

      <main className="flex-1 w-full max-w-lg mx-auto px-4 md:px-6 pt-4 md:pt-6 flex flex-col gap-4 animate-surface-enter">
        {/* Printable Counter Standee Card */}
        <article className="w-full rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-6 flex flex-col items-center text-center gap-5">
          <div className="flex items-center gap-3">
            <SmartImage
              src={market?.avatarUrl ?? ''}
              alt={`${market?.name ?? 'Market'} logo`}
              className="w-10 h-10 rounded-full object-cover border border-light-outline-variant shrink-0"
            />
            <div className="text-left">
              <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface">
                {market?.name ?? 'Local Market'}
              </h2>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                {offer.title} • {offer.badgeLabel}
              </p>
            </div>
          </div>

          {/* Real Scannable QR Code Frame */}
          <div className="rounded-xl bg-white border border-light-outline-variant flex flex-col items-center justify-center gap-3 p-5 shadow-xs">
            <QRCodeSVG
              value={fullUrl}
              size={168}
              level="M"
              fgColor="#171D1C"
              bgColor="#FFFFFF"
            />
            <span className="font-mono text-mono-md text-light-primary tabular-nums">
              {qrUrl}
            </span>
          </div>

          <div className="flex flex-col gap-1 max-w-xs">
            <h3 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface text-balance">
              Scan to Claim &amp; Review
            </h3>
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant text-pretty">
              Place this card at your checkout counter so buyers can claim the offer and leave a verified QR review.
            </p>
          </div>
        </article>

        {/* Live Scan Stats */}
        <section
          aria-label="QR scan stats"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 grid grid-cols-2 gap-3"
        >
          <div className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container p-3 flex flex-col gap-0.5">
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Today&apos;s Scans
            </span>
            <span className="font-headline text-headline-md text-light-on-surface dark:text-dark-on-surface tabular-nums">
              {offer.scansToday}
            </span>
          </div>
          <div className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container p-3 flex flex-col gap-0.5">
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Reviews Left
            </span>
            <span className="font-headline text-headline-md text-light-primary dark:text-dark-primary tabular-nums">
              {offer.reviewCount}
            </span>
          </div>
        </section>

        {/* Share & Print Actions */}
        <div className="flex flex-col gap-2 print-hidden">
          <button
            type="button"
            onClick={handleSharePrint}
            className="w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-lg hover:bg-light-primary-container transition-colors"
          >
            <Icon name="print" className="text-title-md" />
            <span>Share / Print Counter Poster</span>
          </button>

          <button
            type="button"
            onClick={handleCopy}
            className="w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-lg hover:bg-light-surface-variant transition-colors"
          >
            <Icon name={copied ? 'check' : 'content_copy'} className="text-title-md" />
            <span>{copied ? 'Link Copied!' : 'Copy QR Review Link'}</span>
          </button>

          <button
            type="button"
            onClick={() => navigate('qr_review', { offerId: offer.id })}
            className="w-full inline-flex items-center justify-center gap-2 px-6 py-2.5 rounded-md border border-light-outline-variant dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant text-label-sm hover:bg-light-surface-container-low transition-colors"
          >
            <Icon name="qr_code_scanner" className="text-title-md" />
            <span>Test Buyer Scan Flow</span>
          </button>
        </div>
      </main>
    </div>
  );
}
