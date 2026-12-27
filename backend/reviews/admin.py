from django.contrib import admin

from .models import Review


@admin.register(Review)
class ReviewAdmin(admin.ModelAdmin):
    list_display = ("store", "customer", "rating", "voucher", "created_at")
    list_filter = ("rating", "store")
    search_fields = ("store__name", "customer__phone_e164", "comment")
