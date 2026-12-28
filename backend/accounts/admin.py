from django.contrib import admin
from django.db import transaction
from django.utils import timezone

from stores.models import Store

from .models import AppMembership, AuditLog, OTPChallenge, RefreshTokenRecord, User, VendorProfile


def _sync_vendor_approval_side_effects(vp: VendorProfile, actor=None):
    with transaction.atomic():
        if vp.approval_status == VendorProfile.ApprovalStatus.APPROVED:
            changed = []
            if vp.approved_at is None:
                vp.approved_at = timezone.now()
                changed.append("approved_at")
            if vp.approved_by is None and actor is not None:
                vp.approved_by = actor
                changed.append("approved_by")
            if not vp.is_open:
                vp.is_open = True
                changed.append("is_open")
            if changed:
                vp.save(update_fields=changed)

            AppMembership.objects.update_or_create(
                user=vp.user,
                app_code=AppMembership.AppCode.VENDOR,
                defaults={"status": AppMembership.Status.ACTIVE},
            )
            store, created = Store.objects.get_or_create(
                vendor=vp,
                defaults={
                    "name": vp.business_name,
                    "category": vp.category or "Food & Bakery",
                    "phone_contact": vp.phone_contact or vp.user.phone_e164,
                    "locality": vp.locality or "Thamel",
                    "municipality": vp.municipality or "Kathmandu",
                    "district": vp.district or "Kathmandu",
                    "latitude": vp.latitude or 27.715400,
                    "longitude": vp.longitude or 85.312300,
                    "is_open": True,
                    "is_verified": True,
                },
            )
            if not created and not store.is_verified:
                store.is_verified = True
                store.save(update_fields=["is_verified"])
        elif vp.approval_status in (VendorProfile.ApprovalStatus.REJECTED, VendorProfile.ApprovalStatus.SUSPENDED):
            AppMembership.objects.filter(
                user=vp.user,
                app_code=AppMembership.AppCode.VENDOR,
            ).update(status=AppMembership.Status.SUSPENDED)
            Store.objects.filter(vendor=vp).update(is_verified=False)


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
    actions = ("approve_selected_vendors",)

    def save_model(self, request, obj, form, change):
        super().save_model(request, obj, form, change)
        _sync_vendor_approval_side_effects(obj, actor=request.user)

    @admin.action(description="Approve selected vendor stores")
    def approve_selected_vendors(self, request, queryset):
        for vp in queryset:
            vp.approval_status = VendorProfile.ApprovalStatus.APPROVED
            vp.approved_at = vp.approved_at or timezone.now()
            vp.approved_by = vp.approved_by or request.user
            vp.is_open = True
            vp.save()
            _sync_vendor_approval_side_effects(vp, actor=request.user)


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
