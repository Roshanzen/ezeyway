import React, { useEffect } from 'react';
import { X, ShieldCheck, FileText, Trash2 } from 'lucide-react';

export type LegalDocType = 'privacy' | 'terms' | 'deletion' | null;

interface LegalAndDeletionModalProps {
  docType: LegalDocType;
  onClose: () => void;
}

export function LegalAndDeletionModal({ docType, onClose }: LegalAndDeletionModalProps) {
  useEffect(() => {
    if (!docType) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') onClose();
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [docType, onClose]);

  if (!docType) return null;

  const meta = {
    privacy: {
      title: 'Privacy Policy',
      icon: <ShieldCheck className="w-5 h-5 text-[#5B1EE6] dark:text-[#A78BFA]" />,
      sections: [
        {
          heading: '1. Public Showcase Website',
          body: 'This website is a public product showcase and interactive simulation only. It does not require login, does not collect account credentials, and does not transmit demo interactions to a production database.',
        },
        {
          heading: '2. Mobile App Location Data',
          body: 'In the EZEYWAY Customer and Merchant mobile apps, foreground GPS coordinates are requested only to calculate nearby store distances (Haversine radius filtering) or to pin a merchant storefront on the street map. Customers may manually choose an area if GPS permission is denied.',
        },
        {
          heading: '3. Camera & QR Permissions',
          body: 'The Merchant mobile app requests camera permission solely to scan single-use customer offer QR vouchers at the counter.',
        },
        {
          heading: '4. Data Protection & Retention',
          body: 'Production account authentication, store locations, offer claims, and QR redemption logs are processed by the central EZEYWAY Django API and stored in MySQL. Secrets and credentials are excluded from client bundles and source control.',
        },
      ],
    },
    terms: {
      title: 'Terms & Conditions',
      icon: <FileText className="w-5 h-5 text-[#5B1EE6] dark:text-[#A78BFA]" />,
      sections: [
        {
          heading: '1. Simulation Notice',
          body: 'All offers, store markers, voucher codes (e.g. EZ-701), slot counts, and reviews shown on this Showcase website are illustrative sample data for demonstration purposes only and cannot be redeemed at real stores.',
        },
        {
          heading: '2. Separate Mobile Applications',
          body: 'Real customer discovery occurs in the EZEYWAY Customer mobile app (userApp). Real merchant onboarding, offer publishing, and QR verification occur exclusively in the EZEYWAY Merchant mobile app (vendorApp).',
        },
        {
          heading: '3. Voucher Verification & Reviews',
          body: 'Actual flash-deal vouchers are single-use and valid only before their expiration timestamp at the participating storefront. Verified-purchase reviews unlock only after in-store QR redemption.',
        },
      ],
    },
    deletion: {
      title: 'Account & Data Deletion',
      icon: <Trash2 className="w-5 h-5 text-[#E11D48]" />,
      sections: [
        {
          heading: 'In-App Deletion (Customer & Merchant Apps)',
          body: 'Open your EZEYWAY mobile app, navigate to Profile / Account Settings, and select Delete Account to initiate removal of your account profile and personal data.',
        },
        {
          heading: 'What Gets Deleted vs. Retained',
          body: 'Profile details, saved locations, device tokens, and active credentials are deleted upon verified request. Anonymized transactional audit logs may be retained only where legally required for accounting or fraud prevention.',
        },
        {
          heading: 'External Deletion Request',
          body: 'Configure your verified official support email or backend deletion endpoint URL here prior to Google Play Store and Apple App Store submission.',
        },
      ],
    },
  }[docType];

  return (
    <div
      className="fixed inset-0 z-50 bg-black/60 backdrop-blur-xs flex items-center justify-center p-4"
      onClick={onClose}
      role="dialog"
      aria-modal="true"
      aria-label={meta.title}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-2xl max-h-[85vh] overflow-y-auto rounded-3xl bg-white dark:bg-[#191A2B] border border-[#E5E1EE] dark:border-[#2F2D45] shadow-2xl p-6 sm:p-8"
      >
        <div className="flex items-center justify-between gap-4 pb-4 border-b border-[#E5E1EE] dark:border-[#2F2D45]">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-full bg-[#EFE9FE] dark:bg-[#2E2252] flex items-center justify-center">
              {meta.icon}
            </div>
            <h2 className="font-['Outfit'] text-2xl font-bold text-[#181326] dark:text-white">
              {meta.title}
            </h2>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label="Close modal"
            className="w-9 h-9 rounded-full bg-[#F7F6FA] dark:bg-[#0F101C] border border-[#E5E1EE] dark:border-[#2F2D45] flex items-center justify-center text-[#181326] dark:text-white hover:border-[#5B1EE6]"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="py-5 space-y-5">
          {meta.sections.map((section) => (
            <div key={section.heading}>
              <h3 className="font-bold text-sm text-[#181326] dark:text-white mb-1">
                {section.heading}
              </h3>
              <p className="text-sm text-[#6B667A] dark:text-[#A09CB5] leading-relaxed">
                {section.body}
              </p>
            </div>
          ))}
        </div>

        <div className="pt-4 border-t border-[#E5E1EE] dark:border-[#2F2D45] flex justify-end">
          <button
            type="button"
            onClick={onClose}
            className="px-5 py-2.5 rounded-full bg-[#5B1EE6] hover:bg-[#7C3AED] text-white text-xs font-bold"
          >
            Close
          </button>
        </div>
      </div>
    </div>
  );
}
