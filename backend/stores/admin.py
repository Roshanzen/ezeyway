from django.contrib import admin

from .models import FavoriteStore, Store


@admin.register(Store)
class StoreAdmin(admin.ModelAdmin):
    list_display = ("name", "vendor", "category", "locality", "district", "is_open", "is_verified", "updated_at")
    list_filter = ("is_open", "is_verified", "category", "district")
    search_fields = ("name", "locality", "district", "vendor__business_name")


@admin.register(FavoriteStore)
class FavoriteStoreAdmin(admin.ModelAdmin):
    list_display = ("user", "store", "created_at")
    search_fields = ("user__phone_e164", "store__name")
