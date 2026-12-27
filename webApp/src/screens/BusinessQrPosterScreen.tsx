import React, { useRef, useState } from 'react';
import { QRCodeSVG } from 'qrcode.react';
import { useApp } from '../state/AppContext';
import { ShellLayout } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

export function BusinessQrPosterScreen() {
  const { state, getMarket, navigate, pushToast } = useApp();
  const [copied, setCopied] = useState(false);
  const svgWrapRef = useRef<HTMLDivElement | null>(null);

  const offer =
    state.offers.find((o) => o.id === state.selectedOfferId) ?? state.offers[0];
  const market = offer ? getMarket(offer.marketId) : undefined;

  if (!offer) return null;

  const qrUrl = `ezeyway.app/r/${offer.qrSlug}`;
  const fullUrl = `https://${qrUrl}`;

  const handleCopy = async () => {
    try {
      await navigator.clipboard.writeText(fullUrl);
    } catch {
      // Ignore clipboard failure
    }
    setCopied(true);
    pushToast('QR review link copied!', 'success');
    window.setTimeout(() => setCopied(false), 2000);
  };

  const handleSharePrint = () => {
    pushToast('Opening printable counter QR standee...');
    window.setTimeout(() => window.print(), 200);
  };

  const handleDownloadSvg = () => {
    const svg = svgWrapRef.current?.querySelector('svg');
    if (!svg) return;
    const serializer = new XMLSerializer();
    const source = serializer.serializeToString(svg);
    const blob = new Blob([source], { type: 'image/svg+xml;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = url;
    link.download = `ezeyway-${offer.qrSlug}-standee.svg`;
    document.body.appendChild(link);
    link.click();
    document.body.removeChild(link);
    URL.revokeObjectURL(url);
    pushToast(`Downloaded ${offer.qrCode} standee SVG`, 'success');
  };

  return (
    <ShellLayout activeTab="biz_qr_poster">
      <div className="max-w-xl mx-auto flex flex-col gap-4">
        <div className="flex items-center justify-between gap-2 print-hidden">
          <div>
            <h1 className="font-headline text-headline-md">Counter QR Standee</h1>
            <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Printable &amp; downloadable counter display
            </p>
          </div>
          <span className="font-mono text-mono-md px-3 py-1 rounded-full bg-[#F3E8FF] dark:bg-dark-secondary-container text-[#6A0DAD] dark:text-dark-on-secondary-container font-bold">
            {offer.qrCode}
          </span>
        </div>

        {/* Printable Counter Standee Card */}
        <article className="w-full rounded-2xl bg-white dark:bg-dark-surface-container-low border border-[#E5E7EB] dark:border-dark-outline-variant p-6 shadow-xs flex flex-col items-center text-center gap-5">
          <div className="flex items-center gap-3">
            <SmartImage
              src={market?.avatarUrl ?? ''}
              alt={`${market?.name ?? 'Market'} logo`}
              className="w-11 h-11 rounded-full object-cover border border-[#E5E7EB] shrink-0"
            />
            <div className="text-left">
              <h2 className="text-title-md font-bold">{market?.name ?? 'Local Market'}</h2>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                {offer.title} · {offer.badgeLabel}
              </p>
            </div>
          </div>

          <div
            ref={svgWrapRef}
            className="rounded-2xl bg-white border border-[#E5E7EB] flex flex-col items-center justify-center gap-3 p-6 shadow-xs"
          >
            <QRCodeSVG
              value={fullUrl}
              size={180}
              level="M"
              fgColor="#111827"
              bgColor="#FFFFFF"
            />
            <span className="font-mono text-mono-md text-[#6A0DAD] font-bold tabular-nums">
              {qrUrl}
            </span>
          </div>

          <div className="flex flex-col gap-1 max-w-xs">
            <h3 className="font-headline text-headline-sm font-bold">
              Scan to Claim &amp; Review
            </h3>
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Place this standee at your checkout counter so customers can redeem the offer and post a verified QR review.
            </p>
          </div>
        </article>

        {/* Live Scan Stats */}
        <section className="rounded-2xl bg-white dark:bg-dark-surface-container-low border border-[#E5E7EB] dark:border-dark-outline-variant p-4 grid grid-cols-2 gap-3">
          <div className="rounded-xl bg-[#F6F7FB] dark:bg-dark-surface-container p-3 flex flex-col gap-0.5">
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Today&apos;s Scans
            </span>
            <span className="font-headline text-headline-md font-bold tabular-nums">
              {offer.scansToday}
            </span>
          </div>
          <div className="rounded-xl bg-[#F6F7FB] dark:bg-dark-surface-container p-3 flex flex-col gap-0.5">
            <span className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Verified Reviews
            </span>
            <span className="font-headline text-headline-md font-bold text-[#6A0DAD] dark:text-dark-primary tabular-nums">
              {offer.reviewCount}
            </span>
          </div>
        </section>

        {/* Download, Print & Copy Actions */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 print-hidden">
          <button
            type="button"
            onClick={handleDownloadSvg}
            className="inline-flex items-center justify-center gap-2 px-5 py-3 rounded-xl bg-[#6A0DAD] hover:bg-[#7C3AED] text-white text-label-lg font-bold transition-colors"
          >
            <Icon name="download" className="text-title-md" />
            <span>Download QR Standee</span>
          </button>

          <button
            type="button"
            onClick={handleSharePrint}
            className="inline-flex items-center justify-center gap-2 px-5 py-3 rounded-xl bg-[#F3E8FF] dark:bg-dark-secondary-container text-[#6A0DAD] dark:text-dark-on-secondary-container text-label-lg font-bold transition-colors"
          >
            <Icon name="print" className="text-title-md" />
            <span>Print Standee</span>
          </button>

          <button
            type="button"
            onClick={handleCopy}
            className="sm:col-span-2 inline-flex items-center justify-center gap-2 px-5 py-2.5 rounded-xl border border-[#E5E7EB] dark:border-dark-outline-variant text-label-sm font-semibold hover:bg-white dark:hover:bg-dark-surface-container"
          >
            <Icon name={copied ? 'check' : 'content_copy'} className="text-title-md" />
            <span>{copied ? 'Link Copied!' : 'Copy QR Link'}</span>
          </button>

          <button
            type="button"
            onClick={() => navigate('qr_review', { offerId: offer.id })}
            className="sm:col-span-2 inline-flex items-center justify-center gap-2 px-5 py-2.5 rounded-xl border border-[#E5E7EB] dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant text-label-sm"
          >
            <Icon name="qr_code_scanner" className="text-title-md" />
            <span>Preview Buyer Scan Flow</span>
          </button>
        </div>
      </div>
    </ShellLayout>
  );
}
