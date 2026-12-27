import React from 'react';
import {
  ShieldCheck,
  Database,
  Smartphone,
  Store,
  Download,
  CheckCircle2,
  Layers,
} from 'lucide-react';
import {
  ARCHITECTURE_LAYERS,
  SECURITY_HIGHLIGHTS,
  MERCHANT_ONBOARDING_STEPS,
} from './showcaseData';

export function ArchitectureAndAppsSection() {
  return (
    <>
      {/* System Architecture & Security */}
      <section id="architecture" className="scroll-mt-20 py-16 md:py-24 px-4 sm:px-6 lg:px-8">
        <div className="max-w-7xl mx-auto">
          <div className="max-w-2xl mb-10">
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#EFE9FE] dark:bg-[#2E2252] text-[#5B1EE6] dark:text-[#A78BFA] text-xs font-bold mb-3">
              <Layers className="w-3.5 h-3.5" />
              System Architecture &amp; Security
            </span>
            <h2 className="font-['Outfit'] text-3xl md:text-4xl font-bold text-[#181326] dark:text-white tracking-tight">
              Built for Clean Separation &amp; Data Integrity
            </h2>
            <p className="mt-2 text-[#6B667A] dark:text-[#A09CB5]">
              Customer and Merchant operations run exclusively in dedicated Kotlin Multiplatform mobile
              apps backed by Django REST and MySQL. This public website exists purely to showcase and
              demonstrate the platform.
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-5 mb-12">
            {ARCHITECTURE_LAYERS.map((layer) => (
              <div
                key={layer.tag}
                className="rounded-2xl bg-white dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] p-5 shadow-xs hover:border-[#5B1EE6] transition-colors flex flex-col gap-2"
              >
                <span
                  className="self-start px-2.5 py-1 rounded-full text-white text-xs font-mono font-bold"
                  style={{ backgroundColor: layer.accent }}
                >
                  {layer.tag}
                </span>
                <h3 className="font-['Outfit'] text-lg font-bold text-[#181326] dark:text-white mt-1">
                  {layer.title}
                </h3>
                <p className="text-xs font-semibold text-[#5B1EE6] dark:text-[#A78BFA]">
                  {layer.stack}
                </p>
                <p className="text-sm text-[#6B667A] dark:text-[#A09CB5] leading-relaxed">
                  {layer.description}
                </p>
              </div>
            ))}
          </div>

          <div className="rounded-3xl bg-[#161426] text-white p-6 sm:p-10">
            <div className="flex items-center gap-2 text-[#22C55E] text-xs font-bold uppercase tracking-wider mb-3">
              <ShieldCheck className="w-4 h-4" />
              Security &amp; Reliability Principles
            </div>
            <h3 className="font-['Outfit'] text-2xl sm:text-3xl font-bold mb-8">
              Real Transactions, Real Coordinates, Zero Shortcuts
            </h3>
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-6">
              {SECURITY_HIGHLIGHTS.map((item) => (
                <div key={item.title} className="rounded-2xl bg-white/5 border border-white/10 p-5">
                  <Database className="w-5 h-5 text-[#A78BFA] mb-3" />
                  <h4 className="font-bold text-base mb-1.5">{item.title}</h4>
                  <p className="text-xs text-[#CBD5E1] leading-relaxed">{item.description}</p>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Merchant Onboarding Explanation */}
      <section
        id="onboarding"
        className="scroll-mt-20 py-16 md:py-24 px-4 sm:px-6 lg:px-8 bg-white dark:bg-[#141524] border-y border-[#E5E1EE] dark:border-[#2F2D45]"
      >
        <div className="max-w-7xl mx-auto">
          <div className="max-w-2xl mb-10">
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#EFE9FE] dark:bg-[#2E2252] text-[#5B1EE6] dark:text-[#A78BFA] text-xs font-bold mb-3">
              <Store className="w-3.5 h-3.5" />
              Merchant Onboarding (Mobile App Only)
            </span>
            <h2 className="font-['Outfit'] text-3xl md:text-4xl font-bold text-[#181326] dark:text-white tracking-tight">
              How Local Stores Go Live on EZEYWAY
            </h2>
            <p className="mt-2 text-[#6B667A] dark:text-[#A09CB5]">
              Store onboarding, flash-offer publishing, and counter QR verification happen exclusively
              inside the standalone EZEYWAY Merchant mobile app (<code className="font-mono text-[#5B1EE6]">vendorApp/</code>).
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-5">
            {MERCHANT_ONBOARDING_STEPS.map((item) => (
              <div
                key={item.step}
                className="rounded-2xl bg-[#F7F6FA] dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] p-5 flex flex-col gap-3"
              >
                <span className="font-['Outfit'] text-2xl font-extrabold text-[#5B1EE6] dark:text-[#A78BFA]">
                  {item.step}
                </span>
                <h3 className="font-['Outfit'] text-lg font-bold text-[#181326] dark:text-white">
                  {item.title}
                </h3>
                <p className="text-sm text-[#6B667A] dark:text-[#A09CB5] leading-relaxed">
                  {item.detail}
                </p>
              </div>
            ))}
          </div>
        </div>
      </section>

      {/* Mobile App Download Section */}
      <section id="apps" className="scroll-mt-20 py-16 md:py-24 px-4 sm:px-6 lg:px-8">
        <div className="max-w-7xl mx-auto">
          <div className="text-center max-w-2xl mx-auto mb-12">
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-[#EFE9FE] dark:bg-[#2E2252] text-[#5B1EE6] dark:text-[#A78BFA] text-xs font-bold mb-3">
              <Download className="w-3.5 h-3.5" />
              Get the Mobile Apps
            </span>
            <h2 className="font-['Outfit'] text-3xl md:text-4xl font-bold text-[#181326] dark:text-white tracking-tight">
              Two Focused Mobile Apps. One Shared Backend.
            </h2>
            <p className="mt-2 text-[#6B667A] dark:text-[#A09CB5]">
              Shoppers and merchants each get a clean, purpose-built native Kotlin Multiplatform app for
              Android and iOS.
            </p>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            {/* Customer App Card */}
            <div className="rounded-3xl bg-white dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] p-8 shadow-sm flex flex-col gap-5">
              <div className="flex items-center gap-4">
                <div className="w-14 h-14 rounded-2xl bg-[#5B1EE6] text-white flex items-center justify-center shadow-md shadow-[#5B1EE6]/25">
                  <Smartphone className="w-7 h-7" />
                </div>
                <div>
                  <span className="text-xs font-mono font-bold text-[#5B1EE6] dark:text-[#A78BFA]">
                    userApp/ · Kotlin Multiplatform
                  </span>
                  <h3 className="font-['Outfit'] text-2xl font-bold text-[#181326] dark:text-white">
                    EZEYWAY Customer App
                  </h3>
                </div>
              </div>
              <ul className="space-y-2.5 text-sm text-[#6B667A] dark:text-[#A09CB5]">
                {[
                  'GPS-based hyperlocal flash deals within 1–10 km',
                  'Real interactive Kathmandu Valley street map',
                  'Instant QR voucher claims & live countdown timers',
                  'Verified-purchase ratings & saved deals',
                ].map((pt) => (
                  <li key={pt} className="flex items-start gap-2">
                    <CheckCircle2 className="w-4 h-4 text-[#22C55E] shrink-0 mt-0.5" />
                    <span>{pt}</span>
                  </li>
                ))}
              </ul>
              <div className="flex flex-wrap gap-3 pt-2">
                <span className="inline-flex items-center gap-2 px-5 py-2.5 rounded-full bg-[#5B1EE6] text-white text-sm font-bold">
                  Android APK · Coming Soon
                </span>
                <span className="inline-flex items-center gap-2 px-5 py-2.5 rounded-full border border-[#E5E1EE] dark:border-[#2F2D45] text-[#181326] dark:text-white text-sm font-bold">
                  iOS App · Coming Soon
                </span>
              </div>
            </div>

            {/* Merchant App Card */}
            <div className="rounded-3xl bg-[#161426] text-white border border-white/10 p-8 shadow-md flex flex-col gap-5">
              <div className="flex items-center gap-4">
                <div className="w-14 h-14 rounded-2xl bg-[#5B1EE6] text-white flex items-center justify-center shadow-md">
                  <Store className="w-7 h-7" />
                </div>
                <div>
                  <span className="text-xs font-mono font-bold text-[#A78BFA]">
                    vendorApp/ · Kotlin Multiplatform
                  </span>
                  <h3 className="font-['Outfit'] text-2xl font-bold">
                    EZEYWAY Merchant App
                  </h3>
                </div>
              </div>
              <ul className="space-y-2.5 text-sm text-[#CBD5E1]">
                {[
                  '1-tap Flash Offer publisher with auto QR #EZ- codes',
                  'Interactive storefront GPS pin-dropper & 3 km reach preview',
                  'Single-use counter QR verification scanner',
                  'Live redemption metrics & open/paused store controls',
                ].map((pt) => (
                  <li key={pt} className="flex items-start gap-2">
                    <CheckCircle2 className="w-4 h-4 text-[#22C55E] shrink-0 mt-0.5" />
                    <span>{pt}</span>
                  </li>
                ))}
              </ul>
              <div className="flex flex-wrap gap-3 pt-2">
                <span className="inline-flex items-center gap-2 px-5 py-2.5 rounded-full bg-white text-[#161426] text-sm font-bold">
                  Android APK · Coming Soon
                </span>
                <span className="inline-flex items-center gap-2 px-5 py-2.5 rounded-full border border-white/25 text-white text-sm font-bold">
                  iOS App · Coming Soon
                </span>
              </div>
            </div>
          </div>
        </div>
      </section>
    </>
  );
}
