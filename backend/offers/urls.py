from django.urls import path

from vouchers.views import VoucherClaimView, VoucherVerifyView

from .views import (
    OfferCommentListCreateView,
    OfferLikeToggleView,
    PublicOfferDetailView,
    PublicOfferListView,
    VendorOfferDetailView,
    VendorOfferListCreateView,
)

urlpatterns = [
    path("", PublicOfferListView.as_view(), name="public-offers-list"),
    path("vendor/", VendorOfferListCreateView.as_view(), name="vendor-offers"),
    path("vendor/<uuid:pk>/", VendorOfferDetailView.as_view(), name="vendor-offer-detail"),
    path("redeem/", VoucherVerifyView.as_view(), name="offer-redeem"),
    path("<uuid:pk>/claim/", VoucherClaimView.as_view(), name="offer-claim"),
    path("<uuid:pk>/like/", OfferLikeToggleView.as_view(), name="offer-like-toggle"),
    path("<uuid:pk>/comments/", OfferCommentListCreateView.as_view(), name="offer-comments"),
    path("<uuid:pk>/", PublicOfferDetailView.as_view(), name="public-offer-detail"),
]
