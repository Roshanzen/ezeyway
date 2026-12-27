import React, { useState } from 'react';
import { useApp } from '../state/AppContext';
import { DESIGN_IMAGES } from '../data/seedData';
import type { ScreenId } from '../types';
import { Icon } from './Icon';
import { SmartImage } from './SmartImage';
import { MerchantQrModal } from './MerchantQrModal';

interface ShellLayoutProps {
  children: React.ReactNode;
  activeTab: ScreenId;
  onOpenScanner?: () => void;
}

interface NavItem {
  id: ScreenId;
  label: string;
  icon: string;
  action?: () => void;
}

export function ShellLayout({ children, activeTab }: ShellLayoutProps) {
  const {
    state,
    navigate,
    signOut,
    setMerchantScannerOpen,
  } = useApp();

  const [notifOpen, setNotifOpen] = useState(false);
  const [hasUnread, setHasUnread] = useState(true);

  const bizMobileNav: NavItem[] = [
    { id: 'biz_insights', label: 'Dashboard', icon: 'dashboard' },
    { id: 'biz_offers', label: 'My Offers', icon: 'local_offer' },
    {
      id: 'biz_qr_poster',
      label: 'Scan QR',
      icon: 'qr_code_scanner',
      action: () => setMerchantScannerOpen(true),
    },
    { id: 'biz_profile', label: 'Store Settings', icon: 'tune' },
  ];

  const bizSidebarItems: NavItem[] = [
    { id: 'biz_insights', label: 'Dashboard', icon: 'dashboard' },
    { id: 'biz_offers', label: 'My Offers', icon: 'local_offer' },
    { id: 'biz_studio', label: 'Create Offer', icon: 'add_circle' },
    { id: 'biz_reviews', label: 'QR Reviews', icon: 'rate_review' },
    { id: 'biz_profile', label: 'Store Settings', icon: 'tune' },
  ];

  return (
    <div className="min-h-screen flex flex-col bg-[#F7F6FA] dark:bg-[#0F101C] text-[#181326] dark:text-[#F8FAFC] pb-24 md:pb-10">
      <header className="sticky top-0 z-30 bg-[#5B1EE6] text-white border-b border-white/10 shadow-sm">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 h-15 flex items-center justify-between gap-2">
          <div className="flex items-center gap-2.5 min-w-0">
            <button
              type="button"
              onClick={() => navigate('biz_insights')}
              aria-label="EZEYWAY Vendor Portal home"
              className="font-headline font-extrabold text-white text-lg sm:text-xl tracking-wider whitespace-nowrap shrink-0"
            >
              EZEYWAY
            </button>
            <span className="hidden sm:inline-flex items-center px-2.5 py-0.5 rounded-full bg-white/15 border border-white/25 text-[11px] font-bold tracking-wide text-white">
              VENDOR PORTAL
            </span>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <button
              type="button"
              onClick={() => setMerchantScannerOpen(true)}
              className="hidden sm:inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full bg-white/15 hover:bg-white/25 border border-white/25 text-xs font-bold text-white transition-colors"
            >
              <Icon name="qr_code_scanner" className="text-[16px]" />
              <span>Scan Customer QR</span>
            </button>

            <div className="relative">
              <button
                type="button"
                aria-label="Notifications"
                onClick={() => {
                  setHasUnread(false);
                  setNotifOpen((v) => !v);
                }}
                className="relative inline-flex items-center justify-center w-9 h-9 rounded-full bg-white/15 hover:bg-white/25 border border-white/20 text-white transition-colors"
              >
                <Icon name="notifications" className="text-[19px]" />
                {hasUnread && (
                  <span className="absolute top-1.5 right-1.5 w-2 h-2 rounded-full bg-[#EF4444] ring-2 ring-[#5B1EE6]" />
                )}
              </button>

              {notifOpen && (
                <div className="absolute right-0 mt-2 w-72 rounded-2xl bg-white dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] shadow-xl p-3.5 text-[#181326] dark:text-[#F8FAFC] z-40">
                  <div className="flex items-center justify-between pb-2 border-b border-[#E5E1EE] dark:border-[#2F2D45]">
                    <span className="text-label-lg font-bold">Merchant Alerts</span>
                    <button
                      type="button"
                      onClick={() => setNotifOpen(false)}
                      className="text-label-sm text-[#5B1EE6] dark:text-[#A78BFA] font-semibold"
                    >
                      Close
                    </button>
                  </div>
                  <ul className="mt-2.5 flex flex-col gap-2">
                    <li className="text-label-sm text-[#6B667A] dark:text-[#A09CB5]">
                      {state.offers.filter((o) => o.status === 'live').length} active flash offers · {state.offers.reduce((s, o) => s + o.scansToday, 0)} QR scans today.
                    </li>
                    {state.reviews.slice(0, 2).map((rev) => (
                      <li
                        key={rev.id}
                        className="rounded-xl bg-[#F7F6FA] dark:bg-[#0F101C] px-2.5 py-2 text-label-sm"
                      >
                        <span className="font-semibold">{rev.authorName}</span> verified {rev.qrCode} ({rev.timeAgo})
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </div>

            <button
              type="button"
              onClick={signOut}
              className="hidden sm:inline-flex items-center gap-1 px-3 py-1.5 rounded-full bg-white text-[#5B1EE6] text-xs font-bold hover:bg-purple-50 transition-colors"
            >
              <span>Sign Out</span>
            </button>
          </div>
        </div>
      </header>

      <div className="flex-1 w-full max-w-7xl mx-auto px-4 sm:px-6 pt-4 md:pt-6 flex flex-col md:flex-row gap-6">
        <aside
          aria-label="Vendor portal navigation"
          className="hidden md:flex flex-col gap-3 w-64 shrink-0"
        >
          <div className="rounded-2xl bg-[#161426] text-white p-4 flex flex-col gap-3 shadow-sm">
            <div className="flex items-center gap-2.5">
              <SmartImage
                src={state.businessSettings.logoUrl || DESIGN_IMAGES.marketBakery}
                alt={state.businessSettings.businessName}
                className="w-10 h-10 rounded-full object-cover border border-white/20 shrink-0"
              />
              <div className="min-w-0">
                <p className="text-label-lg font-bold truncate">
                  {state.businessSettings.businessName}
                </p>
                <p className="text-label-sm text-slate-300 truncate">
                  {state.businessSettings.district ?? 'Kathmandu'}
                </p>
              </div>
            </div>
            <div className="flex flex-col gap-1">
              {bizSidebarItems.map((item) => {
                const active = activeTab === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => navigate(item.id)}
                    className={`w-full flex items-center gap-2.5 px-3 py-2.5 rounded-xl text-label-lg text-left transition-colors ${
                      active
                        ? 'bg-[#5B1EE6] text-white font-bold'
                        : 'text-slate-300 hover:bg-white/10 hover:text-white'
                    }`}
                  >
                    <Icon name={item.icon} filled={active} className="text-[18px]" />
                    <span className="truncate">{item.label}</span>
                  </button>
                );
              })}
              <button
                type="button"
                onClick={() => setMerchantScannerOpen(true)}
                className="mt-2 w-full flex items-center justify-center gap-2 px-3 py-2.5 rounded-full bg-white text-[#161426] text-label-sm font-bold hover:bg-slate-100"
              >
                <Icon name="qr_code_scanner" className="text-[17px]" />
                <span>Scan Customer QR</span>
              </button>
            </div>
          </div>
        </aside>

        <main className="flex-1 min-w-0 animate-surface-enter">{children}</main>
      </div>

      <nav
        aria-label="Vendor bottom navigation"
        className="md:hidden fixed bottom-0 inset-x-0 z-30 bg-white/95 dark:bg-[#191A2B]/95 backdrop-blur-sm border-t border-[#ECE9F4] dark:border-[#2F2D45] px-2 py-1.5"
      >
        <ul className="grid grid-cols-4 gap-1">
          {bizMobileNav.map((item) => {
            const active = activeTab === item.id;
            return (
              <li key={item.id}>
                <button
                  type="button"
                  aria-current={active ? 'page' : undefined}
                  onClick={() => (item.action ? item.action() : navigate(item.id))}
                  className={`w-full flex flex-col items-center justify-center gap-0.5 py-1.5 rounded-lg min-h-[48px] transition-colors ${
                    active
                      ? 'text-[#5B1EE6] dark:text-[#A78BFA] font-bold'
                      : 'text-[#5F5A6E] dark:text-[#A09CB5]'
                  }`}
                >
                  <Icon name={item.icon} filled={active} className="text-[22px]" />
                  <span className="text-[11px] whitespace-nowrap">{item.label}</span>
                </button>
              </li>
            );
          })}
        </ul>
      </nav>

      <MerchantQrModal />
    </div>
  );
}

interface ContextualHeaderProps {
  title: string;
  backLabel?: string;
  onBack?: () => void;
  right?: React.ReactNode;
}

export function ContextualHeader({
  title,
  backLabel = 'Back',
  onBack,
  right,
}: ContextualHeaderProps) {
  const { goBack } = useApp();
  return (
    <header className="sticky top-0 z-30 bg-[#5B1EE6] text-white border-b border-white/15 shadow-xs">
      <div className="max-w-5xl mx-auto px-4 md:px-6 h-15 flex items-center justify-between gap-2">
        <div className="flex items-center gap-3 min-w-0">
          <button
            type="button"
            aria-label={backLabel}
            onClick={() => (onBack ? onBack() : goBack())}
            className="inline-flex items-center justify-center w-9 h-9 rounded-full bg-white/15 border border-white/25 text-white hover:bg-white/25 transition-colors shrink-0"
          >
            <Icon name="arrow_back" className="text-title-md" />
          </button>
          <h1 className="font-headline text-headline-sm text-white truncate">{title}</h1>
        </div>
        {right && <div className="shrink-0 text-white">{right}</div>}
      </div>
    </header>
  );
}
