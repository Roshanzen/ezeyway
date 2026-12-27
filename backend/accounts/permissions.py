from rest_framework.permissions import BasePermission

from .models import AppMembership, VendorProfile


class IsCustomerMember(BasePermission):
    """Allows access only to authenticated users with an ACTIVE CUSTOMER app membership."""

    def has_permission(self, request, view) -> bool:
        user = request.user
        if not user or not user.is_authenticated or not user.is_active:
            return False
        return AppMembership.objects.filter(
            user=user,
            app_code=AppMembership.AppCode.CUSTOMER,
            status=AppMembership.Status.ACTIVE,
        ).exists()


class IsApprovedVendor(BasePermission):
    """Allows access only to authenticated users with ACTIVE VENDOR membership and APPROVED VendorProfile."""

    def has_permission(self, request, view) -> bool:
        user = request.user
        if not user or not user.is_authenticated or not user.is_active:
            return False
        has_membership = AppMembership.objects.filter(
            user=user,
            app_code=AppMembership.AppCode.VENDOR,
            status=AppMembership.Status.ACTIVE,
        ).exists()
        if not has_membership:
            return False
        return VendorProfile.objects.filter(
            user=user,
            approval_status=VendorProfile.ApprovalStatus.APPROVED,
        ).exists()


class IsVendorOwner(BasePermission):
    """Object-level ownership enforcement for vendor-owned resources."""

    def has_object_permission(self, request, view, obj) -> bool:
        user = request.user
        if not user or not user.is_authenticated:
            return False
        owner = getattr(obj, "user", None)
        if owner is not None:
            return owner.id == user.id
        owner_id = getattr(obj, "user_id", None)
        if owner_id is not None:
            return owner_id == user.id
        return False


class IsAdminStaff(BasePermission):
    """Requires explicit Django staff/admin privileges."""

    def has_permission(self, request, view) -> bool:
        user = request.user
        return bool(user and user.is_authenticated and user.is_active and user.is_staff)
