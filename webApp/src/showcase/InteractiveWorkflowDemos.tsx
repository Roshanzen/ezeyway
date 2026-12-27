import React, { useState } from 'react';
import { QRCodeSVG } from 'qrcode.react';
import {
  QrCode,
  ShieldCheck,
  Star,
  Clock,
  CheckCircle2,
  AlertCircle,
  RotateCcw,
  Lock,
} from 'lucide-react';
import { DEMO_STORE_OFFERS } from './showcaseData';

type DemoTab = 'claim' | 'verify' | 'review';

export function InteractiveWorkflowDemos() {
  const sampleOffer = DEMO_STORE_OFFERS[0];
  const [activeTab, setActiveTab] = useState<DemoTab>('claim');
  const [remainingSlots, setRemainingSlots] = useState(sampleOffer.remainingSlots);
  const [claimedCode, setClaimedCode] = useState<string | null>(null);
  const [redeemed, setRedeemed] = useState(false);
  const [qrInput, setQrInput] = useState('');
  const [verifyFeedback, setVerifyFeedback] = useState<{
    kind: 'success' | 'error';
    message: string;
  } | null>(null);
  const [rating, setRating] = useState(5);
  const [reviewText, setReviewText] = useState(
    'Picked up at the counter in seconds — warm croissants and authentic masala chiya.',
  );
  const [submittedReview, setSubmittedReview] = useState(false);

  const handleClaim = () => {
    if (claimedCode || remainingSlots <= 0) return;
    setRemainingSlots((n) => Math.max(0, n - 1));
    setClaimedCode(sampleOffer.qrCode);
    setQrInput(sampleOffer.qrCode);
    setVerifyFeedback(null);
  };

  const handleVerify = (e: React.FormEvent) => {
    e.preventDefault();
    const cleaned = qrInput.trim().toUpperCase();
    if (!claimedCode) {
      setVerifyFeedback({
        kind: 'error',
        message: 'Claim a sample flash deal first to generate an active QR voucher.',
      });
      return;
    }
    if (cleaned !== claimedCode) {
      setVerifyFeedback({
        kind: 'error',
        message: `No active voucher matches "${cleaned || 'empty'}". Expected ${claimedCode}.`,
      });
      return;
    }
    if (redeemed) {
      setVerifyFeedback({
        kind: 'error',
        message: `Rejected: ${claimedCode} was already redeemed at the counter (single-use QR protection).`,
      });
      return;
    }
    setRedeemed(true);
    setVerifyFeedback({
      kind: 'success',
      message: `Verified & redeemed ${claimedCode} once. Verified-purchase review unlocked!`,
    });
  };

  const handleReset = () => {
    setRemainingSlots(sampleOffer.remainingSlots);
    setClaimedCode(null);
    setRedeemed(false);
    setQrInput('');
    setVerifyFeedback(null);
    setSubmittedReview(false);
    setRating(5);
  };

  const tabs: Array<{ id: DemoTab; label: string; badge: string }> = [
    { id: 'claim', label: '1. Claim Flash Deal', badge: 'Customer App' },
    { id: 'verify', label: '2. Verify QR Code', badge: 'Merchant App' },
    { id: 'review', label: '3. Verified Review', badge: 'Post-Purchase' },
  ];

  return (
    <section
      id="workflow"
      className="scroll-mt-20 py-16 md:py-24 px-4 sm:px-6 lg:px-8 bg-white dark:bg-[#141524] border-y border-[#E5E1EE] dark:border-[#2F2D45]"
    >
      <div className="max-w-7xl mx-auto">
        <div className="flex flex-col md:flex-row md:items-end justify-between gap-4 mb-8">
          <div>
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#EFE9FE] dark:bg-[#2E2252] text-[#5B1EE6] dark:text-[#A78BFA] text-xs font-bold mb-3">
              <QrCode className="w-3.5 h-3.5" />
              Interactive Workflow Simulation · Local State Only
            </span>
            <h2 className="font-['Outfit'] text-3xl md:text-4xl font-bold text-[#181326] dark:text-white tracking-tight">
              From Flash-Deal Slot to Verified Review
            </h2>
            <p className="mt-2 text-[#6B667A] dark:text-[#A09CB5] max-w-2xl">
              Walk through how EZEYWAY&apos;s Customer App and Merchant App coordinate securely via unique
              single-use QR codes—simulated entirely in your browser.
            </p>
          </div>
          <button
            type="button"
            onClick={handleReset}
            className="inline-flex items-center justify-center gap-2 px-4 py-2 rounded-full border border-[#E5E1EE] dark:border-[#2F2D45] bg-[#F7F6FA] dark:bg-[#191A2B] text-xs font-bold text-[#181326] dark:text-white hover:border-[#5B1EE6] shrink-0"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            Reset Simulation
          </button>
        </div>

        {/* Step Tabs */}
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 mb-8">
          {tabs.map((tab) => {
            const active = activeTab === tab.id;
            return (
              <button
                key={tab.id}
                type="button"
                onClick={() => setActiveTab(tab.id)}
                className={`rounded-2xl p-4 text-left border transition-all ${
                  active
                    ? 'bg-[#5B1EE6] text-white border-[#5B1EE6] shadow-lg shadow-[#5B1EE6]/20'
                    : 'bg-[#F7F6FA] dark:bg-[#191A2B] text-[#181326] dark:text-white border-[#E5E1EE] dark:border-[#2F2D45] hover:border-[#5B1EE6]'
                }`}
              >
                <span
                  className={`inline-block text-[10px] font-bold uppercase tracking-wider px-2 py-0.5 rounded-full mb-1.5 ${
                    active
                      ? 'bg-white/20 text-white'
                      : 'bg-[#EFE9FE] dark:bg-[#2E2252] text-[#5B1EE6] dark:text-[#A78BFA]'
                  }`}
                >
                  {tab.badge}
                </span>
                <p className="font-['Outfit'] font-bold text-base">{tab.label}</p>
              </button>
            );
          })}
        </div>

        {/* Tab Panels */}
        <div className="rounded-3xl bg-[#F7F6FA] dark:bg-[#0F101C] border border-[#E5E1EE] dark:border-[#2F2D45] p-5 sm:p-8">
          {activeTab === 'claim' && (
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
              <div className="lg:col-span-7">
                <div className="rounded-2xl bg-white dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] overflow-hidden shadow-sm">
                  <div className="relative h-52 sm:h-60">
                    <img
                      src={sampleOffer.image}
                      alt={sampleOffer.offerTitle}
                      className="w-full h-full object-cover"
                    />
                    <div className="absolute inset-0 bg-gradient-to-t from-[#161426]/80 via-transparent to-transparent" />
                    <span className="absolute top-3 left-3 px-3 py-1 rounded-full bg-white/90 text-[#181326] text-xs font-bold">
                      {sampleOffer.storeName} · {sampleOffer.locality}
                    </span>
                    <span className="absolute top-3 right-3 px-3 py-1 rounded-full bg-[#E11D48] text-white text-xs font-extrabold">
                      {sampleOffer.badgeLabel}
                    </span>
                    <span className="absolute bottom-3 left-3 inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#143D30] text-white text-xs font-semibold">
                      <Clock className="w-3.5 h-3.5 text-[#22C55E]" />
                      Ends in {sampleOffer.expiresInLabel}
                    </span>
                  </div>
                  <div className="p-5 flex flex-col gap-3">
                    <h3 className="font-['Outfit'] text-xl font-bold text-[#181326] dark:text-white">
                      {sampleOffer.offerTitle}
                    </h3>
                    <div className="flex flex-wrap items-center justify-between gap-3">
                      <div className="flex items-baseline gap-2">
                        <span className="text-sm line-through text-[#6B667A]">
                          {sampleOffer.originalPrice}
                        </span>
                        <span className="text-2xl font-extrabold text-[#5B1EE6] dark:text-[#A78BFA] tabular-nums">
                          {sampleOffer.dealPrice}
                        </span>
                      </div>
                      <span className="px-3 py-1 rounded-full bg-[#EFE9FE] dark:bg-[#2E2252] text-[#5B1EE6] dark:text-[#A78BFA] text-xs font-bold tabular-nums">
                        {remainingSlots} / {sampleOffer.totalSlots} slots remaining
                      </span>
                    </div>
                    <div className="w-full h-2 rounded-full bg-[#E5E1EE] dark:bg-[#2F2D45] overflow-hidden">
                      <div
                        className="h-full rounded-full bg-[#5B1EE6] transition-all duration-300"
                        style={{
                          width: `${((sampleOffer.totalSlots - remainingSlots) / sampleOffer.totalSlots) * 100}%`,
                        }}
                      />
                    </div>
                    <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
                      <p className="text-xs text-[#6B667A] dark:text-[#A09CB5]">
                        Simulated claim reserves 1 slot atomically and issues a QR pass.
                      </p>
                      <button
                        type="button"
                        onClick={handleClaim}
                        disabled={Boolean(claimedCode)}
                        className="px-5 py-2.5 rounded-full bg-[#5B1EE6] hover:bg-[#7C3AED] disabled:bg-[#143D30] text-white text-sm font-bold transition-colors"
                      >
                        {claimedCode ? `Claimed · ${claimedCode}` : 'Claim Sample Deal'}
                      </button>
                    </div>
                  </div>
                </div>
              </div>

              <div className="lg:col-span-5 flex flex-col items-center text-center">
                <div className="w-full max-w-xs rounded-3xl bg-white dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] p-6 shadow-md">
                  <span className="inline-block px-3 py-1 rounded-full bg-[#EFE9FE] dark:bg-[#2E2252] text-[#5B1EE6] dark:text-[#A78BFA] text-xs font-bold mb-4">
                    {claimedCode ? `QR #${claimedCode} · Active` : 'Awaiting Claim'}
                  </span>
                  <div className="flex items-center justify-center p-4 rounded-2xl bg-[#F7F6FA] border border-[#E5E1EE] mb-4">
                    {claimedCode ? (
                      <QRCodeSVG
                        value={`EZEYWAY-DEMO:${claimedCode}`}
                        size={148}
                        fgColor="#181326"
                        bgColor="#F7F6FA"
                      />
                    ) : (
                      <div className="w-[148px] h-[148px] flex flex-col items-center justify-center text-[#6B667A]">
                        <QrCode className="w-12 h-12 mb-2 opacity-40" />
                        <span className="text-xs font-semibold">Tap &quot;Claim Sample Deal&quot;</span>
                      </div>
                    )}
                  </div>
                  <p className="text-xs text-[#6B667A] dark:text-[#A09CB5]">
                    {claimedCode
                      ? 'Pass ready! Switch to Step 2 to simulate counter verification.'
                      : 'Demonstrates instant client-side QR pass generation (illustrative only).'}
                  </p>
                  {claimedCode && (
                    <button
                      type="button"
                      onClick={() => setActiveTab('verify')}
                      className="mt-4 w-full py-2.5 rounded-full bg-[#5B1EE6] text-white text-xs font-bold hover:bg-[#7C3AED]"
                    >
                      Go to Step 2: Verify QR →
                    </button>
                  )}
                </div>
              </div>
            </div>
          )}

          {activeTab === 'verify' && (
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
              <div className="lg:col-span-6">
                <div className="rounded-2xl bg-[#161426] text-white p-6 shadow-md">
                  <div className="flex items-center justify-between gap-3 mb-4">
                    <div className="flex items-center gap-3">
                      <div className="w-11 h-11 rounded-full bg-[#5B1EE6] flex items-center justify-center font-extrabold text-sm">
                        HB
                      </div>
                      <div>
                        <p className="font-bold text-base">Himalayan Bakehouse</p>
                        <p className="text-xs text-[#A09CB5]">Merchant App · Counter Scanner Simulation</p>
                      </div>
                    </div>
                    <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-[#143D30] text-white text-xs font-bold">
                      <span className="w-2 h-2 rounded-full bg-[#22C55E]" />
                      Open
                    </span>
                  </div>

                  <form onSubmit={handleVerify} className="flex flex-col gap-3">
                    <label className="text-xs font-semibold text-[#E5E1EE]">
                      Enter Voucher Code (from Step 1)
                    </label>
                    <input
                      type="text"
                      value={qrInput}
                      onChange={(e) => setQrInput(e.target.value)}
                      placeholder="e.g. EZ-701"
                      className="rounded-xl bg-white/10 border border-white/20 px-4 py-3 text-sm font-mono text-white placeholder:text-white/40 outline-none focus:border-[#A78BFA]"
                    />
                    <button
                      type="submit"
                      className="w-full py-3 rounded-full bg-[#5B1EE6] hover:bg-[#7C3AED] text-white text-sm font-bold transition-colors"
                    >
                      Verify &amp; Redeem QR (Simulation)
                    </button>
                  </form>

                  {verifyFeedback && (
                    <div
                      className={`mt-4 rounded-xl px-4 py-3 text-xs font-semibold flex items-start gap-2 ${
                        verifyFeedback.kind === 'success'
                          ? 'bg-[#143D30] text-[#D1FAE5]'
                          : 'bg-red-950/70 text-red-200 border border-red-800'
                      }`}
                    >
                      {verifyFeedback.kind === 'success' ? (
                        <CheckCircle2 className="w-4 h-4 text-[#22C55E] shrink-0 mt-0.5" />
                      ) : (
                        <AlertCircle className="w-4 h-4 text-red-400 shrink-0 mt-0.5" />
                      )}
                      <span>{verifyFeedback.message}</span>
                    </div>
                  )}
                </div>
              </div>

              <div className="lg:col-span-6 flex flex-col gap-4">
                <h3 className="font-['Outfit'] text-2xl font-bold text-[#181326] dark:text-white">
                  Single-Use Counter Verification
                </h3>
                <p className="text-sm text-[#6B667A] dark:text-[#A09CB5] leading-relaxed">
                  Try clicking <strong>Verify &amp; Redeem QR</strong> twice after claiming in Step 1. On the
                  first scan, the voucher is marked redeemed. On the second scan, duplicate reuse is rejected—
                  mirroring EZEYWAY&apos;s production transactional anti-fraud check in the Merchant mobile app.
                </p>
                {redeemed && (
                  <button
                    type="button"
                    onClick={() => setActiveTab('review')}
                    className="self-start px-5 py-2.5 rounded-full bg-[#5B1EE6] text-white text-xs font-bold hover:bg-[#7C3AED]"
                  >
                    Go to Step 3: Post Verified Review →
                  </button>
                )}
              </div>
            </div>
          )}

          {activeTab === 'review' && (
            <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-center">
              <div className="lg:col-span-6">
                <div className="rounded-2xl bg-white dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] p-6 shadow-sm">
                  {!redeemed ? (
                    <div className="flex flex-col items-center text-center py-6 gap-3">
                      <div className="w-12 h-12 rounded-full bg-[#EFE9FE] dark:bg-[#2E2252] flex items-center justify-center">
                        <Lock className="w-6 h-6 text-[#5B1EE6] dark:text-[#A78BFA]" />
                      </div>
                      <h3 className="font-['Outfit'] text-lg font-bold text-[#181326] dark:text-white">
                        Review Locked Until QR Verification
                      </h3>
                      <p className="text-sm text-[#6B667A] dark:text-[#A09CB5] max-w-sm">
                        To prevent fake ratings, EZEYWAY only unlocks reviews after a merchant verifies the
                        customer&apos;s QR code in-store. Complete Steps 1 &amp; 2 to unlock this demo form.
                      </p>
                      <button
                        type="button"
                        onClick={() => setActiveTab(claimedCode ? 'verify' : 'claim')}
                        className="mt-2 px-5 py-2 rounded-full bg-[#5B1EE6] text-white text-xs font-bold"
                      >
                        {claimedCode ? 'Go to Step 2: Verify QR' : 'Start at Step 1: Claim Deal'}
                      </button>
                    </div>
                  ) : submittedReview ? (
                    <div className="flex flex-col items-center text-center py-6 gap-2">
                      <ShieldCheck className="w-10 h-10 text-[#22C55E]" />
                      <span className="px-3 py-0.5 rounded-full bg-[#143D30] text-white text-xs font-bold">
                        Verified QR Review (Simulated)
                      </span>
                      <div className="flex gap-1 my-1">
                        {Array.from({ length: 5 }).map((_, i) => (
                          <Star
                            key={i}
                            className={`w-5 h-5 ${
                              i < rating ? 'text-amber-400 fill-amber-400' : 'text-gray-300'
                            }`}
                          />
                        ))}
                      </div>
                      <p className="text-sm text-[#181326] dark:text-white max-w-sm">&ldquo;{reviewText}&rdquo;</p>
                    </div>
                  ) : (
                    <div className="flex flex-col gap-4">
                      <div className="flex items-center justify-between">
                        <span className="inline-flex items-center gap-1.5 text-xs font-bold text-[#143D30] dark:text-[#22C55E]">
                          <ShieldCheck className="w-4 h-4" />
                          Unlocked after QR #{claimedCode} verification
                        </span>
                      </div>
                      <div className="flex items-center gap-2">
                        {[1, 2, 3, 4, 5].map((star) => (
                          <button
                            key={star}
                            type="button"
                            onClick={() => setRating(star)}
                            aria-label={`Rate ${star} stars`}
                          >
                            <Star
                              className={`w-7 h-7 transition-colors ${
                                star <= rating
                                  ? 'text-amber-400 fill-amber-400'
                                  : 'text-[#CBD5E1] dark:text-[#2F2D45]'
                              }`}
                            />
                          </button>
                        ))}
                      </div>
                      <textarea
                        rows={3}
                        value={reviewText}
                        onChange={(e) => setReviewText(e.target.value)}
                        className="rounded-xl bg-[#F7F6FA] dark:bg-[#0F101C] border border-[#E5E1EE] dark:border-[#2F2D45] p-3 text-sm outline-none focus:border-[#5B1EE6]"
                      />
                      <button
                        type="button"
                        onClick={() => setSubmittedReview(true)}
                        className="w-full py-2.5 rounded-full bg-[#5B1EE6] hover:bg-[#7C3AED] text-white text-sm font-bold"
                      >
                        Post Verified Review (Simulation)
                      </button>
                    </div>
                  )}
                </div>
              </div>

              <div className="lg:col-span-6 flex flex-col gap-3">
                <h3 className="font-['Outfit'] text-2xl font-bold text-[#181326] dark:text-white">
                  Why Verified-Purchase Reviews Matter
                </h3>
                <p className="text-sm text-[#6B667A] dark:text-[#A09CB5] leading-relaxed">
                  Unlike open rating platforms where anyone can spam reviews, every EZEYWAY review is tied
                  to a redeemed QR voucher stored in MySQL. Shoppers see genuine neighborhood ratings, and
                  merchants earn trust directly from real foot traffic.
                </p>
              </div>
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
