from django.contrib import admin

from .models import Voucher


@admin.register(Voucher)
class VoucherAdmin(admin.ModelAdmin):
    list_display = ("qr_token", "offer", "customer", "status", "claimed_at", "redeemed_at")
    list_filter = ("status",)
    search_fields = ("qr_token", "customer__phone_e164", "offer__title")
