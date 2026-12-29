from django.contrib import admin

from .models import BoostListing, Offer, OfferComment, OfferLike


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


@admin.register(OfferLike)
class OfferLikeAdmin(admin.ModelAdmin):
    list_display = ("offer", "user", "created_at")
    list_filter = ("created_at",)
    search_fields = ("offer__title", "user__phone_e164")


@admin.register(OfferComment)
class OfferCommentAdmin(admin.ModelAdmin):
    list_display = ("offer", "user", "rating", "text", "created_at")
    list_filter = ("rating", "created_at")
    search_fields = ("offer__title", "user__phone_e164", "text")
