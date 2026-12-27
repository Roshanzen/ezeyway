import React, { useState } from 'react';
import { useApp } from '../state/AppContext';
import { Icon } from './Icon';
import { SmartImage } from './SmartImage';

interface QrScannerModalProps {
  open: boolean;
  onClose: () => void;
}

export function QrScannerModal({ open, onClose }: QrScannerModalProps) {
  const { state, navigate, getMarket, pushToast } = useApp();
  const [codeInput, setCodeInput] = useState('');

  if (!open) return null;

  const liveOffers = state.offers.filter((o) => o.status === 'live');

  const handleManualSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const cleaned = codeInput.trim().toLowerCase().replace(/^qr\s*#?/, '').replace(/^card\s*#?/, '');
    if (!cleaned) return;
    const match = state.offers.find(
      (o) =>
        o.qrSlug.toLowerCase() === cleaned ||
        o.qrCode.toLowerCase().includes(cleaned),
    );
    if (match) {
      onClose();
      setCodeInput('');
      navigate('qr_review', { offerId: match.id });
    } else {
      pushToast(`No offer found matching "${codeInput}"`, 'accent');
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-end md:items-center justify-center p-0 md:p-4"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Scan offer QR code"
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-md rounded-t-2xl md:rounded-2xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-5 flex flex-col gap-4 max-h-[90vh] overflow-y-auto animate-surface-enter"
      >
        <div className="w-10 h-1 rounded-full bg-light-outline-variant dark:bg-dark-outline-variant mx-auto md:hidden" />
        <div className="flex items-center justify-between">
          <div>
            <h2 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface">
              Scan Counter QR
            </h2>
            <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
              Enter a store QR code or tap a live market offer below
            </p>
          </div>
          <button
            type="button"
            aria-label="Close scanner"
            onClick={onClose}
            className="w-9 h-9 rounded-full flex items-center justify-center bg-light-surface-container-low dark:bg-dark-surface-container text-light-on-surface dark:text-dark-on-surface hover:bg-light-surface-container dark:hover:bg-dark-surface-container-high"
          >
            <Icon name="close" className="text-title-md" />
          </button>
        </div>

        {/* Simulated Viewfinder */}
        <div className="relative h-36 rounded-xl bg-light-inverse-surface text-light-inverse-on-surface flex flex-col items-center justify-center gap-2 overflow-hidden">
          <div className="absolute inset-4 border-2 border-dashed border-dark-primary/70 rounded-lg pointer-events-none" />
          <Icon name="qr_code_scanner" className="text-display-lg text-dark-primary" />
          <span className="font-mono text-mono-md text-light-inverse-on-surface/85">
            Align counter QR inside frame
          </span>
        </div>

        <form onSubmit={handleManualSubmit} className="flex items-center gap-2">
          <input
            type="text"
            value={codeInput}
            onChange={(e) => setCodeInput(e.target.value)}
            placeholder="Code e.g. RC-408 or KM-112"
            className="flex-1 rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2.5 font-mono text-mono-md text-light-on-surface dark:text-dark-on-surface focus:border-light-primary focus:ring-0"
          />
          <button
            type="submit"
            className="px-4 py-2.5 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-lg whitespace-nowrap hover:bg-light-primary-container transition-colors duration-120"
          >
            Scan
          </button>
        </form>

        <div className="flex flex-col gap-2">
          <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
            Quick counter codes
          </p>
          <div className="flex flex-col gap-2">
            {liveOffers.slice(0, 4).map((offer) => {
              const market = getMarket(offer.marketId);
              return (
                <button
                  key={offer.id}
                  type="button"
                  onClick={() => {
                    onClose();
                    if (offer.template === 'loyalty') {
                      navigate('offer_loyalty', { offerId: offer.id });
                    } else {
                      navigate('qr_review', { offerId: offer.id });
                    }
                  }}
                  className="w-full rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container p-2.5 flex items-center justify-between gap-3 hover:bg-light-secondary-container/60 dark:hover:bg-dark-secondary-container/60 transition-colors text-left"
                >
                  <div className="flex items-center gap-3 min-w-0">
                    <SmartImage
                      src={market?.avatarUrl ?? ''}
                      alt={market?.name ?? offer.title}
                      className="w-9 h-9 rounded-full object-cover border border-light-outline-variant shrink-0"
                    />
                    <div className="min-w-0">
                      <p className="text-label-lg text-light-on-surface dark:text-dark-on-surface truncate">
                        {offer.title}
                      </p>
                      <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant truncate">
                        {market?.name}
                      </p>
                    </div>
                  </div>
                  <span className="font-mono text-mono-md text-light-primary dark:text-dark-primary tabular-nums shrink-0">
                    {offer.qrCode}
                  </span>
                </button>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
}
