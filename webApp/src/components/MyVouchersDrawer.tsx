import React from 'react';
import { QRCodeSVG } from 'qrcode.react';
import { useApp } from '../state/AppContext';
import { Icon } from './Icon';

export function MyVouchersDrawer({ onOpenScanner }: { onOpenScanner?: () => void }) {
  const {
    state,
    savedDrawerOpen,
    setSavedDrawerOpen,
    getMarket,
    toggleSave,
    openOfferDetail,
    navigate,
  } = useApp();

  if (!savedDrawerOpen) return null;

  const voucherOffers = state.offers.filter((o) => o.claimedByUser || o.savedByUser);

  return (
    <div
      className="fixed inset-0 z-50 bg-black/45 backdrop-blur-xs flex justify-end"
      onClick={() => setSavedDrawerOpen(false)}
    >
      <aside
        aria-label="My Vouchers and Saved Deals"
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-md h-full bg-white dark:bg-[#1E293B] border-l border-[#E2E8F0] dark:border-[#334155] shadow-xl flex flex-col animate-surface-enter"
      >
        <div className="px-5 py-4 border-b border-[#E2E8F0] dark:border-[#334155] flex items-center justify-between">
          <div>
            <h2 className="font-headline text-headline-sm font-bold">
              My Vouchers (QR) · {voucherOffers.length}
            </h2>
            <p className="text-label-sm text-[#64748B] dark:text-[#94A3B8]">
              Claimed passes &amp; saved deals ready for counter scan
            </p>
          </div>
          <button
            type="button"
            aria-label="Close vouchers drawer"
            onClick={() => setSavedDrawerOpen(false)}
            className="w-9 h-9 rounded-full flex items-center justify-center bg-[#F8FAFC] dark:bg-[#0F172A]"
          >
            <Icon name="close" className="text-title-md" />
          </button>
        </div>

        <div className="flex-1 overflow-y-auto p-4 flex flex-col gap-3">
          {voucherOffers.length === 0 ? (
            <div className="rounded-2xl border border-dashed border-[#E2E8F0] dark:border-[#334155] p-8 text-center flex flex-col items-center gap-2">
              <Icon name="confirmation_number" className="text-display-lg text-[#94A3B8]" />
              <p className="text-title-md font-semibold">No vouchers yet</p>
              <p className="text-body-md text-[#64748B] dark:text-[#94A3B8]">
                Tap Claim Offer / Get QR or Save on any deal card to store it here.
              </p>
            </div>
          ) : (
            voucherOffers.map((offer) => {
              const market = getMarket(offer.marketId);
              return (
                <div
                  key={offer.id}
                  className="rounded-2xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] p-3 flex items-center gap-3"
                >
                  <div className="p-1.5 rounded-xl bg-white border border-[#E2E8F0] shrink-0">
                    <QRCodeSVG value={`https://ezeyway.app/r/${offer.qrSlug}`} size={52} />
                  </div>
                  <div className="flex-1 min-w-0">
                    <p className="text-[11px] font-bold text-[#6D28D9] dark:text-[#A78BFA] truncate">
                      {market?.name ?? 'Store'} · {offer.claimedByUser ? 'Claimed Pass' : 'Saved'}
                    </p>
                    <button
                      type="button"
                      onClick={() => {
                        setSavedDrawerOpen(false);
                        openOfferDetail(offer.id);
                      }}
                      className="text-left text-label-lg font-bold truncate hover:text-[#6D28D9] block w-full"
                    >
                      {offer.title}
                    </button>
                    <div className="flex items-center justify-between gap-2 mt-1">
                      <span className="font-mono text-label-sm font-bold">{offer.qrCode}</span>
                      {offer.savedByUser && (
                        <button
                          type="button"
                          onClick={() => toggleSave(offer.id)}
                          className="text-[11px] text-[#E11D48] font-semibold"
                        >
                          Unsave
                        </button>
                      )}
                    </div>
                  </div>
                </div>
              );
            })
          )}
        </div>

        <div className="p-4 border-t border-[#E2E8F0] dark:border-[#334155] flex gap-2">
          <button
            type="button"
            onClick={() => {
              setSavedDrawerOpen(false);
              if (onOpenScanner) onOpenScanner();
              else navigate('qr_review');
            }}
            className="flex-1 py-2.5 rounded-xl bg-[#6D28D9] hover:bg-[#7C3AED] text-white text-label-lg font-bold"
          >
            Scan Counter QR
          </button>
        </div>
      </aside>
    </div>
  );
}
