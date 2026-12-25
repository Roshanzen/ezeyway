import React, { createContext, useContext, useEffect, useState, useCallback, useMemo } from 'react';
import { INITIAL_STATE, DESIGN_IMAGES } from '../data/seedData';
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

const STORAGE_KEY = 'bazaarbox_state_v1';

interface AppContextValue {
  state: AppState;
  toasts: AppToast[];
  dismissToast: (id: string) => void;
  pushToast: (message: string, tone?: AppToast['tone']) => void;
  // Navigation & Auth
  navigate: (screen: ScreenId, opts?: { offerId?: string; marketId?: string; replace?: boolean }) => void;
  goBack: (fallback?: ScreenId) => void;
  setRole: (role: UserRole) => void;
  signIn: (opts: { role: UserRole; countryCode: string; phone: string; mpin: string; name?: string }) => void;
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
  }) => Offer;
  updateOfferStatus: (offerId: string, status: OfferStatus) => void;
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

function loadState(): AppState {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return INITIAL_STATE;
    const parsed = JSON.parse(raw) as Partial<AppState>;
    const seedMarketById = new Map(INITIAL_STATE.markets.map((m) => [m.id, m]));
    const seedOfferById = new Map(INITIAL_STATE.offers.map((o) => [o.id, o]));

    const markets = (parsed.markets ?? INITIAL_STATE.markets).map((m) => {
      const seed = seedMarketById.get(m.id);
      const fallbackAvatar =
        seed?.avatarUrl ??
        (m.category === 'Tea & Matcha'
          ? DESIGN_IMAGES.marketMatcha
          : m.category === 'Organic Grocer'
          ? DESIGN_IMAGES.marketGreenleaf
          : DESIGN_IMAGES.marketBakery);
      const fallbackCover =
        seed?.coverUrl ??
        (m.category === 'Tea & Matcha'
          ? DESIGN_IMAGES.offerMatcha
          : m.category === 'Organic Grocer'
          ? DESIGN_IMAGES.offerGrandOpening
          : DESIGN_IMAGES.offerCroissant);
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
          ? DESIGN_IMAGES.offerMatcha
          : o.template === 'grand'
          ? DESIGN_IMAGES.offerGrandOpening
          : DESIGN_IMAGES.offerCroissant);
      return {
        ...o,
        imageUrl: migrateImageUrl(o.imageUrl, fallbackImg),
      };
    });

    return {
      ...INITIAL_STATE,
      ...parsed,
      markets,
      offers,
      user: {
        ...INITIAL_STATE.user,
        ...(parsed.user ?? {}),
        avatarUrl: migrateImageUrl(parsed.user?.avatarUrl, DESIGN_IMAGES.avatarMaya),
      },
      businessSettings: {
        ...INITIAL_STATE.businessSettings,
        ...(parsed.businessSettings ?? {}),
      },
      loyaltyCard: { ...INITIAL_STATE.loyaltyCard, ...(parsed.loyaltyCard ?? {}) },
    };
  } catch {
    return INITIAL_STATE;
  }
}

