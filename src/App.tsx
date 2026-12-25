import React, { useState } from 'react';
import { AppProvider, useApp } from './state/AppContext';
import { ToastStack } from './components/ToastStack';
import { QrScannerModal } from './components/QrScannerModal';
import { LoginScreen } from './screens/LoginScreen';
import { UserOfferFeedScreen } from './screens/UserOfferFeedScreen';
import { UserMarketsScreen } from './screens/UserMarketsScreen';
import { UserProfileScreen } from './screens/UserProfileScreen';
import { QrOfferReviewScreen } from './screens/QrOfferReviewScreen';
import { BusinessMarketsScreen } from './screens/BusinessMarketsScreen';
import { BusinessOfferStudioScreen } from './screens/BusinessOfferStudioScreen';
import { BusinessOffersScreen } from './screens/BusinessOffersScreen';
import { BusinessInsightsScreen } from './screens/BusinessInsightsScreen';
import { BusinessProfileScreen } from './screens/BusinessProfileScreen';
import { BusinessQrPosterScreen } from './screens/BusinessQrPosterScreen';
import { BusinessReviewsScreen } from './screens/BusinessReviewsScreen';
import { ListNewMarketScreen } from './screens/ListNewMarketScreen';
import { FlashDealScreen } from './screens/FlashDealScreen';
import { BundleOfferScreen } from './screens/BundleOfferScreen';
import { GrandOpeningScreen } from './screens/GrandOpeningScreen';
import { LoyaltyStampScreen } from './screens/LoyaltyStampScreen';

function BazaarBoxRouter() {
  const { state } = useApp();
  const [scannerOpen, setScannerOpen] = useState(false);

  const openScanner = () => setScannerOpen(true);

  const renderScreen = () => {
    switch (state.activeScreen) {
      case 'login':
        return <LoginScreen />;
      case 'user_feed':
        return <UserOfferFeedScreen onOpenScanner={openScanner} />;
      case 'user_markets':
        return <UserMarketsScreen onOpenScanner={openScanner} />;
      case 'user_profile':
        return <UserProfileScreen onOpenScanner={openScanner} />;
      case 'qr_review':
        return <QrOfferReviewScreen />;
      case 'offer_flash':
        return <FlashDealScreen />;
      case 'offer_bundle':
        return <BundleOfferScreen />;
      case 'offer_grand':
        return <GrandOpeningScreen />;
      case 'offer_loyalty':
        return <LoyaltyStampScreen />;
      case 'biz_markets':
        return <BusinessMarketsScreen />;
      case 'biz_studio':
        return <BusinessOfferStudioScreen />;
      case 'biz_offers':
        return <BusinessOffersScreen />;
      case 'biz_insights':
        return <BusinessInsightsScreen />;
      case 'biz_profile':
        return <BusinessProfileScreen />;
      case 'biz_qr_poster':
        return <BusinessQrPosterScreen />;
      case 'biz_reviews':
        return <BusinessReviewsScreen />;
      case 'list_market':
        return <ListNewMarketScreen />;
      default:
        return <UserOfferFeedScreen onOpenScanner={openScanner} />;
    }
  };

  return (
    <>
      {renderScreen()}
      <QrScannerModal open={scannerOpen} onClose={() => setScannerOpen(false)} />
      <ToastStack />
    </>
  );
}

export default function App() {
  return (
    <AppProvider>
      <BazaarBoxRouter />
    </AppProvider>
  );
}
