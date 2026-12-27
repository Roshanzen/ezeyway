from django.contrib import admin

from .models import Store


@admin.register(Store)
class StoreAdmin(admin.ModelAdmin):
    list_display = ("name", "vendor", "category", "locality", "district", "is_open", "is_verified", "updated_at")
    list_filter = ("is_open", "is_verified", "category", "district")
    search_fields = ("name", "locality", "district", "vendor__business_name")