export function AppProvider({ children }: { children: React.ReactNode }) {
  const [state, setState] = useState<AppState>(loadState);
  const [toasts, setToasts] = useState<AppToast[]>([]);

  // Persist to localStorage
  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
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
      setState((prev) => {
        if (prev.role === role) return prev;
        const nextScreen: ScreenId = role === 'business' ? 'biz_markets' : 'user_feed';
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
    [pushToast],
  );

  const signIn = useCallback(
    (opts: { role: UserRole; countryCode: string; phone: string; mpin: string; name?: string }) => {
      setState((prev) => ({
        ...prev,
        isAuthenticated: true,
        role: opts.role,
        activeScreen: opts.role === 'business' ? 'biz_markets' : 'user_feed',
        screenHistory: [],
        user: {
          ...prev.user,
          countryCode: opts.countryCode,
          phone: opts.phone || prev.user.phone,
          mpin: opts.mpin || prev.user.mpin,
          name: opts.name?.trim() ? opts.name.trim() : prev.user.name,
        },
      }));
      pushToast(
        opts.role === 'business'
          ? 'Welcome to BazaarBox Business Studio'
          : 'Signed in to BazaarBox',
        'success',
      );
    },
    [pushToast],
  );

  const signOut = useCallback(() => {
    setState((prev) => ({
      ...prev,
      isAuthenticated: false,
      activeScreen: 'login',
      screenHistory: [],
    }));
    pushToast('Signed out of BazaarBox');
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
        offerTitle: nextStamps === prev.loyaltyCard.goal ? 'Reward Unlocked!' : 'Morning Croissant Box',
        dateLabel: 'Today',
        qrCode: `QR #RC-${408 + nextStamps}`,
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
    pushToast('Free croissant box redeemed! Fresh card started.', 'success');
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
    }): Market => {
      const initials = payload.name
        .split(' ')
        .filter(Boolean)
        .slice(0, 2)
        .map((w) => w[0]?.toUpperCase() ?? '')
        .join('');
      const fallbackAvatar =
        payload.category === 'Tea & Matcha'
          ? DESIGN_IMAGES.marketMatcha
          : payload.category === 'Organic Grocer'
          ? DESIGN_IMAGES.marketGreenleaf
          : DESIGN_IMAGES.marketBakery;
      const fallbackCover =
        payload.category === 'Tea & Matcha'
          ? DESIGN_IMAGES.offerMatcha
          : payload.category === 'Organic Grocer'
          ? DESIGN_IMAGES.offerGrandOpening
          : DESIGN_IMAGES.offerCroissant;

      let saved!: Market;
      setState((prev) => {
        if (payload.id) {
          const updated = prev.markets.map((m) => {
            if (m.id !== payload.id) return m;
            saved = {
              ...m,
              name: payload.name,
              category: payload.category,
              address: payload.address,
              neighborhood: payload.address.split(',')[1]?.trim() || m.neighborhood,
              opens: payload.opens,
              closes: payload.closes,
              coverUrl: payload.coverUrl || m.coverUrl,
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
          neighborhood: payload.address.split(',')[1]?.trim() || 'Downtown',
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
      pushToast(payload.id ? 'Market updated' : 'New market published to BazaarBox!', 'success');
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
    }): Offer => {
      const codeNum = 410 + Math.floor(Math.random() * 500);
      const prefix =
        payload.template === 'flash'
          ? 'FL'
          : payload.template === 'bundle'
          ? 'BN'
          : payload.template === 'grand'
          ? 'GO'
          : 'LS';
      const defaultImg =
        payload.template === 'bundle'
          ? DESIGN_IMAGES.offerMatcha
          : payload.template === 'grand'
          ? DESIGN_IMAGES.offerGrandOpening
          : DESIGN_IMAGES.offerCroissant;
      const badgeTone =
        payload.template === 'flash'
          ? 'accent'
          : payload.template === 'grand'
          ? 'tertiary'
          : 'secondary';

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
        qrCode: `${payload.template === 'loyalty' ? 'CARD' : 'QR'} #${prefix}-${codeNum}`,
        qrSlug: `${prefix.toLowerCase()}-${codeNum}`,
        scheduleLabel: `Valid until ${payload.validUntil || 'Today'}`,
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
        priceCurrent: payload.priceCurrent || '$9.50',
        priceOriginal: payload.priceOriginal || '$14.00',
        stockRemaining: 20,
        stockTotal: 20,
        countdownSeconds: 3 * 3600 + 25 * 60,
        savingsLabel: 'Save $6.00',
        bundleItems: [
          { title: '1st Item', subtitle: 'Regular price', priceLabel: '$6.00', icon: 'local_cafe' },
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
    setState(INITIAL_STATE);
    pushToast('Demo data reset');
  }, [pushToast]);

  const value = useMemo<AppContextValue>(
    () => ({
      state,
      toasts,
      dismissToast,
      pushToast,
      navigate,
      goBack,
      setRole,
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
      toasts,
      dismissToast,
      pushToast,
      navigate,
      goBack,
      setRole,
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
