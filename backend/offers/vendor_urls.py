from django.urls import path

from offers.views import VendorOfferDetailView, VendorOfferListCreateView

urlpatterns = [
    path("offers/", VendorOfferListCreateView.as_view(), name="vendor-scoped-offers"),
    path("offers/<uuid:pk>/", VendorOfferDetailView.as_view(), name="vendor-scoped-offer-detail"),
]
