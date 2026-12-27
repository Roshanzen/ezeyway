import React, { useState } from 'react';
import { QRCodeSVG } from 'qrcode.react';
import { useApp } from '../state/AppContext';
import { Icon } from './Icon';

export function MerchantQrModal() {
  const { state, merchantScannerOpen, setMerchantScannerOpen, verifyMerchantQr } = useApp();
  const [code, setCode] = useState('');
  const [error, setError] = useState('');

  if (!merchantScannerOpen) return null;

  const handleVerify = (e: React.FormEvent) => {
    e.preventDefault();
    const match = verifyMerchantQr(code);
    if (match) {
      setCode('');
      setError('');
      setMerchantScannerOpen(false);
    } else {
      setError(`No active offer matched "${code}"`);
    }
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4"
      onClick={() => setMerchantScannerOpen(false)}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Scan Customer QR"
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-md rounded-2xl bg-white dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] p-5 flex flex-col gap-4 shadow-xl"
      >
        <div className="flex items-center justify-between">
          <div>
            <h2 className="font-headline text-headline-sm font-bold">Scan Customer QR</h2>
            <p className="text-label-sm text-[#64748B] dark:text-[#94A3B8]">
              Verify customer voucher redemption at your counter
            </p>
          </div>
          <button
            type="button"
            onClick={() => setMerchantScannerOpen(false)}
            className="w-9 h-9 rounded-full bg-[#F8FAFC] dark:bg-[#0F172A] flex items-center justify-center"
          >
            <Icon name="close" className="text-title-md" />
          </button>
        </div>

        <form onSubmit={handleVerify} className="flex gap-2">
          <input
            type="text"
            value={code}
            onChange={(e) => {
              setCode(e.target.value);
              setError('');
            }}
            placeholder="e.g. EZ-701"
            className="flex-1 rounded-xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] px-3 py-2 font-mono text-mono-md"
          />
          <button
            type="submit"
            className="px-4 py-2 rounded-xl bg-[#4F46E5] text-white text-label-lg font-bold"
          >
            Verify
          </button>
        </form>
        {error && <p className="text-label-sm text-[#E11D48]">{error}</p>}

        <div className="flex flex-col gap-2">
          {state.offers.slice(0, 3).map((offer) => (
            <button
              key={offer.id}
              type="button"
              onClick={() => {
                verifyMerchantQr(offer.qrSlug);
                setMerchantScannerOpen(false);
              }}
              className="flex items-center justify-between gap-3 rounded-xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] p-2.5 text-left hover:border-[#4F46E5]"
            >
              <div className="flex items-center gap-2.5 min-w-0">
                <div className="p-1 bg-white rounded-md border border-[#E2E8F0]">
                  <QRCodeSVG value={`https://ezeyway.app/r/${offer.qrSlug}`} size={28} />
                </div>
                <div className="min-w-0">
                  <p className="text-label-lg font-semibold truncate">{offer.title}</p>
                  <p className="font-mono text-label-sm text-[#4F46E5] dark:text-[#818CF8]">{offer.qrCode}</p>
                </div>
              </div>
              <span className="px-2.5 py-1 rounded-full bg-[#E0E7FF] text-[#4F46E5] text-label-sm font-bold shrink-0">
                Redeem
              </span>
            </button>
          ))}
        </div>
      </div>
    </div>
  );
}
