import React, { createContext, useContext, useEffect, useState, useCallback, useMemo } from 'react';
import { INITIAL_STATE, DESIGN_IMAGES } from '../data/seedData';
import { buildVendorAuthSession, type VendorAuthSession } from '../api/ezeywayApi';
import type {
  AppState,
  AppToast,
  Market,
  MarketCategory,
  Offer,
  OfferStatus,
  OfferTemplate,
  ScreenId,
  UserRole,
} from '../types';

const STORAGE_KEY = 'ezeyway_vendor_portal_v3';
const ACTIVE_ROLE_KEY = 'ezeyway_active_role';

const VENDOR_ROUTE_BY_SCREEN: Partial<Record<ScreenId, string>> = {
  login: '/vendor/login',
  biz_insights: '/vendor/dashboard',
  biz_offers: '/vendor/offers',
  biz_studio: '/vendor/offers/new',
  biz_qr_poster: '/vendor/qr-poster',
  biz_reviews: '/vendor/reviews',
  biz_markets: '/vendor/markets',
  list_market: '/vendor/markets/edit',
  biz_profile: '/vendor/settings',
};

function screenFromPathname(pathname: string): ScreenId | null {
  const clean = pathname.replace(/\/+$/, '') || '/';
  if (clean === '/login' || clean === '/vendor/login') return 'login';
  if (clean === '/vendor/dashboard') return 'biz_insights';
  if (clean === '/vendor/offers') return 'biz_offers';
  if (clean === '/vendor/offers/new') return 'biz_studio';
  if (clean === '/vendor/qr-poster') return 'biz_qr_poster';
  if (clean === '/vendor/reviews') return 'biz_reviews';
  if (clean === '/vendor/markets') return 'biz_markets';
  if (clean === '/vendor/markets/edit') return 'list_market';
  if (clean === '/vendor/settings') return 'biz_profile';
  return null;
}

interface AppContextValue {
  state: AppState;
  authSession: VendorAuthSession | null;
  toasts: AppToast[];
  businessOnboardingOpen: boolean;
  setBusinessOnboardingOpen: (open: boolean) => void;
  savedDrawerOpen: boolean;
  setSavedDrawerOpen: (open: boolean) => void;
  merchantScannerOpen: boolean;
  setMerchantScannerOpen: (open: boolean) => void;
  dismissToast: (id: string) => void;
  pushToast: (message: string, tone?: AppToast['tone']) => void;
  // Navigation & Auth
  navigate: (screen: ScreenId, opts?: { offerId?: string; marketId?: string; replace?: boolean }) => void;
  goBack: (fallback?: ScreenId) => void;
  setRole: (role: UserRole) => void;
  completeBusinessOnboarding: (payload: {
    businessName: string;
    category: MarketCategory;
    district: string;
    logoUrl?: string;
    phone: string;
  }) => void;
  updateBusinessProfile: (payload: {
    businessName: string;
    category: MarketCategory;
    district: string;
    phone: string;
    logoUrl?: string;
    latitude?: number;
    longitude?: number;
    wardArea?: string;
    city?: string;
  }) => void;
  setLanguageRegion: (region: string) => void;
  toggleStoreOpen: () => void;
  verifyMerchantQr: (rawCode: string) => Offer | null;
  signIn: (opts: { role?: UserRole; countryCode: string; phone: string; mpin: string; name?: string }) => void;
  signOut: () => void;
  toggleDarkMode: () => void;
  // Feed & Offer interactions
  toggleLike: (offerId: string) => void;
  toggleSave: (offerId: string) => void;
  addComment: (offerId: string, text: string) => void;
  openOfferDetail: (offerId: string) => void;
  claimOffer: (offerId: string) => void;
  // Reviews
  submitReview: (payload: {
    offerId: string;
    rating: number;
    tags: string[];
    text: string;
    photoUrl?: string;
  }) => void;
  replyToReview: (reviewId: string, replyText: string) => void;
  // Loyalty
  scanLoyaltyStamp: () => void;
  redeemLoyaltyReward: () => void;
  // Business Markets & Offers
  setStudioTemplate: (tpl: OfferTemplate) => void;
  setSelectedMarket: (marketId: string) => void;
  startCreateMarket: () => void;
  startEditMarket: (marketId: string) => void;
  saveMarket: (payload: {
    id?: string;
    name: string;
    category: MarketCategory;
    address: string;
    opens: string;
    closes: string;
    coverUrl?: string;
    latitude?: number;
    longitude?: number;
    wardArea?: string;
    city?: string;
  }) => Market;
  publishOffer: (payload: {
    marketId: string;
    template: OfferTemplate;
    title: string;
    badgeLabel: string;
    validUntil: string;
    description: string;
    priceCurrent?: string;
    priceOriginal?: string;
    imageUrl?: string;
    stockLimit?: number;
    countdownSeconds?: number;
  }) => Offer;
  updateOfferStatus: (offerId: string, status: OfferStatus) => void;
  bulkUpdateOfferStatus: (offerIds: string[], status: OfferStatus) => void;
  updateOffer: (offerId: string, updates: Partial<Pick<Offer, 'title' | 'badgeLabel' | 'validUntil' | 'description' | 'status'>>) => void;
  // Business Settings
  toggleRequireQr: () => void;
  toggleReviewAlerts: () => void;
  addStaffMember: (name: string, role: string) => void;
  toggleStaffActive: (id: string) => void;
  // Helper lookups
  getMarket: (marketId: string) => Market | undefined;
  getOffer: (offerId: string) => Offer | undefined;
  // Reset demo data
  resetDemo: () => void;
}

