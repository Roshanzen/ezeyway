import croissantImg from '../assets/images/offer_croissant_box_1798108817334.jpg';
import matchaImg from '../assets/images/offer_matcha_bar_1798108816776.jpg';
import grandOpeningImg from '../assets/images/offer_grand_opening_1798108817998.jpg';
import cafeStoryImg from '../assets/images/login_story_cafe_1798184652782.jpg';
import marketStoryImg from '../assets/images/login_story_market_1798184653126.jpg';
import qrStoryImg from '../assets/images/login_story_qr_1798184652946.jpg';

export const SHOWCASE_MEDIA = {
  croissant: croissantImg,
  matcha: matchaImg,
  grandOpening: grandOpeningImg,
  cafeStory: cafeStoryImg,
  marketStory: marketStoryImg,
  qrStory: qrStoryImg,
};

export interface DemoStoreOffer {
  id: string;
  storeName: string;
  category: string;
  locality: string;
  district: string;
  latitude: number;
  longitude: number;
  offerTitle: string;
  badgeLabel: string;
  originalPrice: string;
  dealPrice: string;
  qrCode: string;
  totalSlots: number;
  remainingSlots: number;
  expiresInLabel: string;
  rating: number;
  verifiedReviews: number;
  image: string;
}

/**
 * Illustrative simulation dataset only — no production API calls or real inventory.
 */
export const DEMO_STORE_OFFERS: DemoStoreOffer[] = [
  {
    id: 'sim-thamel-1',
    storeName: 'Himalayan Bakehouse',
    category: 'Food & Bakery',
    locality: 'Thamel',
    district: 'Kathmandu',
    latitude: 27.7154,
    longitude: 85.3123,
    offerTitle: 'Evening Croissant & Chiya Box',
    badgeLabel: '30% OFF',
    originalPrice: 'NPR 500',
    dealPrice: 'NPR 350',
    qrCode: 'EZ-701',
    totalSlots: 20,
    remainingSlots: 7,
    expiresInLabel: '01:42:18',
    rating: 4.8,
    verifiedReviews: 42,
    image: croissantImg,
  },
  {
    id: 'sim-lazimpat-2',
    storeName: 'Cloud Matcha Studio',
    category: 'Tea & Coffee',
    locality: 'Lazimpat',
    district: 'Kathmandu',
    latitude: 27.7218,
    longitude: 85.3202,
    offerTitle: 'Buy 1 Get 1 Iced Matcha Latte',
    badgeLabel: 'BOGO',
    originalPrice: 'NPR 420',
    dealPrice: 'NPR 210',
    qrCode: 'EZ-702',
    totalSlots: 15,
    remainingSlots: 4,
    expiresInLabel: '00:58:09',
    rating: 4.9,
    verifiedReviews: 29,
    image: matchaImg,
  },
  {
    id: 'sim-baneshwor-3',
    storeName: 'Baneshwor Organic Mart',
    category: 'Groceries',
    locality: 'New Baneshwor',
    district: 'Kathmandu',
    latitude: 27.6915,
    longitude: 85.3420,
    offerTitle: 'Farm-Fresh Produce Weekend Crate',
    badgeLabel: '25% OFF',
    originalPrice: 'NPR 800',
    dealPrice: 'NPR 600',
    qrCode: 'EZ-703',
    totalSlots: 30,
    remainingSlots: 14,
    expiresInLabel: '03:15:44',
    rating: 4.7,
    verifiedReviews: 18,
    image: grandOpeningImg,
  },
  {
    id: 'sim-jhamsikhel-4',
    storeName: 'Patan Artisan Roasters',
    category: 'Tea & Coffee',
    locality: 'Jhamsikhel',
    district: 'Lalitpur',
    latitude: 27.6789,
    longitude: 85.3095,
    offerTitle: 'Single-Origin Pour-Over & Scone',
    badgeLabel: '35% OFF',
    originalPrice: 'NPR 620',
    dealPrice: 'NPR 403',
    qrCode: 'EZ-704',
    totalSlots: 12,
    remainingSlots: 3,
    expiresInLabel: '02:04:51',
    rating: 4.9,
    verifiedReviews: 53,
    image: cafeStoryImg,
  },
  {
    id: 'sim-koteshwor-5',
    storeName: 'Koteshwor Fresh Pantry',
    category: 'Groceries',
    locality: 'Koteshwor',
    district: 'Kathmandu',
    latitude: 27.6781,
    longitude: 85.3497,
    offerTitle: 'Morning Dairy & Bakery Combo',
    badgeLabel: '20% OFF',
    originalPrice: 'NPR 450',
    dealPrice: 'NPR 360',
    qrCode: 'EZ-705',
    totalSlots: 25,
    remainingSlots: 11,
    expiresInLabel: '04:10:00',
    rating: 4.6,
    verifiedReviews: 12,
    image: marketStoryImg,
  },
  {
    id: 'sim-lokanthali-6',
    storeName: 'Lokanthali Sweet Corner',
    category: 'Food & Bakery',
    locality: 'Lokanthali',
    district: 'Bhaktapur',
    latitude: 27.6744,
    longitude: 85.3601,
    offerTitle: 'Fresh Pastry Tasting Box (6 pcs)',
    badgeLabel: '40% OFF',
    originalPrice: 'NPR 750',
    dealPrice: 'NPR 450',
    qrCode: 'EZ-706',
    totalSlots: 18,
    remainingSlots: 6,
    expiresInLabel: '01:20:30',
    rating: 4.8,
    verifiedReviews: 24,
    image: qrStoryImg,
  },
];

