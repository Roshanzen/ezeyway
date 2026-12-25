import React, { useRef, useState } from 'react';
import { useApp } from '../state/AppContext';
import { DESIGN_IMAGES } from '../data/seedData';
import type { UserRole } from '../types';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';

export function LoginScreen() {
  const { state, signIn, pushToast } = useApp();
  const [role, setRole] = useState<UserRole>(state.role);
  const [mode, setMode] = useState<'signin' | 'signup'>('signin');
  const [name, setName] = useState('');
  const [countryCode, setCountryCode] = useState(state.user.countryCode);
  const [phone, setPhone] = useState(state.user.phone);
  const [digits, setDigits] = useState<string[]>(state.user.mpin.split('').slice(0, 4));
  const [showMpin, setShowMpin] = useState(false);
  const [forgotOpen, setForgotOpen] = useState(false);
  const [error, setError] = useState('');
  const refs = useRef<(HTMLInputElement | null)[]>([]);

  const handleDigitChange = (index: number, raw: string) => {
    const val = raw.replace(/\D/g, '').slice(-1);
    setDigits((prev) => {
      const next = [...prev];
      next[index] = val;
      return next;
    });
    setError('');
    if (val && index < 3) {
      refs.current[index + 1]?.focus();
    }
  };

  const handleDigitKeyDown = (index: number, e: React.KeyboardEvent<HTMLInputElement>) => {
    if (e.key === 'Backspace' && !digits[index] && index > 0) {
      refs.current[index - 1]?.focus();
    }
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanedPhone = phone.replace(/\D/g, '');
    const mpin = digits.join('');
    if (cleanedPhone.length < 7) {
      setError('Please enter a valid mobile number.');
      return;
    }
    if (mpin.length !== 4) {
      setError('Please enter all 4 digits of your MPIN.');
      return;
    }
    if (mode === 'signup' && !name.trim()) {
      setError('Please enter your display name.');
      return;
    }
    signIn({
      role,
      countryCode,
      phone,
      mpin,
      name: mode === 'signup' ? name : undefined,
    });
  };

  return (
    <div className="min-h-screen flex flex-col justify-center bg-light-surface dark:bg-dark-surface text-light-on-surface dark:text-dark-on-surface px-4 py-4 md:px-8 lg:py-6">
      <main className="w-full max-w-5xl mx-auto grid grid-cols-1 lg:grid-cols-12 gap-6 lg:gap-10 items-center animate-surface-enter">
        {/* Left Showcase Column (Compact Instagram / Facebook Visual Collage) */}
        <section
          aria-label="Ezeyway community highlights"
          className="lg:col-span-7 flex flex-col gap-3.5"
        >
          {/* Brand Logo + Concise Headline */}
          <div className="flex flex-col items-center lg:items-start text-center lg:text-left gap-2">
            <div className="inline-flex items-center justify-center bg-brand-purple px-3 py-1.5 rounded-lg shadow-sm">
              <img
                src="/assets/aistudio/image_2da5b144.png"
                alt="Ezeyway"
                className="h-6 w-auto object-contain"
              />
            </div>
            <h1 className="font-headline text-headline-md lg:text-[28px] lg:leading-[34px] text-light-on-surface dark:text-dark-on-surface text-balance max-w-md">
              Everyday moments &amp;{' '}
              <span className="text-light-primary dark:text-dark-primary">
                local market drops
              </span>
            </h1>
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant text-pretty max-w-md">
              Discover nearby cafes, claim 2-for-1 counter perks, and collect QR loyalty stamps.
            </p>
          </div>

          {/* Mobile Compact 3-Up Photo Strip */}
          <div className="grid grid-cols-3 gap-2 lg:hidden">
            <div className="relative h-24 rounded-xl overflow-hidden shadow-sm">
              <SmartImage
                src={DESIGN_IMAGES.loginStoryMarket}
                alt="Local artisan bakery stall"
                className="w-full h-full object-cover"
              />
              <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-black/80 via-black/30 to-transparent p-1.5">
                <p className="text-[11px] text-white font-semibold truncate">
                  Artisan Stalls
                </p>
              </div>
            </div>
            <div className="relative h-24 rounded-xl overflow-hidden shadow-sm">
              <SmartImage
                src={DESIGN_IMAGES.loginStoryCafe}
                alt="Friends enjoying coffee and pastries"
                className="w-full h-full object-cover"
              />
              <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-black/80 via-black/30 to-transparent p-1.5">
                <p className="text-[11px] text-white font-semibold truncate">
                  2-for-1 Perks
                </p>
              </div>
            </div>
            <div className="relative h-24 rounded-xl overflow-hidden shadow-sm">
              <SmartImage
                src={DESIGN_IMAGES.loginStoryQr}
                alt="Customer scanning counter QR code"
                className="w-full h-full object-cover"
              />
              <div className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-black/80 via-black/30 to-transparent p-1.5">
                <p className="text-[11px] text-white font-semibold truncate">
                  Instant QR
                </p>
              </div>
            </div>
          </div>

          {/* Desktop Compact Overlapping Instagram-Style Photo Stack */}
          <div className="hidden lg:flex items-center justify-center py-1">
            <div className="relative w-full max-w-md h-[244px]">
              {/* Left Tilted Story Card */}
              <article className="absolute left-3 top-3 w-40 h-56 rounded-2xl overflow-hidden shadow-md -rotate-6 border-2 border-light-surface-container-lowest dark:border-dark-surface-container transition-transform duration-200 hover:-rotate-3 hover:z-20">
                <SmartImage
                  src={DESIGN_IMAGES.loginStoryMarket}
                  alt="Artisan sourdough stall at local market"
                  className="w-full h-full object-cover"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/85 via-black/20 to-transparent flex flex-col justify-end p-2.5">
                  <div className="flex items-center gap-1.5">
                    <SmartImage
                      src={DESIGN_IMAGES.marketBakery}
                      alt="Roast & Crumb Bakery"
                      className="w-6 h-6 rounded-full object-cover border border-white/80 shrink-0"
                    />
                    <div className="min-w-0">
                      <p className="text-[11px] font-semibold text-white truncate">
                        Roast &amp; Crumb
                      </p>
                      <p className="text-[10px] text-white/80 truncate">
                        30% off bake
                      </p>
                    </div>
                  </div>
                </div>
              </article>

              {/* Right Tilted Story Card */}
              <article className="absolute right-3 top-4 w-40 h-56 rounded-2xl overflow-hidden shadow-md rotate-6 border-2 border-light-surface-container-lowest dark:border-dark-surface-container transition-transform duration-200 hover:rotate-3 hover:z-20">
                <SmartImage
                  src={DESIGN_IMAGES.loginStoryQr}
                  alt="Scanning wooden counter QR standee at cafe"
                  className="w-full h-full object-cover"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/85 via-black/20 to-transparent flex flex-col justify-end p-2.5">
                  <div className="flex items-center gap-1.5">
                    <SmartImage
                      src={DESIGN_IMAGES.marketMatcha}
                      alt="Kanso Matcha Bar"
                      className="w-6 h-6 rounded-full object-cover border border-white/80 shrink-0"
                    />
                    <div className="min-w-0">
                      <p className="text-[11px] font-semibold text-white truncate">
                        Kanso Matcha
                      </p>
                      <p className="text-[10px] text-white/80 truncate">
                        Scan counter QR
                      </p>
                    </div>
                  </div>
                </div>
              </article>

              {/* Center Focal Story Card */}
              <article className="absolute left-1/2 -translate-x-1/2 top-0 z-10 w-44 h-60 rounded-2xl overflow-hidden shadow-xl border-4 border-light-surface-container-lowest dark:border-dark-surface-container-low transition-transform duration-200 hover:scale-[1.02]">
                <SmartImage
                  src={DESIGN_IMAGES.loginStoryCafe}
                  alt="Friends enjoying neighborhood cafe pastries"
                  className="w-full h-full object-cover"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/85 via-black/20 to-transparent flex flex-col justify-end p-3">
                  <div className="flex items-center gap-2">
                    <SmartImage
                      src={DESIGN_IMAGES.avatarMaya}
                      alt="Maya Kapoor"
                      className="w-7 h-7 rounded-full object-cover border-2 border-white shrink-0"
                    />
                    <div className="min-w-0">
                      <p className="text-[11px] font-semibold text-white truncate">
                        Maya Kapoor · @mayak
                      </p>
                      <p className="text-[10px] text-white/85 truncate">
                        2-for-1 Matcha · Downtown
                      </p>
                    </div>
                  </div>
                </div>
              </article>
            </div>
          </div>

          {/* Community Proof Strip */}
          <div className="hidden lg:flex items-center gap-2.5 text-light-on-surface-variant dark:text-dark-on-surface-variant">
            <div className="flex -space-x-2 shrink-0">
              <SmartImage
                src={DESIGN_IMAGES.avatarMaya}
                alt="Community member Maya"
                className="w-7 h-7 rounded-full object-cover ring-2 ring-light-surface dark:ring-dark-surface"
              />
              <SmartImage
                src={DESIGN_IMAGES.marketBakery}
                alt="Roast & Crumb storefront"
                className="w-7 h-7 rounded-full object-cover ring-2 ring-light-surface dark:ring-dark-surface"
              />
              <SmartImage
                src={DESIGN_IMAGES.marketMatcha}
                alt="Kanso Matcha Bar"
                className="w-7 h-7 rounded-full object-cover ring-2 ring-light-surface dark:ring-dark-surface"
              />
              <SmartImage
                src={DESIGN_IMAGES.offerCroissant}
                alt="Fresh croissants"
                className="w-7 h-7 rounded-full object-cover ring-2 ring-light-surface dark:ring-dark-surface"
              />
            </div>
            <p className="text-label-sm">
              Trusted by local shoppers &amp; verified storefronts across Downtown District
            </p>
          </div>
        </section>

        {/* Right Auth Column */}
        <section
          aria-label="Account sign in"
          className="lg:col-span-5 w-full max-w-sm mx-auto flex flex-col gap-2.5"
        >
          {/* Main Auth Card */}
          <form
            onSubmit={handleSubmit}
            aria-label="Phone and MPIN login"
            className="rounded-2xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-5 shadow-sm flex flex-col gap-3"
          >
            <div className="flex flex-col gap-0.5">
              <h2 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface text-balance">
                {mode === 'signin' ? 'Sign in to Ezeyway' : 'Join Ezeyway'}
              </h2>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant text-pretty">
                {mode === 'signin'
                  ? 'Enter your mobile number and 4-digit MPIN.'
                  : 'Set up your phone number and 4-digit MPIN.'}
              </p>
            </div>

            {/* Role Toggle */}
            <div className="grid grid-cols-2 p-1 rounded-full bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant">
              <button
                type="button"
                aria-pressed={role === 'user'}
                onClick={() => setRole('user')}
                className={`py-1.5 rounded-full text-label-sm transition-colors duration-120 ${
                  role === 'user'
                    ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary font-semibold'
                    : 'text-light-on-surface-variant dark:text-dark-on-surface-variant hover:text-light-on-surface dark:hover:text-dark-on-surface'
                }`}
              >
                User
              </button>
              <button
                type="button"
                aria-pressed={role === 'business'}
                onClick={() => setRole('business')}
                className={`py-1.5 rounded-full text-label-sm transition-colors duration-120 ${
                  role === 'business'
                    ? 'bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary font-semibold'
                    : 'text-light-on-surface-variant dark:text-dark-on-surface-variant hover:text-light-on-surface dark:hover:text-dark-on-surface'
                }`}
              >
                Business
              </button>
            </div>

            {mode === 'signup' && (
              <label className="flex flex-col gap-1">
                <span className="text-label-sm font-semibold text-light-on-surface dark:text-dark-on-surface">
                  Your name
                </span>
                <input
                  type="text"
                  value={name}
                  onChange={(e) => {
                    setName(e.target.value);
                    setError('');
                  }}
                  placeholder="Maya Kapoor"
                  className="w-full rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 text-body-md text-light-on-surface dark:text-dark-on-surface focus:border-light-primary focus:ring-0"
                />
              </label>
            )}

            {/* Mobile Number Input */}
            <div className="flex flex-col gap-1">
              <label
                htmlFor="phone-input"
                className="text-label-sm font-semibold text-light-on-surface dark:text-dark-on-surface"
              >
                Mobile number
              </label>
              <div className="flex items-center gap-2">
                <select
                  aria-label="Country code"
                  value={countryCode}
                  onChange={(e) => setCountryCode(e.target.value)}
                  className="w-20 rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-2 py-2 font-mono text-mono-md text-light-on-surface dark:text-dark-on-surface tabular-nums focus:border-light-primary focus:ring-0"
                >
                  <option value="+1">+1</option>
                  <option value="+44">+44</option>
                  <option value="+91">+91</option>
                </select>
                <input
                  id="phone-input"
                  type="tel"
                  inputMode="numeric"
                  value={phone}
                  onChange={(e) => {
                    setPhone(e.target.value);
                    setError('');
                  }}
                  placeholder="Phone number"
                  className="flex-1 min-w-0 rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant px-3 py-2 font-mono text-mono-md text-light-on-surface dark:text-dark-on-surface tabular-nums focus:border-light-primary focus:ring-0"
                />
              </div>
            </div>

            {/* 4-Digit MPIN Input */}
            <div className="flex flex-col gap-1">
              <div className="flex items-center justify-between">
                <span className="text-label-sm font-semibold text-light-on-surface dark:text-dark-on-surface">
                  4-digit MPIN
                </span>
                <div className="flex items-center gap-3">
                  <button
                    type="button"
                    onClick={() => setShowMpin((v) => !v)}
                    className="inline-flex items-center gap-1 text-label-sm text-light-primary dark:text-dark-primary hover:underline"
                  >
                    <Icon name={showMpin ? 'visibility_off' : 'visibility'} className="text-label-lg" />
                    <span>{showMpin ? 'Hide' : 'Show'}</span>
                  </button>
                  {mode === 'signin' && (
                    <button
                      type="button"
                      onClick={() => setForgotOpen(true)}
                      className="text-label-sm text-light-primary dark:text-dark-primary hover:underline"
                    >
                      Forgot MPIN?
                    </button>
                  )}
                </div>
              </div>

              <div className="grid grid-cols-4 gap-2">
                {digits.map((digit, i) => (
                  <input
                    key={i}
                    ref={(el) => {
                      refs.current[i] = el;
                    }}
                    type={showMpin ? 'text' : 'password'}
                    inputMode="numeric"
                    maxLength={1}
                    value={digit}
                    aria-label={`MPIN digit ${i + 1}`}
                    onChange={(e) => handleDigitChange(i, e.target.value)}
                    onKeyDown={(e) => handleDigitKeyDown(i, e)}
                    className="h-10 text-center rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant dark:border-dark-outline-variant font-mono text-title-md text-light-on-surface dark:text-dark-on-surface tabular-nums focus:border-light-primary focus:ring-0"
                  />
                ))}
              </div>
            </div>

            {error && (
              <p
                role="alert"
                className="rounded-md bg-light-error-container dark:bg-dark-error-container text-light-on-error-container dark:text-dark-on-error-container px-3 py-1.5 text-label-sm"
              >
                {error}
              </p>
            )}

            <button
              type="submit"
              className="w-full inline-flex items-center justify-center gap-2 px-5 py-2.5 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-lg hover:bg-light-primary-container transition-colors duration-120 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-light-primary"
            >
              <span>{mode === 'signin' ? 'Sign In with MPIN' : 'Create Account'}</span>
            </button>
          </form>

          {/* Secondary Switch-Mode Card (Instagram / Facebook style) */}
          <footer className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant px-5 py-3 text-center">
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant">
              {mode === 'signin' ? 'New to Ezeyway? ' : 'Already have an account? '}
              <button
                type="button"
                onClick={() => {
                  setMode(mode === 'signin' ? 'signup' : 'signin');
                  setError('');
                }}
                className="text-label-lg text-light-primary dark:text-dark-primary hover:underline"
              >
                {mode === 'signin' ? 'Create account' : 'Sign in'}
              </button>
            </p>
          </footer>
        </section>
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
            className="w-full max-w-sm rounded-2xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-6 flex flex-col gap-4"
          >
            <div className="flex items-start justify-between gap-2">
              <h2 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface">
                Reset your 4-digit MPIN
              </h2>
              <button
                type="button"
                aria-label="Close"
                onClick={() => setForgotOpen(false)}
                className="text-light-on-surface-variant hover:text-light-on-surface"
              >
                <Icon name="close" className="text-title-md" />
              </button>
            </div>
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant">
              We can reset the demo MPIN on <span className="font-mono text-light-primary dark:text-dark-primary">{countryCode} {phone}</span> back to <span className="font-mono font-semibold">4829</span>.
            </p>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={() => setForgotOpen(false)}
                className="flex-1 py-2.5 rounded-md bg-light-surface-container-low dark:bg-dark-surface-container text-light-on-surface dark:text-dark-on-surface text-label-lg"
              >
                Cancel
              </button>
              <button
                type="button"
                onClick={() => {
                  setDigits(['4', '8', '2', '9']);
                  setShowMpin(true);
                  setForgotOpen(false);
                  pushToast('MPIN reset to 4829', 'success');
                }}
                className="flex-1 py-2.5 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-lg"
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
