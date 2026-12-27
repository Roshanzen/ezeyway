import React, { useEffect, useState } from 'react';
import {
  MapPin,
  QrCode,
  ShieldCheck,
  Smartphone,
  Moon,
  Sun,
  ArrowRight,
  Sparkles,
} from 'lucide-react';
import { InteractiveGeoSimulator } from './showcase/InteractiveGeoSimulator';
import { InteractiveWorkflowDemos } from './showcase/InteractiveWorkflowDemos';
import { ArchitectureAndAppsSection } from './showcase/ArchitectureAndAppsSection';
import { LegalAndDeletionModal, type LegalDocType } from './showcase/LegalAndDeletionModal';
import { SHOWCASE_MEDIA } from './showcase/showcaseData';

export default function App() {
  const [darkMode, setDarkMode] = useState(false);
  const [legalDoc, setLegalDoc] = useState<LegalDocType>(null);

  useEffect(() => {
    document.documentElement.classList.toggle('dark', darkMode);
  }, [darkMode]);

  return (
    <div className="min-h-screen bg-[#F7F6FA] dark:bg-[#0F101C] text-[#181326] dark:text-[#F8FAFC] transition-colors">
      {/* Public Showcase Navbar — zero vendor login or portal links */}
      <header className="sticky top-0 z-40 bg-[#5B1EE6]/95 backdrop-blur-md text-white border-b border-white/10">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
          <a href="#top" className="flex items-center gap-2.5 shrink-0">
            <span className="w-8 h-8 rounded-full bg-white text-[#5B1EE6] flex items-center justify-center font-['Outfit'] font-extrabold text-sm">
              E
            </span>
            <span className="font-['Outfit'] font-extrabold tracking-wider text-lg">
              EZEYWAY
            </span>
          </a>

          <nav aria-label="Primary" className="hidden md:flex items-center gap-6 text-sm font-semibold text-white/90">
            <a href="#discover" className="hover:text-white transition-colors">GPS Demo</a>
            <a href="#workflow" className="hover:text-white transition-colors">QR Workflow</a>
            <a href="#architecture" className="hover:text-white transition-colors">Architecture</a>
            <a href="#onboarding" className="hover:text-white transition-colors">Merchants</a>
            <a href="#apps" className="hover:text-white transition-colors">Apps</a>
          </nav>

          <div className="flex items-center gap-2.5">
            <button
              type="button"
              onClick={() => setDarkMode((v) => !v)}
              aria-label={darkMode ? 'Switch to light theme' : 'Switch to dark theme'}
              className="w-9 h-9 rounded-full bg-white/15 hover:bg-white/25 border border-white/25 flex items-center justify-center transition-colors"
            >
              {darkMode ? <Sun className="w-4 h-4" /> : <Moon className="w-4 h-4" />}
            </button>
            <a
              href="#apps"
              className="hidden sm:inline-flex items-center gap-1.5 px-4 py-2 rounded-full bg-white text-[#5B1EE6] text-xs font-extrabold hover:bg-[#EFE9FE] transition-colors"
            >
              <Smartphone className="w-3.5 h-3.5" />
              <span>Get Mobile Apps</span>
            </a>
          </div>
        </div>
      </header>

      {/* Hero Section */}
      <main id="top">
        <section className="relative overflow-hidden bg-gradient-to-br from-[#161426] via-[#271452] to-[#5B1EE6] text-white py-16 sm:py-24 px-4 sm:px-6 lg:px-8">
          <div className="absolute -top-28 -right-28 w-96 h-96 rounded-full bg-[#7C3AED]/30 blur-3xl pointer-events-none" />
          <div className="absolute -bottom-24 -left-24 w-80 h-80 rounded-full bg-[#22C55E]/15 blur-3xl pointer-events-none" />

          <div className="relative max-w-7xl mx-auto grid grid-cols-1 lg:grid-cols-12 gap-12 items-center">
            <div className="lg:col-span-7 animate-fade-up">
              <span className="inline-flex items-center gap-2 px-3.5 py-1.5 rounded-full bg-white/12 border border-white/20 text-xs font-bold mb-6">
                <Sparkles className="w-3.5 h-3.5 text-[#22C55E]" />
                Public System Showcase · Nepal Hyperlocal Commerce
              </span>
              <h1 className="font-['Outfit'] text-4xl sm:text-5xl lg:text-6xl font-extrabold tracking-tight leading-[1.08]">
                Local Flash Deals,{' '}
                <span className="text-[#C4B5FD]">Real GPS Discovery</span> &amp; Verified QR Trust.
              </h1>
              <p className="mt-5 text-base sm:text-lg text-[#E2E8F0] max-w-2xl leading-relaxed">
                EZEYWAY connects neighborhood shoppers and merchants through two dedicated Kotlin
                Multiplatform mobile apps powered by Django REST and MySQL. Explore live simulations
                of radius filtering, flash-deal claiming, single-use QR redemption, and verified reviews.
              </p>

              <div className="mt-8 flex flex-wrap items-center gap-3.5">
                <a
                  href="#discover"
                  className="inline-flex items-center gap-2 px-6 py-3.5 rounded-full bg-white text-[#5B1EE6] text-sm font-extrabold shadow-lg hover:bg-[#EFE9FE] transition-colors"
                >
                  <span>Try Interactive GPS Demo</span>
                  <ArrowRight className="w-4 h-4" />
                </a>
                <a
                  href="#architecture"
                  className="inline-flex items-center gap-2 px-6 py-3.5 rounded-full bg-white/12 border border-white/25 text-white text-sm font-bold hover:bg-white/20 transition-colors"
                >
                  Explore Architecture
                </a>
              </div>

              <div className="mt-10 grid grid-cols-3 gap-4 max-w-lg pt-6 border-t border-white/15">
                <div>
                  <p className="font-['Outfit'] text-xl sm:text-2xl font-extrabold">1–5 km</p>
                  <p className="text-xs text-[#CBD5E1]">Haversine GPS radius</p>
                </div>
                <div>
                  <p className="font-['Outfit'] text-xl sm:text-2xl font-extrabold">1× QR</p>
                  <p className="text-xs text-[#CBD5E1]">Counter verification</p>
                </div>
                <div>
                  <p className="font-['Outfit'] text-xl sm:text-2xl font-extrabold">2 Apps</p>
                  <p className="text-xs text-[#CBD5E1]">Customer &amp; Merchant</p>
                </div>
              </div>
            </div>

            {/* Hero Visual Preview Stack */}
            <div className="lg:col-span-5 grid grid-cols-2 gap-4">
              <div className="rounded-2xl overflow-hidden border border-white/15 bg-white/10 backdrop-blur-sm shadow-xl">
                <img
                  src={SHOWCASE_MEDIA.croissant}
                  alt="Sample flash bakery offer"
                  className="w-full h-44 object-cover"
                />
                <div className="p-3.5">
                  <div className="flex items-center justify-between gap-1 mb-1">
                    <span className="text-[11px] font-bold text-[#C4B5FD]">Thamel · 0.4 km</span>
                    <span className="px-2 py-0.5 rounded-full bg-[#E11D48] text-white text-[10px] font-extrabold">
                      30% OFF
                    </span>
                  </div>
                  <p className="text-sm font-bold truncate">Croissant &amp; Chiya Box</p>
                </div>
              </div>

              <div className="rounded-2xl overflow-hidden border border-white/15 bg-white/10 backdrop-blur-sm shadow-xl mt-6">
                <img
                  src={SHOWCASE_MEDIA.matcha}
                  alt="Sample tea and matcha deal"
                  className="w-full h-44 object-cover"
                />
                <div className="p-3.5">
                  <div className="flex items-center justify-between gap-1 mb-1">
                    <span className="text-[11px] font-bold text-[#C4B5FD]">Lazimpat · 0.8 km</span>
                    <span className="px-2 py-0.5 rounded-full bg-[#E11D48] text-white text-[10px] font-extrabold">
                      BOGO
                    </span>
                  </div>
                  <p className="text-sm font-bold truncate">Iced Matcha Latte</p>
                </div>
              </div>

              <div className="col-span-2 rounded-2xl bg-[#161426]/90 border border-white/15 p-4 flex items-center justify-between gap-3">
                <div className="flex items-center gap-3">
                  <div className="w-10 h-10 rounded-full bg-[#143D30] flex items-center justify-center shrink-0">
                    <ShieldCheck className="w-5 h-5 text-[#22C55E]" />
                  </div>
                  <div>
                    <p className="text-sm font-bold">Verified In-Store Redemption</p>
                    <p className="text-xs text-[#A09CB5]">Illustrative preview — no live backend calls</p>
                  </div>
                </div>
                <div className="flex items-center gap-1.5 text-xs font-bold text-[#C4B5FD] shrink-0">
                  <MapPin className="w-3.5 h-3.5" />
                  <QrCode className="w-3.5 h-3.5" />
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Interactive GPS Discovery Simulator */}
        <InteractiveGeoSimulator />

        {/* Interactive Customer & Merchant Workflow Demos */}
        <InteractiveWorkflowDemos />

        {/* Architecture, Security, Onboarding & App Downloads */}
        <ArchitectureAndAppsSection />
      </main>

      {/* Public Showcase Footer */}
      <footer className="bg-[#161426] text-white border-t border-white/10 py-10 px-4 sm:px-6 lg:px-8">
        <div className="max-w-7xl mx-auto flex flex-col md:flex-row items-start md:items-center justify-between gap-6">
          <div>
            <div className="flex items-center gap-2 mb-2">
              <span className="w-7 h-7 rounded-full bg-[#5B1EE6] text-white flex items-center justify-center font-['Outfit'] font-extrabold text-xs">
                E
              </span>
              <span className="font-['Outfit'] font-extrabold tracking-wider text-base">
                EZEYWAY
              </span>
            </div>
            <p className="text-xs text-[#A09CB5] max-w-md">
              Public System Showcase Website. All interactive demos use illustrative sample data only
              and do not connect to production inventory, orders, or customer accounts.
            </p>
          </div>
          <div className="flex flex-wrap gap-5 text-xs font-semibold text-[#CBD5E1]">
            <a href="#discover" className="hover:text-white">GPS Demo</a>
            <a href="#workflow" className="hover:text-white">QR Workflow</a>
            <a href="#architecture" className="hover:text-white">Architecture</a>
            <a href="#onboarding" className="hover:text-white">Merchant Onboarding</a>
            <a href="#apps" className="hover:text-white">Mobile Apps</a>
            <button type="button" onClick={() => setLegalDoc('privacy')} className="hover:text-white">
              Privacy Policy
            </button>
            <button type="button" onClick={() => setLegalDoc('terms')} className="hover:text-white">
              Terms &amp; Conditions
            </button>
            <button type="button" onClick={() => setLegalDoc('deletion')} className="hover:text-white">
              Account Deletion
            </button>
          </div>
        </div>
      </footer>

      <LegalAndDeletionModal docType={legalDoc} onClose={() => setLegalDoc(null)} />
    </div>
  );
}
