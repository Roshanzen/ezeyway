import React, { useState } from 'react';
import { useApp } from '../state/AppContext';
import { DESIGN_IMAGES } from '../data/seedData';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

const VENDOR_HIGHLIGHTS = [
  { title: 'Flash Offers', subtitle: 'Publish in 1 click', image: DESIGN_IMAGES.offerBakery },
  { title: 'QR Verification', subtitle: 'Scan & verify instantly', image: DESIGN_IMAGES.offerService },
  { title: 'Live Redemptions', subtitle: 'Track real-time data', image: DESIGN_IMAGES.storyCafe },
];

export function LoginScreen() {
  const { state, signIn, pushToast } = useApp();
  const [mode, setMode] = useState<'signin' | 'signup'>('signin');
  const [storeName, setStoreName] = useState('');
  const [countryCode, setCountryCode] = useState(state.user.countryCode || '+977');
  const [phone, setPhone] = useState(state.user.phone || '980-412-8810');
  const [mpin, setMpin] = useState(state.user.mpin || '4829');
  const [showMpin, setShowMpin] = useState(false);
  const [forgotOpen, setForgotOpen] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanedPhone = phone.replace(/\D/g, '');
    if (cleanedPhone.length < 7) {
      setError('Please enter a valid mobile number.');
      return;
    }
    if (mpin.length !== 4) {
      setError('Please enter all 4 digits of your MPIN.');
      return;
    }
    if (mode === 'signup' && !storeName.trim()) {
      setError('Please enter your store name.');
      return;
    }
    signIn({
      role: 'business',
      countryCode,
      phone,
      mpin,
      name: mode === 'signup' ? storeName : undefined,
    });
  };

  return (
    <div
      className="min-h-screen relative overflow-hidden flex flex-col justify-center px-4 py-6 md:px-8"
      style={{
        background: state.darkMode
          ? 'linear-gradient(180deg, #0F101C 0%, #16122B 100%)'
          : 'linear-gradient(180deg, #F6F3FF 0%, #ECE7FF 100%)',
      }}
    >
      {/* Subtle translucent radial glow overlays */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -top-24 -left-24 w-96 h-96 rounded-full blur-3xl opacity-35"
        style={{ background: 'radial-gradient(circle, rgba(109,40,217,0.28) 0%, transparent 70%)' }}
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute -bottom-24 -right-24 w-96 h-96 rounded-full blur-3xl opacity-35"
        style={{ background: 'radial-gradient(circle, rgba(91,33,182,0.26) 0%, transparent 70%)' }}
      />

      <main className="relative z-10 w-full max-w-[440px] mx-auto flex flex-col gap-4">
        {/* Top Header Bar — Standalone Vendor Portal Brand Badge */}
        <header className="flex items-center justify-start">
          <div
            className="inline-flex items-center gap-2 px-3.5 py-2 rounded-full text-white shadow-md"
            style={{ background: 'linear-gradient(90deg, #5B21B6 0%, #6D28D9 100%)' }}
          >
            <span className="w-6 h-6 rounded-full bg-white/20 flex items-center justify-center font-black text-xs">
              E
            </span>
            <span className="font-extrabold text-sm tracking-wider">EZEYWAY</span>
          </div>
        </header>

        {/* Horizontal Feature Highlight Carousel (3 Vendor Cards, ~3:4 aspect) */}
        <section aria-label="Vendor portal highlights" className="grid grid-cols-3 gap-2.5">
          {VENDOR_HIGHLIGHTS.map((card) => (
            <article
              key={card.title}
              className="relative aspect-[3/4] rounded-[16px] overflow-hidden shadow-md"
              style={{ boxShadow: '0 8px 24px rgba(91, 33, 182, 0.12)' }}
            >
              <SmartImage
                src={card.image}
                alt={card.title}
                className="w-full h-full object-cover"
              />
              <div
                className="absolute inset-0 flex flex-col justify-end p-2.5"
                style={{
                  background:
                    'linear-gradient(180deg, rgba(0,0,0,0) 25%, rgba(46,16,101,0.52) 68%, rgba(30,16,56,0.92) 100%)',
                }}
              >
                <p className="text-[12px] leading-tight font-bold text-white">{card.title}</p>
                <p className="text-[10px] leading-tight font-medium text-[#E9D5FF] mt-0.5">
                  {card.subtitle}
                </p>
              </div>
            </article>
          ))}
        </section>

        {/* Main Vendor Sign-In Form Card */}
        <form
          onSubmit={handleSubmit}
          aria-label="Vendor portal login"
          className="rounded-[24px] bg-white dark:bg-dark-surface-container-low border border-[#E5E7EB] dark:border-dark-outline-variant p-6 flex flex-col gap-4"
          style={{ boxShadow: '0 8px 24px rgba(91, 33, 182, 0.08)' }}
        >
          <div>
            <h1 className="text-[22px] leading-7 font-extrabold text-[#111827] dark:text-dark-on-surface">
              {mode === 'signup' ? 'Register Merchant Store' : 'Vendor Portal Sign In'}
            </h1>
            <p className="text-[13px] text-[#4B5563] dark:text-dark-on-surface-variant mt-1">
              Publish flash offers, verify counter QR codes &amp; track redemptions.
            </p>
          </div>

          {mode === 'signup' && (
            <div className="relative">
              <label
                htmlFor="store-name-input"
                className="absolute -top-2 left-3 px-1 bg-white dark:bg-dark-surface-container-low text-[11px] font-semibold text-[#6B7280]"
              >
                Store / Business name
              </label>
              <input
                id="store-name-input"
                type="text"
                value={storeName}
                onChange={(e) => {
                  setStoreName(e.target.value);
                  setError('');
                }}
                placeholder="Himalayan Bakehouse"
                className="w-full h-12 rounded-[14px] border border-[#E5E7EB] dark:border-dark-outline-variant bg-transparent px-3.5 text-sm text-[#111827] dark:text-dark-on-surface focus:outline-none focus:border-[#6D28D9]"
              />
            </div>
          )}

          {/* Phone Number Row (~32% Code Dropdown + ~68% Merchant Mobile Input) */}
          <div className="flex items-center gap-2.5">
            <div className="relative w-[32%]">
              <label
                htmlFor="country-code"
                className="absolute -top-2 left-3 px-1 bg-white dark:bg-dark-surface-container-low text-[11px] font-semibold text-[#6D28D9] z-10"
              >
                Code
              </label>
              <select
                id="country-code"
                value={countryCode}
                onChange={(e) => setCountryCode(e.target.value)}
                className="w-full h-12 rounded-[14px] border border-[#E5E7EB] dark:border-dark-outline-variant bg-transparent px-2.5 text-sm font-semibold text-[#111827] dark:text-dark-on-surface focus:outline-none focus:border-[#6D28D9]"
              >
                <option value="+977">+977</option>
                <option value="+91">+91</option>
                <option value="+1">+1</option>
                <option value="+44">+44</option>
              </select>
            </div>

            <div className="relative flex-1 min-w-0">
              <label
                htmlFor="phone-input"
                className="absolute -top-2 left-3 px-1 bg-white dark:bg-dark-surface-container-low text-[11px] font-semibold text-[#6B7280] z-10"
              >
                Merchant mobile
              </label>
              <div className="flex items-center h-12 rounded-[14px] border border-[#E5E7EB] dark:border-dark-outline-variant px-3 gap-2 focus-within:border-[#6D28D9]">
                <Icon name="smartphone" className="text-lg text-[#6B7280] shrink-0" />
                <input
                  id="phone-input"
                  type="tel"
                  inputMode="numeric"
                  value={phone}
                  onChange={(e) => {
                    setPhone(e.target.value);
                    setError('');
                  }}
                  placeholder="980-412-8810"
                  className="w-full min-w-0 bg-transparent text-sm text-[#111827] dark:text-dark-on-surface focus:outline-none"
                />
              </div>
            </div>
          </div>

          {/* 4-Digit MPIN Input */}
          <div className="flex flex-col gap-1.5">
            <div className="relative">
              <label
                htmlFor="mpin-input"
                className="absolute -top-2 left-3 px-1 bg-white dark:bg-dark-surface-container-low text-[11px] font-semibold text-[#6B7280] z-10"
              >
                4-digit MPIN
              </label>
              <div className="flex items-center h-12 rounded-[14px] border border-[#E5E7EB] dark:border-dark-outline-variant px-3.5 gap-2 focus-within:border-[#6D28D9]">
                <input
                  id="mpin-input"
                  type={showMpin ? 'text' : 'password'}
                  inputMode="numeric"
                  maxLength={4}
                  value={mpin}
                  onChange={(e) => {
                    setMpin(e.target.value.replace(/\D/g, '').slice(0, 4));
                    setError('');
                  }}
                  placeholder="••••"
                  className="w-full min-w-0 bg-transparent text-sm tracking-[0.28em] text-[#111827] dark:text-dark-on-surface focus:outline-none"
                />
                <button
                  type="button"
                  onClick={() => setShowMpin((v) => !v)}
                  aria-label={showMpin ? 'Hide MPIN' : 'Show MPIN'}
                  className="text-[#6B7280] hover:text-[#6D28D9]"
                >
                  <Icon name={showMpin ? 'visibility_off' : 'visibility'} className="text-lg" />
                </button>
              </div>
            </div>
            {mode === 'signin' && (
              <div className="flex justify-end">
                <button
                  type="button"
                  onClick={() => setForgotOpen(true)}
                  className="text-xs font-semibold text-[#6D28D9] hover:underline"
                >
                  Forgot MPIN?
                </button>
              </div>
            )}
          </div>

          {error && (
            <p role="alert" className="text-xs font-medium text-red-600">
              {error}
            </p>
          )}

          <button
            type="submit"
            className="w-full h-[52px] rounded-full text-white font-bold text-[15px] inline-flex items-center justify-center gap-2 shadow-lg transition-opacity hover:opacity-95"
            style={{
              background: 'linear-gradient(90deg, #5B21B6 0%, #6D28D9 100%)',
              boxShadow: '0 8px 20px rgba(91, 33, 182, 0.28)',
            }}
          >
            <span>{mode === 'signup' ? 'Launch Vendor Store' : 'Sign In to Vendor Dashboard'}</span>
            <Icon name="arrow_forward" className="text-lg" />
          </button>
        </form>

        {/* Bottom Registration Footer Card */}
        <footer
          className="rounded-[16px] bg-white dark:bg-dark-surface-container-low border border-[#E5E7EB] dark:border-dark-outline-variant p-4 text-center"
          style={{ boxShadow: '0 6px 20px rgba(91, 33, 182, 0.06)' }}
        >
          <p className="text-[13px] text-[#4B5563] dark:text-dark-on-surface-variant">
            {mode === 'signin' ? 'New vendor on Ezeyway? ' : 'Already registered? '}
            <button
              type="button"
              onClick={() => {
                setMode(mode === 'signin' ? 'signup' : 'signin');
                setError('');
              }}
              className="font-bold text-[#6D28D9] hover:underline"
            >
              {mode === 'signin' ? 'Register store' : 'Sign in'}
            </button>
          </p>
        </footer>
      </main>

      {/* Forgot MPIN Reset Dialog */}
      {forgotOpen && (
        <div
          className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4"
          onClick={() => setForgotOpen(false)}
        >
          <div
            role="dialog"
            aria-modal="true"
            aria-label="Reset MPIN"
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-sm rounded-2xl bg-white dark:bg-dark-surface-container-low border border-[#E5E7EB] dark:border-dark-outline-variant p-6 flex flex-col gap-4"
          >
            <div className="flex items-start justify-between gap-2">
              <h2 className="text-lg font-bold text-[#111827] dark:text-dark-on-surface">
                Reset your 4-digit MPIN
              </h2>
              <button
                type="button"
                aria-label="Close"
                onClick={() => setForgotOpen(false)}
                className="text-[#6B7280] hover:text-[#111827]"
              >
                <Icon name="close" className="text-xl" />
              </button>
            </div>
            <p className="text-sm text-[#4B5563] dark:text-dark-on-surface-variant">
              Reset merchant MPIN on <span className="font-mono text-[#6D28D9]">{countryCode} {phone}</span> back to <span className="font-mono font-semibold">4829</span>.
            </p>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setForgotOpen(false)}
                className="flex-1 py-2.5 rounded-full border border-[#E5E7EB] text-sm font-semibold text-[#111827] dark:text-dark-on-surface"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  setMpin('4829');
                  setShowMpin(true);
                  setForgotOpen(false);
                  pushToast('MPIN reset to 4829', 'success');
                }}
                className="flex-1 py-2.5 rounded-full text-sm font-bold text-white"
                style={{ background: 'linear-gradient(90deg, #5B21B6 0%, #6D28D9 100%)' }}
              >
                Reset MPIN
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
