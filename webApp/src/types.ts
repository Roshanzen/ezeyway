export type UserRole = 'user' | 'business';

export type ScreenId =
  | 'login'
  | 'user_feed'
  | 'user_markets'
  | 'user_profile'
  | 'qr_review'
  | 'offer_flash'
  | 'offer_bundle'
  | 'offer_grand'
  | 'offer_loyalty'
  | 'biz_markets'
  | 'biz_studio'
  | 'biz_offers'
  | 'biz_insights'
  | 'biz_profile'
  | 'biz_qr_poster'
  | 'biz_reviews'
  | 'list_market';

export type MarketCategory =
  | 'Food & Bakery'
  | 'Tea & Coffee'
  | 'Groceries'
  | 'Fashion'
  | 'Services';

export type OfferTemplate = 'flash' | 'bundle' | 'grand' | 'loyalty';

export type OfferStatus = 'live' | 'scheduled' | 'ended';

export interface Market {
  id: string;
  code: string;
  name: string;
  category: MarketCategory;
  neighborhood: string;
  address: string;
  distanceKm: number;
  etaMinutes?: number;
  verified?: boolean;
  opens: string;
  closes: string;
  badge: 'Open Now' | 'New' | 'Popular';
  avatarUrl: string;
  coverUrl?: string;
  rating: number;
  reviewCount: number;
  ownedByBusiness: boolean;
  mapX: number; // % for interactive district map preview
  mapY: number;
  latitude?: number;
  longitude?: number;
  wardArea?: string;
  city?: string;
  highlightDeal: string;
  highlightColor: 'accent' | 'primary' | 'tertiary';
}

export interface OfferComment {
  id: string;
  author: string;
  text: string;
  createdAt: string;
}

export interface BundleItem {
  title: string;
  subtitle: string;
  priceLabel: string;
  isFree?: boolean;
  icon: string;
}

export interface Offer {
  id: string;
  marketId: string;
  template: OfferTemplate;
  status: OfferStatus;
  title: string;
  description: string;
  badgeLabel: string;
  badgeTone: 'accent' | 'secondary' | 'tertiary';
  qrCode: string;
  qrSlug: string;
  scheduleLabel: string;
  validUntil: string;
  imageUrl: string;
  rating: number;
  reviewCount: number;
  likes: number;
  likedByUser: boolean;
  savedByUser: boolean;
  claimedCount: number;
  scansToday: number;
  viewsCount?: number;
  claimedByUser: boolean;
  latitude?: number;
  longitude?: number;
  wardArea?: string;
  city?: string;
  distanceLabel?: string;
  comments: OfferComment[];
  // Flash deal specifics
  priceCurrent?: string;
  priceOriginal?: string;
  stockRemaining?: number;
  stockTotal?: number;
  countdownSeconds?: number;
  // Bundle specifics
  savingsLabel?: string;
  bundleItems?: BundleItem[];
  // Grand opening specifics
  validDates?: string;
  storeHours?: string;
  limitLabel?: string;
  // Loyalty specifics
  cardCode?: string;
  rewardText?: string;
}

export interface Review {
  id: string;
  offerId: string;
  marketId: string;
  authorName: string;
  authorHandle: string;
  rating: number;
  tags: string[];
  text: string;
  qrCode: string;
  timeAgo: string;
  photoUrl?: string;
  businessReply?: string;
  repliedAt?: string;
  createdByCurrentUser?: boolean;
}

export interface LoyaltyScanLog {
  id: string;
  offerTitle: string;
  dateLabel: string;
  qrCode: string;
  deltaLabel: string;
}

export interface LoyaltyCardState {
  marketId: string;
  cardCode: string;
  stamps: number;
  goal: number;
  rewardTitle: string;
  logs: LoyaltyScanLog[];
}

export interface StaffMember {
  id: string;
  name: string;
  role: string;
  active: boolean;
}

export interface BusinessSettings {
  businessName: string;
  handle: string;
  category?: MarketCategory;
  district?: string;
  wardArea?: string;
  city?: string;
  latitude?: number;
  longitude?: number;
  phone?: string;
  logoUrl?: string;
  storeOpen?: boolean;
  requireQrForReview: boolean;
  instantReviewAlerts: boolean;
  staff: StaffMember[];
}

export interface UserAccount {
  name: string;
  handle: string;
  district: string;
  countryCode: string;
  phone: string;
  mpin: string;
  avatarUrl: string;
  verified: boolean;
}

export interface AppToast {
  id: string;
  message: string;
  tone: 'primary' | 'success' | 'accent';
}

export interface AppState {
  isAuthenticated: boolean;
  role: UserRole;
  hasBusinessProfile: boolean;
  languageRegion: string;
  activeScreen: ScreenId;
  screenHistory: ScreenId[];
  darkMode: boolean;
  user: UserAccount;
  businessSettings: BusinessSettings;
  markets: Market[];
  offers: Offer[];
  reviews: Review[];
  loyaltyCard: LoyaltyCardState;
  selectedOfferId: string;
  selectedMarketId: string;
  editingMarketId: string | null;
  editingOfferId: string | null;
  studioTemplate: OfferTemplate;
}
