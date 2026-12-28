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

    message = "Approved merchant store access is required to perform this action."

    def has_permission(self, request, view) -> bool:
        user = request.user
        if not user or not user.is_authenticated or not user.is_active:
            return False
        vp = VendorProfile.objects.filter(user=user).first()
        if vp is None:
            self.message = "Merchant store profile required. Please register your store first."
            return False
        if vp.approval_status != VendorProfile.ApprovalStatus.APPROVED:
            self.message = f"Your merchant store ({vp.business_name}) is {vp.approval_status}. Only approved stores can publish offers."
            return False
        blocked_membership = AppMembership.objects.filter(
            user=user,
            app_code=AppMembership.AppCode.VENDOR,
            status__in=[AppMembership.Status.SUSPENDED, AppMembership.Status.REVOKED],
        ).exists()
        if blocked_membership:
            self.message = "Your vendor membership is suspended."
            return False
        return True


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