const AppContext = createContext<AppContextValue | null>(null);

function migrateImageUrl(url: string | undefined, fallback: string): string {
  if (!url || url.includes('lh3.googleusercontent.com')) {
    return fallback;
  }
  return url;
}

function categoryFallbackAvatar(cat: MarketCategory): string {
  switch (cat) {
    case 'Tea & Coffee':
      return DESIGN_IMAGES.marketTea;
    case 'Groceries':
      return DESIGN_IMAGES.offerGrocery;
    case 'Fashion':
      return DESIGN_IMAGES.offerFashion;
    case 'Services':
      return DESIGN_IMAGES.offerService;
    default:
      return DESIGN_IMAGES.marketBakery;
  }
}

function categoryFallbackCover(cat: MarketCategory): string {
  switch (cat) {
    case 'Tea & Coffee':
      return DESIGN_IMAGES.offerTea;
    case 'Groceries':
      return DESIGN_IMAGES.offerGrocery;
    case 'Fashion':
      return DESIGN_IMAGES.offerFashion;
    case 'Services':
      return DESIGN_IMAGES.offerService;
    default:
      return DESIGN_IMAGES.offerBakery;
  }
}

function loadState(): AppState {
  const pathScreen = typeof window !== 'undefined' ? screenFromPathname(window.location.pathname) : null;
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return {
        ...INITIAL_STATE,
        role: 'business',
        hasBusinessProfile: true,
        activeScreen: 'login',
      };
    }
    const parsed = JSON.parse(raw) as Partial<AppState>;
    const seedMarketById = new Map(INITIAL_STATE.markets.map((m) => [m.id, m]));
    const seedOfferById = new Map(INITIAL_STATE.offers.map((o) => [o.id, o]));

    const markets = (parsed.markets ?? INITIAL_STATE.markets).map((m) => {
      const seed = seedMarketById.get(m.id);
      const fallbackAvatar = seed?.avatarUrl ?? categoryFallbackAvatar(m.category);
      const fallbackCover = seed?.coverUrl ?? categoryFallbackCover(m.category);
      return {
        ...m,
        avatarUrl: migrateImageUrl(m.avatarUrl, fallbackAvatar),
        coverUrl: migrateImageUrl(m.coverUrl, fallbackCover),
      };
    });

    const offers = (parsed.offers ?? INITIAL_STATE.offers).map((o) => {
      const seed = seedOfferById.get(o.id);
      const fallbackImg =
        seed?.imageUrl ??
        (o.template === 'bundle'
          ? DESIGN_IMAGES.offerTea
          : o.template === 'grand'
          ? DESIGN_IMAGES.offerGrocery
          : DESIGN_IMAGES.offerBakery);
      return {
        ...o,
        imageUrl: migrateImageUrl(o.imageUrl, fallbackImg),
      };
    });

    const isAuthed = Boolean(parsed.isAuthenticated);
    const resolvedScreen: ScreenId = !isAuthed
      ? 'login'
      : pathScreen && pathScreen !== 'login'
      ? pathScreen
      : parsed.activeScreen && parsed.activeScreen.startsWith('biz_')
      ? parsed.activeScreen
      : 'biz_insights';

    return {
      ...INITIAL_STATE,
      ...parsed,
      isAuthenticated: isAuthed,
      role: 'business',
      hasBusinessProfile: true,
      activeScreen: resolvedScreen,
      languageRegion: parsed.languageRegion ?? INITIAL_STATE.languageRegion,
      markets,
      offers,
      user: {
        ...INITIAL_STATE.user,
        ...(parsed.user ?? {}),
        avatarUrl: migrateImageUrl(parsed.user?.avatarUrl, DESIGN_IMAGES.avatarUser),
      },
      businessSettings: {
        ...INITIAL_STATE.businessSettings,
        ...(parsed.businessSettings ?? {}),
      },
      loyaltyCard: { ...INITIAL_STATE.loyaltyCard, ...(parsed.loyaltyCard ?? {}) },
    };
  } catch {
    return {
      ...INITIAL_STATE,
      role: 'business',
      hasBusinessProfile: true,
      activeScreen: 'login',
    };
  }
}

