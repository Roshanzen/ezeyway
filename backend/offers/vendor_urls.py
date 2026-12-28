from django.urls import path

from offers.views import VendorBoostListCreateView, VendorOfferDetailView, VendorOfferListCreateView
from vouchers.views import VendorDashboardMetricsView

urlpatterns = [
    path("offers/", VendorOfferListCreateView.as_view(), name="vendor-scoped-offers"),
    path("offers/<uuid:pk>/", VendorOfferDetailView.as_view(), name="vendor-scoped-offer-detail"),
    path("boosts/", VendorBoostListCreateView.as_view(), name="vendor-boosts"),
    path("dashboard/", VendorDashboardMetricsView.as_view(), name="vendor-dashboard-metrics"),
]
