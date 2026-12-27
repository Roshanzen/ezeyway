from django.contrib import admin

from .models import Offer


@admin.register(Offer)
class OfferAdmin(admin.ModelAdmin):
    list_display = ("title", "qr_code", "store", "deal_price", "claimed_count", "total_slots", "status", "expires_at")
    list_filter = ("status", "store")
    search_fields = ("title", "qr_code", "store__name")