export function AppProvider({ children }: { children: React.ReactNode }) {
  const [state, setState] = useState<AppState>(loadState);
  const [authSession, setAuthSession] = useState<VendorAuthSession | null>(() =>
    loadState().isAuthenticated ? buildVendorAuthSession(false) : null,
  );
  const [toasts, setToasts] = useState<AppToast[]>([]);
  const [businessOnboardingOpen, setBusinessOnboardingOpen] = useState(false);
  const [savedDrawerOpen, setSavedDrawerOpen] = useState(false);
  const [merchantScannerOpen, setMerchantScannerOpen] = useState(false);

  // Sync URL route (/vendor/login, /login, /vendor/dashboard, ...) cleanly with Vendor Portal state
  useEffect(() => {
    const targetPath = state.isAuthenticated
      ? VENDOR_ROUTE_BY_SCREEN[state.activeScreen] ?? '/vendor/dashboard'
      : window.location.pathname === '/login'
      ? '/login'
      : '/vendor/login';
    if (window.location.pathname !== targetPath) {
      window.history.replaceState(null, '', targetPath);
    }
  }, [state.isAuthenticated, state.activeScreen]);

  useEffect(() => {
    const onPopState = () => {
      const matched = screenFromPathname(window.location.pathname);
      setState((prev) => ({
        ...prev,
        activeScreen: !prev.isAuthenticated ? 'login' : matched && matched !== 'login' ? matched : 'biz_insights',
      }));
    };
    window.addEventListener('popstate', onPopState);
    return () => window.removeEventListener('popstate', onPopState);
  }, []);

  // Persist state & activeRole to localStorage
  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
      localStorage.setItem(ACTIVE_ROLE_KEY, state.role);
    } catch {
      // Ignore quota errors
    }
  }, [state]);

  // Sync Tailwind dark class
  useEffect(() => {
    const root = document.documentElement;
    if (state.darkMode) {
      root.classList.add('dark');
    } else {
      root.classList.remove('dark');
    }
  }, [state.darkMode]);

  const dismissToast = useCallback((id: string) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const pushToast = useCallback((message: string, tone: AppToast['tone'] = 'primary') => {
    const id = `toast-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`;
    setToasts((prev) => [...prev.slice(-2), { id, message, tone }]);
    window.setTimeout(() => {
      setToasts((prev) => prev.filter((t) => t.id !== id));
    }, 3200);
  }, []);

  const navigate = useCallback(
    (screen: ScreenId, opts?: { offerId?: string; marketId?: string; replace?: boolean }) => {
      setState((prev) => ({
        ...prev,
        activeScreen: screen,
        screenHistory: opts?.replace
          ? prev.screenHistory
          : prev.activeScreen === screen
          ? prev.screenHistory
          : [...prev.screenHistory.slice(-12), prev.activeScreen],
        selectedOfferId: opts?.offerId ?? prev.selectedOfferId,
        selectedMarketId: opts?.marketId ?? prev.selectedMarketId,
      }));
      window.scrollTo({ top: 0, behavior: 'smooth' });
    },
    [],
  );

  const goBack = useCallback((fallback?: ScreenId) => {
    setState((prev) => {
      const history = [...prev.screenHistory];
      const previous = history.pop();
      const target: ScreenId =
        previous && previous !== prev.activeScreen
          ? previous
          : fallback ?? (prev.role === 'business' ? 'biz_markets' : 'user_feed');
      return {
        ...prev,
        activeScreen: target,
        screenHistory: history,
      };
    });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }, []);

  const setRole = useCallback(
    (role: UserRole) => {
      if (role === 'business' && !state.hasBusinessProfile) {
        setBusinessOnboardingOpen(true);
        return;
      }
      setState((prev) => {
        if (prev.role === role) return prev;
        const nextScreen: ScreenId = role === 'business' ? 'biz_insights' : 'user_feed';
        return {
          ...prev,
          role,
          activeScreen: nextScreen,
          screenHistory: [],
        };
      });
      pushToast(role === 'business' ? 'Switched to Business Studio' : 'Switched to User Feed');
      window.scrollTo({ top: 0, behavior: 'smooth' });
    },
    [pushToast, state.hasBusinessProfile],
  );

  const completeBusinessOnboarding = useCallback(
    (payload: {
      businessName: string;
      category: MarketCategory;
      district: string;
      logoUrl?: string;
      phone: string;
    }) => {
      const cleanName = payload.businessName.trim();
      if (!cleanName) return;
      const cleanDistrict = payload.district.trim() || 'Kathmandu';
      const cleanPhone = payload.phone.trim() || state.user.phone;
      const cleanHandle = '@' + cleanName.toLowerCase().replace(/[^a-z0-9]/g, '').slice(0, 16);
      const fallbackAvatar = categoryFallbackAvatar(payload.category);
      const fallbackCover = categoryFallbackCover(payload.category);
      const newId = `mkt-${Date.now()}`;
      const newMarket: Market = {
        id: newId,
        code: `STORE #EZ-${state.markets.length + 1}`,
        name: cleanName,
        category: payload.category,
        neighborhood: cleanDistrict,
        address: `Mandala Lane, ${cleanDistrict}`,
        distanceKm: 0.3,
        etaMinutes: 10,
        verified: true,
        opens: '8:00 AM',
        closes: '8:00 PM',
        badge: 'Open Now',
        avatarUrl: payload.logoUrl?.trim() || fallbackAvatar,
        coverUrl: fallbackCover,
        rating: 5.0,
        reviewCount: 0,
        ownedByBusiness: true,
        mapX: 46,
        mapY: 42,
        highlightDeal: `${cleanName.split(' ')[0]} • New`,
        highlightColor: 'primary',
      };

      setBusinessOnboardingOpen(false);
      setState((prev) => ({
        ...prev,
        hasBusinessProfile: true,
        role: 'business',
        activeScreen: 'biz_insights',
        screenHistory: [],
        selectedMarketId: newId,
        markets: [newMarket, ...prev.markets],
        businessSettings: {
          ...prev.businessSettings,
          businessName: cleanName,
          handle: cleanHandle,
          category: payload.category,
          district: cleanDistrict,
          phone: cleanPhone,
          logoUrl: payload.logoUrl?.trim() || fallbackAvatar,
        },
      }));
      pushToast('Business profile created! Business mode unlocked', 'success');
      window.scrollTo({ top: 0, behavior: 'smooth' });
    },
    [pushToast, state.markets.length, state.user.phone],
  );

  const updateBusinessProfile = useCallback(
    (payload: {
      businessName: string;
      category: MarketCategory;
      district: string;
      phone: string;
      logoUrl?: string;
      latitude?: number;
      longitude?: number;
      wardArea?: string;
      city?: string;
    }) => {
      const cleanName = payload.businessName.trim();
      setState((prev) => {
        const nextLat = payload.latitude ?? prev.businessSettings.latitude ?? 27.7154;
        const nextLng = payload.longitude ?? prev.businessSettings.longitude ?? 85.3123;
        const nextWard = payload.wardArea?.trim() || prev.businessSettings.wardArea || 'Thamel';
        const nextCity = payload.city?.trim() || payload.district.trim() || prev.businessSettings.city || 'Kathmandu';
        return {
          ...prev,
          businessSettings: {
            ...prev.businessSettings,
            businessName: cleanName || prev.businessSettings.businessName,
            category: payload.category,
            district: nextCity,
            city: nextCity,
            wardArea: nextWard,
            latitude: nextLat,
            longitude: nextLng,
            phone: payload.phone.trim() || prev.businessSettings.phone,
            logoUrl: payload.logoUrl?.trim() || prev.businessSettings.logoUrl,
          },
          markets: prev.markets.map((m) =>
            m.id === prev.selectedMarketId || m.ownedByBusiness
              ? {
                  ...m,
                  name: cleanName || m.name,
                  category: payload.category,
                  neighborhood: `${nextWard}, ${nextCity}`,
                  address: `${nextWard}, ${nextCity}`,
                  latitude: nextLat,
                  longitude: nextLng,
                  wardArea: nextWard,
                  city: nextCity,
                }
              : m,
          ),
        };
      });
      pushToast('Store profile & GPS coordinates saved', 'success');
    },
    [pushToast],
  );

  const setLanguageRegion = useCallback(
    (languageRegion: string) => {
      setState((prev) => ({ ...prev, languageRegion }));
      pushToast(`Region updated to ${languageRegion}`);
    },
    [pushToast],
  );

  const toggleStoreOpen = useCallback(() => {
    setState((prev) => {
      const next = !(prev.businessSettings.storeOpen ?? true);
      pushToast(next ? 'Storefront is now OPEN' : 'Storefront PAUSED', 'success');
      return {
        ...prev,
        businessSettings: {
          ...prev.businessSettings,
          storeOpen: next,
        },
      };
    });
  }, [pushToast]);

  const verifyMerchantQr = useCallback(
    (rawCode: string): Offer | null => {
      const cleaned = rawCode.trim().toLowerCase().replace(/^qr\s*#?/, '').replace(/^card\s*#?/, '');
      if (!cleaned) return null;
      const match = state.offers.find(
        (o) => o.qrSlug.toLowerCase() === cleaned || o.qrCode.toLowerCase().includes(cleaned),
      );
      if (!match) return null;
      setState((prev) => ({
        ...prev,
        offers: prev.offers.map((o) =>
          o.id === match.id
            ? {
                ...o,
                scansToday: o.scansToday + 1,
                claimedCount: o.claimedCount + 1,
                viewsCount: (o.viewsCount ?? 140) + 1,
              }
            : o,
        ),
      }));
      pushToast(`Verified & redeemed ${match.qrCode}!`, 'success');
      return match;
    },
    [pushToast, state.offers],
  );

  const signIn = useCallback(
    (opts: { role?: UserRole; countryCode: string; phone: string; mpin: string; name?: string }) => {
      const storeName = opts.name?.trim();
      setAuthSession(buildVendorAuthSession(Boolean(storeName)));
      setState((prev) => ({
        ...prev,
        isAuthenticated: true,
        role: 'business',
        hasBusinessProfile: true,
        activeScreen: 'biz_insights',
        screenHistory: [],
        user: {
          ...prev.user,
          countryCode: opts.countryCode,
          phone: opts.phone || prev.user.phone,
          mpin: opts.mpin || prev.user.mpin,
          name: storeName || prev.user.name,
        },
        businessSettings: {
          ...prev.businessSettings,
          businessName: storeName || prev.businessSettings.businessName,
          phone: `${opts.countryCode} ${opts.phone || prev.user.phone}`,
        },
      }));
      window.history.pushState(null, '', '/vendor/dashboard');
      pushToast(storeName ? `Registered & signed in to ${storeName}` : 'Signed in to Ezeyway Vendor Portal', 'success');
    },
    [pushToast],
  );

  const signOut = useCallback(() => {
    setAuthSession(null);
    setBusinessOnboardingOpen(false);
    setSavedDrawerOpen(false);
    setMerchantScannerOpen(false);
    setState((prev) => ({
      ...prev,
      isAuthenticated: false,
      role: 'business',
      activeScreen: 'login',
      screenHistory: [],
    }));
    window.history.pushState(null, '', '/vendor/login');
    pushToast('Signed out of Ezeyway Vendor Portal');
  }, [pushToast]);

  const toggleDarkMode = useCallback(() => {
    setState((prev) => ({ ...prev, darkMode: !prev.darkMode }));
  }, []);

  const toggleLike = useCallback((offerId: string) => {
    setState((prev) => ({
      ...prev,
      offers: prev.offers.map((o) =>
        o.id === offerId
          ? {
              ...o,
              likedByUser: !o.likedByUser,
              likes: o.likedByUser ? Math.max(0, o.likes - 1) : o.likes + 1,
            }
          : o,
      ),
    }));
  }, []);

  const toggleSave = useCallback(
    (offerId: string) => {
      let nowSaved = false;
      setState((prev) => ({
        ...prev,
        offers: prev.offers.map((o) => {
          if (o.id !== offerId) return o;
          nowSaved = !o.savedByUser;
          return { ...o, savedByUser: nowSaved };
        }),
      }));
      pushToast(nowSaved ? 'Saved offer to your profile' : 'Removed from saved offers');
    },
    [pushToast],
  );

  const addComment = useCallback(
    (offerId: string, text: string) => {
      const trimmed = text.trim();
      if (!trimmed) return;
      setState((prev) => ({
        ...prev,
        offers: prev.offers.map((o) =>
          o.id === offerId
            ? {
                ...o,
                comments: [
                  ...o.comments,
                  {
                    id: `cmt-${Date.now()}`,
                    author: prev.user.name.split(' ')[0] + '.',
                    text: trimmed,
                    createdAt: 'Just now',
                  },
                ],
              }
            : o,
        ),
      }));
      pushToast('Comment posted', 'success');
    },
    [pushToast],
  );

  const openOfferDetail = useCallback((offerId: string) => {
    setState((prev) => {
      const offer = prev.offers.find((o) => o.id === offerId);
      if (!offer) return prev;
      const screenMap: Record<OfferTemplate, ScreenId> = {
        flash: 'offer_flash',
        bundle: 'offer_bundle',
        grand: 'offer_grand',
        loyalty: 'offer_loyalty',
      };
      return {
        ...prev,
        selectedOfferId: offerId,
        screenHistory: [...prev.screenHistory.slice(-12), prev.activeScreen],
        activeScreen: screenMap[offer.template],
      };
    });
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }, []);

  const claimOffer = useCallback(
    (offerId: string) => {
      setState((prev) => ({
        ...prev,
        offers: prev.offers.map((o) => {
          if (o.id !== offerId || o.claimedByUser) return o;
          return {
            ...o,
            claimedByUser: true,
            claimedCount: o.claimedCount + 1,
            savedByUser: true,
            stockRemaining:
              typeof o.stockRemaining === 'number' && o.stockRemaining > 0
                ? o.stockRemaining - 1
                : o.stockRemaining,
          };
        }),
      }));
      pushToast('Offer pass claimed! Show QR code at checkout.', 'success');
    },
    [pushToast],
  );

  const submitReview = useCallback(
    (payload: {
      offerId: string;
      rating: number;
      tags: string[];
      text: string;
      photoUrl?: string;
    }) => {
      const cleanText = payload.text.trim();
      if (!cleanText) return;
      setState((prev) => {
        const offer = prev.offers.find((o) => o.id === payload.offerId) ?? prev.offers[0];
        if (!offer) return prev;
        const newReview = {
          id: `rev-${Date.now()}`,
          offerId: offer.id,
          marketId: offer.marketId,
          authorName: `${prev.user.name.split(' ')[0]} ${prev.user.name.split(' ')[1]?.[0] ?? 'K'}.`,
          authorHandle: prev.user.handle,
          rating: payload.rating,
          tags: payload.tags,
          text: cleanText,
          qrCode: offer.qrCode,
          timeAgo: 'Just now',
          photoUrl: payload.photoUrl,
          createdByCurrentUser: true,
        };
        const updatedOffers = prev.offers.map((o) => {
          if (o.id !== offer.id) return o;
          const total = o.rating * o.reviewCount + payload.rating;
          const newCount = o.reviewCount + 1;
          return {
            ...o,
            reviewCount: newCount,
            scansToday: o.scansToday + 1,
            rating: Number((total / newCount).toFixed(1)),
          };
        });
        const updatedMarkets = prev.markets.map((m) => {
          if (m.id !== offer.marketId) return m;
          const total = m.rating * m.reviewCount + payload.rating;
          const newCount = m.reviewCount + 1;
          return {
            ...m,
            reviewCount: newCount,
            rating: Number((total / newCount).toFixed(1)),
          };
        });
        return {
          ...prev,
          reviews: [newReview, ...prev.reviews],
          offers: updatedOffers,
          markets: updatedMarkets,
          activeScreen: prev.role === 'business' ? 'biz_reviews' : 'user_profile',
          screenHistory: [],
        };
      });
      pushToast('Verified QR review published!', 'success');
      window.scrollTo({ top: 0, behavior: 'smooth' });
    },
    [pushToast],
  );

  const replyToReview = useCallback(
    (reviewId: string, replyText: string) => {
      const trimmed = replyText.trim();
      if (!trimmed) return;
      setState((prev) => ({
        ...prev,
        reviews: prev.reviews.map((r) =>
          r.id === reviewId
            ? { ...r, businessReply: trimmed, repliedAt: 'Just now' }
            : r,
        ),
      }));
      pushToast('Business reply sent', 'success');
    },
    [pushToast],
  );

  const scanLoyaltyStamp = useCallback(() => {
    setState((prev) => {
      const nextStamps = Math.min(prev.loyaltyCard.goal, prev.loyaltyCard.stamps + 1);
      if (nextStamps === prev.loyaltyCard.stamps) return prev;
      const newLog = {
        id: `log-${Date.now()}`,
        offerTitle: nextStamps === prev.loyaltyCard.goal ? 'Reward Unlocked!' : 'Himalayan Sourdough Box',
        dateLabel: 'Today',
        qrCode: `QR #EZ-${701 + nextStamps}`,
        deltaLabel: '+1 Stamp',
      };
      return {
        ...prev,
        loyaltyCard: {
          ...prev.loyaltyCard,
          stamps: nextStamps,
          logs: [newLog, ...prev.loyaltyCard.logs],
        },
        offers: prev.offers.map((o) =>
          o.template === 'loyalty' ? { ...o, scansToday: o.scansToday + 1 } : o,
        ),
      };
    });
    pushToast('Stamp collected! Check your loyalty card.', 'success');
  }, [pushToast]);

  const redeemLoyaltyReward = useCallback(() => {
    setState((prev) => ({
      ...prev,
      loyaltyCard: {
        ...prev.loyaltyCard,
        stamps: 0,
        logs: [
          {
            id: `log-${Date.now()}`,
            offerTitle: `Redeemed: ${prev.loyaltyCard.rewardTitle}`,
            dateLabel: 'Today',
            qrCode: prev.loyaltyCard.cardCode,
            deltaLabel: 'Redeemed',
          },
          ...prev.loyaltyCard.logs,
        ],
      },
    }));
    pushToast('Free bakery box redeemed! Fresh card started.', 'success');
  }, [pushToast]);

  const setStudioTemplate = useCallback((studioTemplate: OfferTemplate) => {
    setState((prev) => ({ ...prev, studioTemplate }));
  }, []);

  const setSelectedMarket = useCallback((selectedMarketId: string) => {
    setState((prev) => ({ ...prev, selectedMarketId }));
  }, []);

  const startCreateMarket = useCallback(() => {
    setState((prev) => ({
      ...prev,
      editingMarketId: null,
      screenHistory: [...prev.screenHistory.slice(-12), prev.activeScreen],
      activeScreen: 'list_market',
    }));
  }, []);

  const startEditMarket = useCallback((marketId: string) => {
    setState((prev) => ({
      ...prev,
      editingMarketId: marketId,
      screenHistory: [...prev.screenHistory.slice(-12), prev.activeScreen],
      activeScreen: 'list_market',
    }));
  }, []);

  const saveMarket = useCallback(
    (payload: {
      id?: string;
      name: string;
      category: MarketCategory;
      address: string;
      opens: string;
      closes: string;
      coverUrl?: string;
      latitude?: number;
      longitude?: number;
      wardArea?: string;
      city?: string;
    }): Market => {
      const initials = payload.name
        .split(' ')
        .filter(Boolean)
        .slice(0, 2)
        .map((w) => w[0]?.toUpperCase() ?? '')
        .join('');
      const fallbackAvatar = categoryFallbackAvatar(payload.category);
      const fallbackCover = categoryFallbackCover(payload.category);

      let saved!: Market;
      setState((prev) => {
        const lat = payload.latitude ?? prev.businessSettings.latitude ?? 27.7154;
        const lng = payload.longitude ?? prev.businessSettings.longitude ?? 85.3123;
        const wardArea = payload.wardArea?.trim() || payload.address.split(',')[0]?.trim() || 'Thamel';
        const city = payload.city?.trim() || payload.address.split(',')[1]?.trim() || 'Kathmandu';

        if (payload.id) {
          const updated = prev.markets.map((m) => {
            if (m.id !== payload.id) return m;
            saved = {
              ...m,
              name: payload.name,
              category: payload.category,
              address: payload.address,
              neighborhood: `${wardArea}, ${city}`,
              opens: payload.opens,
              closes: payload.closes,
              coverUrl: payload.coverUrl || m.coverUrl,
              latitude: lat,
              longitude: lng,
              wardArea,
              city,
            };
            return saved;
          });
          return {
            ...prev,
            markets: updated,
            editingMarketId: null,
            activeScreen: 'biz_markets',
            screenHistory: [],
          };
        }

        const num = String(prev.markets.length + 1).padStart(2, '0');
        saved = {
          id: `mkt-${Date.now()}`,
          code: `STORE #${initials || 'MK'}-${num}`,
          name: payload.name,
          category: payload.category,
          neighborhood: `${wardArea}, ${city}`,
          address: payload.address,
          distanceKm: Number((0.2 + Math.random() * 0.9).toFixed(1)),
          opens: payload.opens,
          closes: payload.closes,
          badge: 'New',
          avatarUrl: fallbackAvatar,
          coverUrl: payload.coverUrl || fallbackCover,
          rating: 5.0,
          reviewCount: 0,
          ownedByBusiness: true,
          mapX: 35 + Math.floor(Math.random() * 35),
          mapY: 32 + Math.floor(Math.random() * 40),
          latitude: lat,
          longitude: lng,
          wardArea,
          city,
          highlightDeal: `${payload.name.split(' ')[0]} • New`,
          highlightColor: 'primary',
        };
        return {
          ...prev,
          markets: [...prev.markets, saved],
          selectedMarketId: saved.id,
          editingMarketId: null,
          activeScreen: 'biz_markets',
          screenHistory: [],
        };
      });
      pushToast(payload.id ? 'Market & GPS pin updated' : 'New market published with GPS coordinates!', 'success');
      return saved;
    },
    [pushToast],
  );

  const publishOffer = useCallback(
    (payload: {
      marketId: string;
      template: OfferTemplate;
      title: string;
      badgeLabel: string;
      validUntil: string;
      description: string;
      priceCurrent?: string;
      priceOriginal?: string;
      imageUrl?: string;
      stockLimit?: number;
      countdownSeconds?: number;
    }): Offer => {
      const codeNum = 410 + Math.floor(Math.random() * 500);
      const prefix = payload.template === 'loyalty' ? 'CARD' : 'QR';
      const defaultImg =
        payload.template === 'bundle'
          ? DESIGN_IMAGES.offerTea
          : payload.template === 'grand'
          ? DESIGN_IMAGES.offerGrocery
          : DESIGN_IMAGES.offerBakery;
      const badgeTone =
        payload.template === 'flash'
          ? 'accent'
          : payload.template === 'grand'
          ? 'tertiary'
          : 'secondary';

      const parentMarket = state.markets.find((m) => m.id === payload.marketId);
      const inheritedLat = parentMarket?.latitude ?? state.businessSettings.latitude ?? 27.7154;
      const inheritedLng = parentMarket?.longitude ?? state.businessSettings.longitude ?? 85.3123;
      const inheritedWard = parentMarket?.wardArea ?? state.businessSettings.wardArea ?? 'Thamel';
      const inheritedCity = parentMarket?.city ?? state.businessSettings.city ?? 'Kathmandu';

      const newOffer: Offer = {
        id: `off-${Date.now()}`,
        marketId: payload.marketId,
        template: payload.template,
        status: 'live',
        title: payload.title.trim(),
        description:
          payload.description.trim() ||
          'Fresh local market offer. Scan the counter QR at pickup to claim and leave a verified review.',
        badgeLabel: payload.badgeLabel.trim() || 'LIVE',
        badgeTone,
        qrCode: `${prefix} #EZ-${codeNum}`,
        qrSlug: `ez-${codeNum}`,
        scheduleLabel: `${inheritedWard}, ${inheritedCity} · ${payload.validUntil || 'Today'}`,
        validUntil: payload.validUntil || 'Today',
        imageUrl: payload.imageUrl || defaultImg,
        rating: 5.0,
        reviewCount: 0,
        likes: 0,
        likedByUser: false,
        savedByUser: false,
        claimedCount: 0,
        scansToday: 1,
        claimedByUser: false,
        latitude: inheritedLat,
        longitude: inheritedLng,
        wardArea: inheritedWard,
        city: inheritedCity,
        priceCurrent: payload.priceCurrent || 'NPR 350',
        priceOriginal: payload.priceOriginal || 'NPR 500',
        stockRemaining: payload.stockLimit ?? 25,
        stockTotal: payload.stockLimit ?? 25,
        countdownSeconds: payload.countdownSeconds ?? 4 * 3600,
        savingsLabel: 'Save NPR 150',
        bundleItems: [
          { title: '1st Item', subtitle: 'Regular price', priceLabel: 'NPR 250', icon: 'local_cafe' },
          { title: '2nd Item', subtitle: 'Equal or lesser value', priceLabel: 'FREE', isFree: true, icon: 'redeem' },
        ],
        validDates: `Through ${payload.validUntil || 'Dec 31'}`,
        storeHours: '8 AM – 8 PM',
        limitLabel: '1 per user',
        rewardText: 'Free Reward Item',
        comments: [],
      };

      setState((prev) => ({
        ...prev,
        offers: [newOffer, ...prev.offers],
        selectedOfferId: newOffer.id,
        activeScreen: 'biz_offers',
        screenHistory: [],
      }));
      pushToast(`Published "${newOffer.title}" with ${newOffer.qrCode}`, 'success');
      return newOffer;
    },
    [pushToast],
  );

  const updateOfferStatus = useCallback(
    (offerId: string, status: OfferStatus) => {
      setState((prev) => ({
        ...prev,
        offers: prev.offers.map((o) => (o.id === offerId ? { ...o, status } : o)),
      }));
      pushToast(`Offer moved to ${status}`);
    },
    [pushToast],
  );

  const bulkUpdateOfferStatus = useCallback(
    (offerIds: string[], status: OfferStatus) => {
      if (offerIds.length === 0) return;
      const targetSet = new Set(offerIds);
      setState((prev) => ({
        ...prev,
        offers: prev.offers.map((o) => (targetSet.has(o.id) ? { ...o, status } : o)),
      }));
      pushToast(`Updated ${offerIds.length} offer(s) to ${status}`, 'success');
    },
    [pushToast],
  );

  const updateOffer = useCallback(
    (
      offerId: string,
      updates: Partial<Pick<Offer, 'title' | 'badgeLabel' | 'validUntil' | 'description' | 'status'>>,
    ) => {
      setState((prev) => ({
        ...prev,
        offers: prev.offers.map((o) => (o.id === offerId ? { ...o, ...updates } : o)),
      }));
      pushToast('Offer updated', 'success');
    },
    [pushToast],
  );

  const toggleRequireQr = useCallback(() => {
    setState((prev) => ({
      ...prev,
      businessSettings: {
        ...prev.businessSettings,
        requireQrForReview: !prev.businessSettings.requireQrForReview,
      },
    }));
  }, []);

  const toggleReviewAlerts = useCallback(() => {
    setState((prev) => ({
      ...prev,
      businessSettings: {
        ...prev.businessSettings,
        instantReviewAlerts: !prev.businessSettings.instantReviewAlerts,
      },
    }));
  }, []);

  const addStaffMember = useCallback(
    (name: string, role: string) => {
      const trimmed = name.trim();
      if (!trimmed) return;
      setState((prev) => ({
        ...prev,
        businessSettings: {
          ...prev.businessSettings,
          staff: [
            ...prev.businessSettings.staff,
            { id: `st-${Date.now()}`, name: trimmed, role: role.trim() || 'Counter Staff', active: true },
          ],
        },
      }));
      pushToast(`Invited ${trimmed} to QR scanner team`, 'success');
    },
    [pushToast],
  );

  const toggleStaffActive = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      businessSettings: {
        ...prev.businessSettings,
        staff: prev.businessSettings.staff.map((s) =>
          s.id === id ? { ...s, active: !s.active } : s,
        ),
      },
    }));
  }, []);

  const getMarket = useCallback(
    (marketId: string) => state.markets.find((m) => m.id === marketId),
    [state.markets],
  );

  const getOffer = useCallback(
    (offerId: string) => state.offers.find((o) => o.id === offerId),
    [state.offers],
  );

  const resetDemo = useCallback(() => {
    localStorage.removeItem(STORAGE_KEY);
    localStorage.removeItem(ACTIVE_ROLE_KEY);
    setAuthSession(null);
    setBusinessOnboardingOpen(false);
    setSavedDrawerOpen(false);
    setMerchantScannerOpen(false);
    setState({
      ...INITIAL_STATE,
      role: 'business',
      hasBusinessProfile: true,
      activeScreen: 'login',
    });
    window.history.pushState(null, '', '/vendor/login');
    pushToast('Demo data reset');
  }, [pushToast]);

  const value = useMemo<AppContextValue>(
    () => ({
      state,
      authSession,
      toasts,
      businessOnboardingOpen,
      setBusinessOnboardingOpen,
      savedDrawerOpen,
      setSavedDrawerOpen,
      merchantScannerOpen,
      setMerchantScannerOpen,
      dismissToast,
      pushToast,
      navigate,
      goBack,
      setRole,
      completeBusinessOnboarding,
      updateBusinessProfile,
      setLanguageRegion,
      toggleStoreOpen,
      verifyMerchantQr,
      signIn,
      signOut,
      toggleDarkMode,
      toggleLike,
      toggleSave,
      addComment,
      openOfferDetail,
      claimOffer,
      submitReview,
      replyToReview,
      scanLoyaltyStamp,
      redeemLoyaltyReward,
      setStudioTemplate,
      setSelectedMarket,
      startCreateMarket,
      startEditMarket,
      saveMarket,
      publishOffer,
      updateOfferStatus,
      bulkUpdateOfferStatus,
      updateOffer,
      toggleRequireQr,
      toggleReviewAlerts,
      addStaffMember,
      toggleStaffActive,
      getMarket,
      getOffer,
      resetDemo,
    }),
    [
      state,
      authSession,
      toasts,
      businessOnboardingOpen,
      savedDrawerOpen,
      merchantScannerOpen,
      dismissToast,
      pushToast,
      navigate,
      goBack,
      setRole,
      completeBusinessOnboarding,
      updateBusinessProfile,
      setLanguageRegion,
      toggleStoreOpen,
      verifyMerchantQr,
      signIn,
      signOut,
      toggleDarkMode,
      toggleLike,
      toggleSave,
      addComment,
      openOfferDetail,
      claimOffer,
      submitReview,
      replyToReview,
      scanLoyaltyStamp,
      redeemLoyaltyReward,
      setStudioTemplate,
      setSelectedMarket,
      startCreateMarket,
      startEditMarket,
      saveMarket,
      publishOffer,
      updateOfferStatus,
      bulkUpdateOfferStatus,
      updateOffer,
      toggleRequireQr,
      toggleReviewAlerts,
      addStaffMember,
      toggleStaffActive,
      getMarket,
      getOffer,
      resetDemo,
    ],
  );

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
}

export function useApp() {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useApp must be used inside AppProvider');
  return ctx;
}