export const ARCHITECTURE_LAYERS = [
  {
    tag: 'userApp/',
    title: 'Customer Mobile App',
    stack: 'Kotlin Multiplatform · Android & iOS',
    description:
      'Dedicated customer experience for GPS-based deal discovery, interactive nearby maps, flash-deal claiming, QR pass storage, and verified-purchase reviews.',
    accent: '#5B1EE6',
  },
  {
    tag: 'vendorApp/',
    title: 'Merchant Mobile App',
    stack: 'Kotlin Multiplatform · Android & iOS',
    description:
      'Dedicated merchant app for storefront GPS pinning, 1-tap flash offer publishing, pause/resume controls, counter QR verification, and live redemption counts.',
    accent: '#161426',
  },
  {
    tag: 'shared/',
    title: 'Shared KMP Core',
    stack: 'Compose Multiplatform · Common Kotlin',
    description:
      'Single source of truth for models, theme tokens, Haversine distance/ETA calculations, platform GPS expect/actual bindings, and real street map rendering.',
    accent: '#7C3AED',
  },
  {
    tag: 'webApp/',
    title: 'Public System Showcase',
    stack: 'React · TypeScript · Vite · Tailwind CSS',
    description:
      'Public marketing site and interactive simulation ONLY. Zero vendor login, zero merchant portal routes, and zero production inventory or order mutations.',
    accent: '#4F46E5',
  },
  {
    tag: 'backend/',
    title: 'REST & Geospatial API',
    stack: 'Python Django · Django REST Framework',
    description:
      'Role-based authentication, SQL Haversine radius filtering (/api/v1/offers/, /api/v1/vendors/), Redis-cached reverse geocoding, and atomic store location updates.',
    accent: '#143D30',
  },
  {
    tag: 'MySQL',
    title: 'Relational Database',
    stack: 'MySQL · ACID Transactions',
    description:
      'Transactional storage for verified stores, exact coordinates, flash-deal slot counts, single-use QR redemption records, and purchase-verified reviews.',
    accent: '#D97706',
  },
];

export const SECURITY_HIGHLIGHTS = [
  {
    title: 'Atomic Transactions',
    description:
      'Store location updates and flash-deal slot claims run inside database transactions so coordinates, locality, and stock counts never drift out of sync.',
  },
  {
    title: 'Single-Use QR Vouchers',
    description:
      'Each claimed offer issues a unique EZ-code voucher that merchants verify once at the counter; duplicate scans are rejected automatically.',
  },
  {
    title: 'Verified-Purchase Reviews',
    description:
      'Customers can submit star ratings and feedback only after a merchant verifies their QR redemption in-store, keeping reviews authentic.',
  },
  {
    title: 'Strict Role Separation',
    description:
      'Customer and Merchant mobile apps remain separate builds backed by role-based API auth. The public website contains no operational admin or vendor access.',
  },
];

export const MERCHANT_ONBOARDING_STEPS = [
  {
    step: '01',
    title: 'Install Merchant App',
    detail: 'Download the standalone EZEYWAY Merchant app (`vendorApp`) on Android or iOS and register with your business mobile number and 4-digit MPIN.',
  },
  {
    step: '02',
    title: 'Pin Storefront GPS',
    detail: 'Use high-accuracy device GPS or drag the storefront pin on the real street map to lock your exact coordinates, locality, district, and landmark.',
  },
  {
    step: '03',
    title: 'Publish Flash Offers',
    detail: 'Set a discount badge, valid duration, stock limit, and photo. Every offer automatically inherits your verified storefront coordinates.',
  },
  {
    step: '04',
    title: 'Verify Counter QR Codes',
    detail: 'When a customer arrives, scan their QR pass in `vendorApp` to redeem the offer once, update live counts, and unlock a verified review.',
  },
];
