from django.contrib import admin

from .models import BoostListing, Offer


@admin.register(Offer)
class OfferAdmin(admin.ModelAdmin):
    list_display = ("title", "qr_code", "store", "deal_price", "claimed_count", "total_slots", "status", "expires_at")
    list_filter = ("status", "store")
    search_fields = ("title", "qr_code", "store__name")


@admin.register(BoostListing)
class BoostListingAdmin(admin.ModelAdmin):
    list_display = ("offer", "store", "duration_days", "price_npr", "status", "starts_at", "expires_at")
    list_filter = ("status", "duration_days")
    search_fields = ("offer__title", "store__name", "payment_reference")
