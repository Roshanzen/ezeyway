from django.contrib import admin

from .models import AppMembership, AuditLog, OTPChallenge, RefreshTokenRecord, User, VendorProfile


@admin.register(User)
class UserAdmin(admin.ModelAdmin):
    list_display = ("phone_e164", "full_name", "phone_verified", "is_active", "is_staff", "created_at")
    search_fields = ("phone_e164", "full_name", "email")
    list_filter = ("phone_verified", "is_active", "is_staff")


@admin.register(AppMembership)
class AppMembershipAdmin(admin.ModelAdmin):
    list_display = ("user", "app_code", "status", "updated_at")
    list_filter = ("app_code", "status")
    search_fields = ("user__phone_e164",)


@admin.register(VendorProfile)
class VendorProfileAdmin(admin.ModelAdmin):
    list_display = ("business_name", "user", "approval_status", "locality", "district", "is_open", "updated_at")
    list_filter = ("approval_status", "is_open", "district")
    search_fields = ("business_name", "user__phone_e164", "locality")


@admin.register(OTPChallenge)
class OTPChallengeAdmin(admin.ModelAdmin):
    list_display = ("id", "phone_e164", "purpose", "attempt_count", "max_attempts", "expires_at", "consumed_at", "invalidated_at")
    list_filter = ("purpose", "sms_provider")
    search_fields = ("phone_e164",)


@admin.register(RefreshTokenRecord)
class RefreshTokenRecordAdmin(admin.ModelAdmin):
    list_display = ("user", "jti", "device_id", "expires_at", "revoked_at", "created_at")
    search_fields = ("user__phone_e164", "jti")


@admin.register(AuditLog)
class AuditLogAdmin(admin.ModelAdmin):
    list_display = ("event_type", "phone_e164", "ip_address", "created_at")
    list_filter = ("event_type",)
    search_fields = ("phone_e164", "event_type")
