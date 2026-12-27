import React, { useState } from 'react';
import { useApp } from '../state/AppContext';
import { DESIGN_IMAGES } from '../data/seedData';
import type { MarketCategory } from '../types';
import { Icon } from './Icon';

const CATEGORIES: MarketCategory[] = [
  'Food & Bakery',
  'Tea & Coffee',
  'Groceries',
  'Fashion',
  'Services',
];

export function BusinessOnboardingModal() {
  const {
    state,
    businessOnboardingOpen,
    setBusinessOnboardingOpen,
    completeBusinessOnboarding,
  } = useApp();

  const [businessName, setBusinessName] = useState('');
  const [category, setCategory] = useState<MarketCategory>('Food & Bakery');
  const [district, setDistrict] = useState('Kathmandu');
  const [logoUrl, setLogoUrl] = useState<string>(DESIGN_IMAGES.marketBakery);
  const [phone, setPhone] = useState(state.user.phone);
  const [error, setError] = useState('');

  if (!businessOnboardingOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (businessName.trim().length < 2) {
      setError('Please enter your business name.');
      return;
    }
    completeBusinessOnboarding({
      businessName,
      category,
      district,
      logoUrl,
      phone,
    });
  };

  return (
    <div
      className="fixed inset-0 z-50 bg-black/50 backdrop-blur-xs flex items-center justify-center p-4"
      onClick={() => setBusinessOnboardingOpen(false)}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-label="Create Your Business Profile"
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-lg rounded-2xl bg-white dark:bg-[#1E293B] border border-[#E2E8F0] dark:border-[#334155] shadow-xl p-6 flex flex-col gap-4 animate-surface-enter"
      >
        <div className="flex items-start justify-between gap-3">
          <div>
            <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-[#E0E7FF] text-[#4F46E5] text-label-sm font-bold mb-1.5">
              Same Account · Instant Unlock
            </span>
            <h2 className="font-headline text-headline-sm font-bold">
              Create Your Business Profile
            </h2>
            <p className="text-body-md text-[#64748B] dark:text-[#94A3B8]">
              Link a merchant storefront to your Ezeyway account to publish flash deals and verify QR vouchers.
            </p>
          </div>
          <button
            type="button"
            aria-label="Close"
            onClick={() => setBusinessOnboardingOpen(false)}
            className="w-9 h-9 rounded-full flex items-center justify-center bg-[#F8FAFC] dark:bg-[#0F172A]"
          >
            <Icon name="close" className="text-title-md" />
          </button>
        </div>

        <form onSubmit={handleSubmit} className="flex flex-col gap-3">
          <label className="flex flex-col gap-1">
            <span className="text-label-sm font-semibold">Business Name</span>
            <input
              type="text"
              value={businessName}
              onChange={(e) => {
                setBusinessName(e.target.value);
                setError('');
              }}
              placeholder="e.g. Himalayan Bakehouse"
              className="rounded-xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] px-3 py-2.5 text-body-md"
            />
          </label>

          <div className="flex flex-col gap-1">
            <span className="text-label-sm font-semibold">Category</span>
            <div className="flex flex-wrap gap-2">
              {CATEGORIES.map((cat) => {
                const active = category === cat;
                return (
                  <button
                    key={cat}
                    type="button"
                    onClick={() => {
                      setCategory(cat);
                      setLogoUrl(
                        cat === 'Tea & Coffee'
                          ? DESIGN_IMAGES.marketTea
                          : cat === 'Groceries'
                          ? DESIGN_IMAGES.offerGrocery
                          : cat === 'Fashion'
                          ? DESIGN_IMAGES.offerFashion
                          : cat === 'Services'
                          ? DESIGN_IMAGES.offerService
                          : DESIGN_IMAGES.marketBakery,
                      );
                    }}
                    className={`px-3 py-1.5 rounded-full text-label-sm border transition-colors ${
                      active
                        ? 'bg-[#4F46E5] text-white border-[#4F46E5] font-bold'
                        : 'bg-[#F8FAFC] dark:bg-[#0F172A] border-[#E2E8F0] dark:border-[#334155]'
                    }`}
                  >
                    {cat}
                  </button>
                );
              })}
            </div>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <label className="flex flex-col gap-1">
              <span className="text-label-sm font-semibold">Location / District</span>
              <input
                type="text"
                value={district}
                onChange={(e) => setDistrict(e.target.value)}
                className="rounded-xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] px-3 py-2.5 text-body-md"
              />
            </label>
            <label className="flex flex-col gap-1">
              <span className="text-label-sm font-semibold">Contact Phone</span>
              <input
                type="tel"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                className="rounded-xl bg-[#F8FAFC] dark:bg-[#0F172A] border border-[#E2E8F0] dark:border-[#334155] px-3 py-2.5 text-body-md"
              />
            </label>
          </div>

          {error && <p className="text-label-sm text-[#E11D48] font-medium">{error}</p>}

          <div className="flex items-center justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={() => setBusinessOnboardingOpen(false)}
              className="px-4 py-2.5 rounded-xl border border-[#E2E8F0] dark:border-[#334155] text-label-lg"
            >
              Stay Customer
            </button>
            <button
              type="submit"
              className="px-5 py-2.5 rounded-xl bg-[#4F46E5] hover:bg-[#4338CA] text-white text-label-lg font-bold"
            >
              Unlock Business Mode
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
