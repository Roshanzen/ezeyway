import React from 'react';
import { AppProvider, useApp } from './state/AppContext';
import { ToastStack } from './components/ToastStack';
import { LoginScreen } from './screens/LoginScreen';
import { BusinessMarketsScreen } from './screens/BusinessMarketsScreen';
import { BusinessOfferStudioScreen } from './screens/BusinessOfferStudioScreen';
import { BusinessOffersScreen } from './screens/BusinessOffersScreen';
import { BusinessInsightsScreen } from './screens/BusinessInsightsScreen';
import { BusinessProfileScreen } from './screens/BusinessProfileScreen';
import { BusinessQrPosterScreen } from './screens/BusinessQrPosterScreen';
import { BusinessReviewsScreen } from './screens/BusinessReviewsScreen';
import { ListNewMarketScreen } from './screens/ListNewMarketScreen';

function VendorPortalRouter() {
  const { state } = useApp();

  const renderScreen = () => {
    if (!state.isAuthenticated || state.activeScreen === 'login') {
      return <LoginScreen />;
    }
    switch (state.activeScreen) {
      case 'biz_markets':
        return <BusinessMarketsScreen />;
      case 'biz_studio':
        return <BusinessOfferStudioScreen />;
      case 'biz_offers':
        return <BusinessOffersScreen />;
      case 'biz_profile':
        return <BusinessProfileScreen />;
      case 'biz_qr_poster':
        return <BusinessQrPosterScreen />;
      case 'biz_reviews':
        return <BusinessReviewsScreen />;
      case 'list_market':
        return <ListNewMarketScreen />;
      case 'biz_insights':
      default:
        return <BusinessInsightsScreen />;
    }
  };

  return (
    <>
      {renderScreen()}
      <ToastStack />
    </>
  );
}

export default function App() {
  return (
    <AppProvider>
      <VendorPortalRouter />
    </AppProvider>
  );
}
