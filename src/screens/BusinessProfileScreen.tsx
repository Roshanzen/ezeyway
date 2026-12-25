import React, { useState } from 'react';
import { useApp } from '../state/AppContext';
import { ContextualHeader } from '../components/AppShell';
import { Icon } from '../components/Icon';
import { SmartImage } from '../components/SmartImage';
import { DESIGN_IMAGES } from '../data/seedData';

export function BusinessProfileScreen() {
  const {
    state,
    toggleRequireQr,
    toggleReviewAlerts,
    addStaffMember,
    toggleStaffActive,
    setRole,
    signOut,
    toggleDarkMode,
    resetDemo,
  } = useApp();

  const [staffOpen, setStaffOpen] = useState(false);
  const [newStaffName, setNewStaffName] = useState('');
  const [newStaffRole, setNewStaffRole] = useState('');

  const marketCount = state.markets.filter((m) => m.ownedByBusiness).length;
  const activeStaffCount = state.businessSettings.staff.filter((s) => s.active).length;

  const handleAddStaff = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newStaffName.trim()) return;
    addStaffMember(newStaffName, newStaffRole || 'Counter Staff');
    setNewStaffName('');
    setNewStaffRole('');
  };

  return (
    <div className="min-h-screen flex flex-col bg-light-surface dark:bg-dark-surface text-light-on-surface dark:text-dark-on-surface pb-10">
      <ContextualHeader
        title="Business Account"
        backLabel="Back to business"
        right={
          <span className="inline-flex items-center gap-1 px-3 py-1 rounded-full bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-sm">
            <Icon name="verified" className="text-label-lg" />
            <span>Verified</span>
          </span>
        }
      />

      <main className="flex-1 w-full max-w-2xl mx-auto px-4 md:px-6 pt-4 md:pt-6 flex flex-col gap-4 animate-surface-enter">
        {/* Business Identity Block */}
        <section
          aria-label="Business identity"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex items-center gap-3"
        >
          <SmartImage
            src={DESIGN_IMAGES.marketBakery}
            alt="Roast and Crumb Group logo"
            className="w-14 h-14 rounded-full object-cover border border-light-outline-variant shrink-0"
          />
          <div className="min-w-0">
            <h2 className="font-headline text-headline-sm text-light-on-surface dark:text-dark-on-surface truncate">
              {state.businessSettings.businessName}
            </h2>
            <p className="text-body-md text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
              {state.businessSettings.handle} • {marketCount} Markets
            </p>
          </div>
        </section>

        {/* Merchant Controls */}
        <section
          aria-label="Business settings"
          className="rounded-xl bg-light-surface-container-lowest dark:bg-dark-surface-container-low border border-light-outline-variant dark:border-dark-outline-variant p-4 flex flex-col gap-1"
        >
          <h2 className="text-title-md text-light-on-surface dark:text-dark-on-surface pb-2">
            QR &amp; Offer Preferences
          </h2>

          <div className="flex items-center justify-between py-3 border-b border-light-outline-variant dark:border-dark-outline-variant gap-3">
            <div>
              <p className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                Require QR scan for reviews
              </p>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Only in-store buyers can rate offers
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={state.businessSettings.requireQrForReview}
              aria-label="Require QR scan for reviews"
              onClick={toggleRequireQr}
              className={`w-11 h-6 rounded-full p-0.5 flex items-center transition-colors duration-120 shrink-0 ${
                state.businessSettings.requireQrForReview
                  ? 'bg-light-primary dark:bg-dark-primary justify-end'
                  : 'bg-light-surface-variant dark:bg-dark-surface-variant justify-start'
              }`}
            >
              <span className="w-5 h-5 rounded-full bg-white shadow-sm" />
            </button>
          </div>

          <div className="flex items-center justify-between py-3 border-b border-light-outline-variant dark:border-dark-outline-variant gap-3">
            <div>
              <p className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                Instant review alerts
              </p>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                Notify staff on new QR ratings
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={state.businessSettings.instantReviewAlerts}
              aria-label="Instant review alerts"
              onClick={toggleReviewAlerts}
              className={`w-11 h-6 rounded-full p-0.5 flex items-center transition-colors duration-120 shrink-0 ${
                state.businessSettings.instantReviewAlerts
                  ? 'bg-light-primary dark:bg-dark-primary justify-end'
                  : 'bg-light-surface-variant dark:bg-dark-surface-variant justify-start'
              }`}
            >
              <span className="w-5 h-5 rounded-full bg-white shadow-sm" />
            </button>
          </div>

          <div className="flex items-center justify-between py-3 border-b border-light-outline-variant dark:border-dark-outline-variant gap-3">
            <div>
              <p className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                Dark appearance
              </p>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                High-contrast theme for evening counters
              </p>
            </div>
            <button
              type="button"
              role="switch"
              aria-checked={state.darkMode}
              aria-label="Dark appearance"
              onClick={toggleDarkMode}
              className={`w-11 h-6 rounded-full p-0.5 flex items-center transition-colors duration-120 shrink-0 ${
                state.darkMode
                  ? 'bg-light-primary dark:bg-dark-primary justify-end'
                  : 'bg-light-surface-variant dark:bg-dark-surface-variant justify-start'
              }`}
            >
              <span className="w-5 h-5 rounded-full bg-white shadow-sm" />
            </button>
          </div>

          <button
            type="button"
            onClick={() => setStaffOpen((v) => !v)}
            className="w-full flex items-center justify-between py-3 text-left"
          >
            <div>
              <p className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                Staff QR Scanner Access
              </p>
              <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant tabular-nums">
                {activeStaffCount} team members active
              </p>
            </div>
            <Icon
              name={staffOpen ? 'expand_more' : 'chevron_right'}
              className="text-title-md text-light-on-surface-variant"
            />
          </button>

          {staffOpen && (
            <div className="pt-2 pb-1 flex flex-col gap-2.5 border-t border-light-outline-variant/60 dark:border-dark-outline-variant/60">
              {state.businessSettings.staff.map((member) => (
                <div
                  key={member.id}
                  className="rounded-lg bg-light-surface-container-low dark:bg-dark-surface-container px-3 py-2 flex items-center justify-between gap-2"
                >
                  <div>
                    <p className="text-label-lg text-light-on-surface dark:text-dark-on-surface">
                      {member.name}
                    </p>
                    <p className="text-label-sm text-light-on-surface-variant dark:text-dark-on-surface-variant">
                      {member.role}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => toggleStaffActive(member.id)}
                    className={`px-2.5 py-1 rounded-full text-label-sm ${
                      member.active
                        ? 'bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container'
                        : 'bg-light-surface-container dark:bg-dark-surface-container-high text-light-on-surface-variant'
                    }`}
                  >
                    {member.active ? 'Active' : 'Paused'}
                  </button>
                </div>
              ))}
              <form onSubmit={handleAddStaff} className="grid grid-cols-1 sm:grid-cols-3 gap-2 pt-1">
                <input
                  type="text"
                  value={newStaffName}
                  onChange={(e) => setNewStaffName(e.target.value)}
                  placeholder="Staff name"
                  className="rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant px-3 py-2 text-body-md"
                />
                <input
                  type="text"
                  value={newStaffRole}
                  onChange={(e) => setNewStaffRole(e.target.value)}
                  placeholder="Role"
                  className="rounded-md bg-light-surface-container-low dark:bg-dark-surface-container border border-light-outline-variant px-3 py-2 text-body-md"
                />
                <button
                  type="submit"
                  className="px-4 py-2 rounded-md bg-light-primary dark:bg-dark-primary text-light-on-primary dark:text-dark-on-primary text-label-sm"
                >
                  Add Staff
                </button>
              </form>
            </div>
          )}
        </section>

        <div className="flex flex-col gap-2">
          <button
            type="button"
            onClick={() => setRole('user')}
            className="w-full inline-flex items-center justify-center gap-2 px-6 py-3 rounded-md bg-light-secondary-container dark:bg-dark-secondary-container text-light-on-secondary-container dark:text-dark-on-secondary-container text-label-lg hover:bg-light-surface-variant transition-colors"
          >
            <Icon name="swap_horiz" className="text-title-md" />
            <span>Switch to User Feed</span>
          </button>
          <div className="grid grid-cols-2 gap-2">
            <button
              type="button"
              onClick={resetDemo}
              className="py-2.5 rounded-md border border-light-outline-variant dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant text-label-sm hover:bg-light-surface-container-low transition-colors"
            >
              Reset Demo Data
            </button>
            <button
              type="button"
              onClick={signOut}
              className="py-2.5 rounded-md border border-light-outline-variant dark:border-dark-outline-variant text-light-on-surface-variant dark:text-dark-on-surface-variant text-label-sm hover:bg-light-surface-container-low transition-colors"
            >
              Sign Out
            </button>
          </div>
        </div>
      </main>
    </div>
  );
}
