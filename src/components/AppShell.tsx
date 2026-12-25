import React from 'react';
import { useApp } from '../state/AppContext';
import type { ScreenId } from '../types';
import { Icon } from './Icon';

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

export function ShellLayout({ children, activeTab, onOpenScanner }: ShellLayoutProps) {
  const { state, setRole, navigate } = useApp();
  const isBusiness = state.role === 'business';

  const userNav: NavItem[] = [
    { id: 'user_feed', label: 'Feed', icon: 'dynamic_feed' },
    { id: 'user_markets', label: 'Markets', icon: 'storefront' },
    {
      id: 'qr_review',
      label: 'Scan QR',
      icon: 'qr_code_scanner',
      action: () => (onOpenScanner ? onOpenScanner() : navigate('qr_review')),
    },
    { id: 'user_profile', label: 'Profile', icon: 'person' },
  ];

  const bizNav: NavItem[] = [
    { id: 'biz_markets', label: 'Markets', icon: 'storefront' },
    { id: 'biz_studio', label: 'Templates', icon: 'dashboard_customize' },
    { id: 'biz_offers', label: 'Offers', icon: 'local_offer' },
    { id: 'biz_insights', label: 'Insights', icon: 'bar_chart' },
  ];

  const items: NavItem[] = isBusiness ? bizNav : userNav;

  return (
    <div className="min-h-screen flex flex-col bg-light-surface dark:bg-dark-surface text-light-on-surface dark:text-dark-on-surface pb-24">
      {/* Sticky Top App Bar with Role Switcher */}
      <header className="sticky top-0 z-30 bg-brand-purple text-white border-b border-white/15 shadow-xs">
        <div className="max-w-5xl mx-auto px-4 md:px-6 h-16 flex items-center justify-between gap-2 md:gap-4">
          <button
            type="button"
            onClick={() => navigate(isBusiness ? 'biz_markets' : 'user_feed')}
            aria-label="EZEYWAY home"
            className="flex items-center shrink-0 focus-visible:outline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-white rounded-md"
          >
            <img
              src="/assets/aistudio/image_2da5b144.png"
              alt="EZEYWAY"
              className="h-7 sm:h-8 md:h-9 w-auto object-contain"
            />
          </button>

          {/* Desktop Center Nav */}
          <nav aria-label={isBusiness ? 'Business navigation' : 'User navigation'} className="hidden md:flex items-center gap-1">
            {items.map((item) => {
              const active = activeTab === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => (item.action ? item.action() : navigate(item.id))}
                  className={`inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-label-lg whitespace-nowrap shrink-0 transition-colors duration-120 ${
                    active
                      ? 'bg-white text-brand-purple shadow-xs'
                      : 'text-white/85 hover:text-white hover:bg-white/15'
                  }`}
                >
                  <Icon name={item.icon} filled={active} className="text-headline-sm" />
                  <span>{item.label}</span>
                </button>
              );
            })}
          </nav>

          <div className="flex items-center gap-2 shrink-0">
            {/* Role Switcher Pill (faithful to Stitch top bar) */}
            <div
              role="group"
              aria-label="Role switcher"
              className="inline-flex items-center p-1 rounded-full bg-black/25 border border-white/20"
            >
              <button
                type="button"
                aria-pressed={!isBusiness}
                onClick={() => setRole('user')}
                className={`px-3 py-1 rounded-full text-label-sm whitespace-nowrap transition-colors duration-120 ${
                  !isBusiness
                    ? 'bg-white text-brand-purple font-semibold shadow-xs'
                    : 'text-white/85 hover:text-white'
                }`}
              >
                User
              </button>
              <button
                type="button"
                aria-pressed={isBusiness}
                onClick={() => setRole('business')}
                className={`px-3 py-1 rounded-full text-label-sm whitespace-nowrap transition-colors duration-120 ${
                  isBusiness
                    ? 'bg-white text-brand-purple font-semibold shadow-xs'
                    : 'text-white/85 hover:text-white'
                }`}
              >
                Business
              </button>
            </div>

            <button
              type="button"
              aria-label={isBusiness ? 'Preview market QR code' : 'Scan QR code'}
              onClick={() => {
                if (isBusiness) {
                  navigate('biz_qr_poster');
                } else if (onOpenScanner) {
                  onOpenScanner();
                } else {
                  navigate('qr_review');
                }
              }}
              className="inline-flex items-center justify-center w-10 h-10 rounded-full bg-white/15 border border-white/25 text-white hover:bg-white/25 transition-colors duration-120 shrink-0"
            >
              <Icon name={isBusiness ? 'qr_code_2' : 'qr_code_scanner'} className="text-title-md" />
            </button>
          </div>
        </div>
      </header>

      <main className="flex-1 w-full max-w-5xl mx-auto px-4 md:px-6 pt-4 md:pt-6 animate-surface-enter">
        {children}
      </main>

      {/* Fixed Bottom Navigation Bar (Mobile & Tablet) */}
      <nav
        aria-label={isBusiness ? 'Business bottom navigation' : 'User bottom navigation'}
        className="md:hidden fixed bottom-0 inset-x-0 z-30 bg-light-surface-container-lowest/95 dark:bg-dark-surface-container-low/95 backdrop-blur-sm border-t border-light-outline-variant dark:border-dark-outline-variant px-2 py-1.5"
      >
        <ul className="grid grid-cols-4 gap-1">
          {items.map((item) => {
            const active = activeTab === item.id;
            return (
              <li key={item.id}>
                <button
                  type="button"
                  aria-current={active ? 'page' : undefined}
                  onClick={() => (item.action ? item.action() : navigate(item.id))}
                  className={`w-full flex flex-col items-center justify-center gap-0.5 py-1.5 rounded-lg min-h-[48px] transition-colors duration-120 ${
                    active
                      ? 'text-light-primary dark:text-dark-primary'
                      : 'text-light-on-surface-variant dark:text-dark-on-surface-variant hover:text-light-on-surface dark:hover:text-dark-on-surface'
                  }`}
                >
                  <Icon name={item.icon} filled={active} className="text-headline-md" />
                  <span className="text-label-sm whitespace-nowrap">{item.label}</span>
                </button>
              </li>
            );
          })}
        </ul>
      </nav>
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
    <header className="sticky top-0 z-30 bg-brand-purple text-white border-b border-white/15 shadow-xs">
      <div className="max-w-3xl mx-auto px-4 md:px-6 h-16 flex items-center justify-between gap-2">
        <div className="flex items-center gap-3 min-w-0">
          <button
            type="button"
            aria-label={backLabel}
            onClick={() => (onBack ? onBack() : goBack())}
            className="inline-flex items-center justify-center w-10 h-10 rounded-full bg-white/15 border border-white/25 text-white hover:bg-white/25 transition-colors duration-120 shrink-0"
          >
            <Icon name="arrow_back" className="text-title-md" />
          </button>
          <h1 className="font-headline text-headline-sm text-white truncate">
            {title}
          </h1>
        </div>
        {right && <div className="shrink-0 text-white">{right}</div>}
      </div>
    </header>
  );
}
