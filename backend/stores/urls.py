from django.urls import path

from .views import (
    FavoriteStoreDetailView,
    FavoriteStoreListView,
    PublicStoreListView,
    VendorStoreCreateView,
    VendorStoreDetailView,
    VendorStoreLocationUpdateView,
)

urlpatterns = [
    path("", PublicStoreListView.as_view(), name="public-stores-list"),
    path("favorites/", FavoriteStoreListView.as_view(), name="favorite-stores-list"),
    path("favorites/<uuid:store_id>/", FavoriteStoreDetailView.as_view(), name="favorite-store-detail"),
    path("vendor/", VendorStoreCreateView.as_view(), name="vendor-stores"),
    path("vendor/<uuid:pk>/", VendorStoreDetailView.as_view(), name="vendor-store-detail"),
    path("vendor/<uuid:pk>/location/", VendorStoreLocationUpdateView.as_view(), name="vendor-store-location"),
]
