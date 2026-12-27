from django.urls import path

from .views import (
    PublicOfferDetailView,
    PublicOfferListView,
    VendorOfferDetailView,
    VendorOfferListCreateView,
)

urlpatterns = [
    path("", PublicOfferListView.as_view(), name="public-offers-list"),
    path("vendor/", VendorOfferListCreateView.as_view(), name="vendor-offers"),
    path("vendor/<uuid:pk>/", VendorOfferDetailView.as_view(), name="vendor-offer-detail"),
    path("<uuid:pk>/", PublicOfferDetailView.as_view(), name="public-offer-detail"),
]
