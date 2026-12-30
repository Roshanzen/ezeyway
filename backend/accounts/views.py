from __future__ import annotations

from datetime import datetime, timezone as dt_timezone
import logging
import uuid

from django.conf import settings
from django.db import transaction
from django.db.models import Q
from django.utils import timezone
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.permissions import AllowAny, IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView
from rest_framework_simplejwt.exceptions import TokenError
from rest_framework_simplejwt.tokens import RefreshToken

from stores.models import Store

from .models import AppMembership, AuditLog, RefreshTokenRecord, User, VendorProfile
from .otp_service import (
    OTPThrottleError,
    OTPVerificationError,
    request_otp_challenge,
    verify_and_consume_otp,
)
from .phone import normalize_nepal_phone_10
from .serializers import (
    AppMembershipSerializer,
    LogoutSerializer,
    OTPRequestSerializer,
    OTPVerifySerializer,
    TokenRefreshInputSerializer,
    UserProfileSerializer,
    VendorAccessRequestSerializer,
    VendorProfileSerializer,
)
from .sms import SMSDeliveryError


def _client_ip(request) -> str | None:
    forwarded = request.META.get("HTTP_X_FORWARDED_FOR", "")
    if forwarded:
        return forwarded.split(",")[0].strip()
    return request.META.get("REMOTE_ADDR")


def _issue_token_pair(user: User, device_id: str = "", ip_address: str | None = None) -> tuple[str, str]:
    refresh = RefreshToken.for_user(user)
    jti = str(refresh["jti"])
    exp_ts = int(refresh["exp"])
    expires_at = datetime.fromtimestamp(exp_ts, tz=dt_timezone.utc)
    RefreshTokenRecord.objects.create(
        user=user,
        jti=jti,
        device_id=device_id[:128],
        ip_address=ip_address,
        expires_at=expires_at,
    )
    return str(refresh.access_token), str(refresh)


def _membership_payload(user: User) -> list[dict]:
    memberships = AppMembership.objects.filter(user=user).order_by("app_code")
    return AppMembershipSerializer(memberships, many=True).data


def _build_identity_payload(user: User) -> dict:
    """
    Build real persistent database identity fields for the authenticated user.
    Never fabricates IDs: vendor_id and store_id remain None unless DB records exist.
    """
    memberships = list(AppMembership.objects.filter(user=user).order_by("app_code"))
    customer_membership = next((m for m in memberships if m.app_code == AppMembership.AppCode.CUSTOMER), None)
    vendor_membership = next((m for m in memberships if m.app_code == AppMembership.AppCode.VENDOR), None)
    vendor_profile = VendorProfile.objects.filter(user=user).first()
    store = Store.objects.filter(vendor=vendor_profile).order_by("-created_at").first() if vendor_profile else None

    vendor_status = (
        vendor_profile.approval_status
        if vendor_profile is not None
        else (vendor_membership.status if vendor_membership is not None else None)
    )
    app_membership = AppMembershipSerializer(memberships, many=True).data

    return {
        "user_id": str(user.id),
        "phone": user.phone_e164,
        "customer_id": str(customer_membership.id) if customer_membership else None,
        "vendor_id": str(vendor_profile.id) if vendor_profile else None,
        "store_id": str(store.id) if store else None,
        "vendor_status": vendor_status,
        "app_membership": app_membership,
        "apps": app_membership,
        "vendor_profile": VendorProfileSerializer(vendor_profile).data if vendor_profile else None,
    }


def _is_dev_otp_bypass_active(phone_10: str) -> bool:
    if not settings.DEBUG:
        return False
    if getattr(settings, "OTP_TEST_BYPASS", False):
        return True
    return bool(
        getattr(settings, "ALLOW_DEV_OTP_BYPASS", False)
        and phone_10 in getattr(settings, "DEV_OTP_TEST_PHONES", frozenset())
    )


class OTPRequestView(APIView):
    permission_classes = [AllowAny]

    @extend_schema(request=OTPRequestSerializer)
    def post(self, request):
        serializer = OTPRequestSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)

        phone_e164 = serializer.validated_data["phone"]
        phone_10 = normalize_nepal_phone_10(phone_e164)
        purpose = serializer.validated_data["purpose"]
        device_id = serializer.validated_data["device_id"]
        ip_address = _client_ip(request)

        if _is_dev_otp_bypass_active(phone_10):
            static_code = getattr(settings, "DEV_OTP_STATIC_CODE", "123456")
            logging.getLogger(__name__).warning(
                "[DEV OTP BYPASS] phone=%s use OTP %s",
                phone_10,
                static_code,
            )
            return Response(
                {
                    "ok": True,
                    "challenge_id": str(uuid.uuid4()),
                    "phone": phone_e164,
                    "expires_in": settings.OTP_EXPIRY_SECONDS,
                    "resend_after": 0,
                    "dev_bypass": True,
                    "detail": f"Dev test OTP active. Enter {static_code} to sign in.",
                    "message": f"Dev test OTP active. Enter {static_code} to sign in.",
                },
                status=status.HTTP_200_OK,
            )

        try:
            challenge = request_otp_challenge(
                phone_e164=phone_e164,
                purpose=purpose,
                ip_address=ip_address,
                device_id=device_id,
            )
        except OTPThrottleError as exc:
            return Response(
                {
                    "detail": str(exc),
                    "code": "rate_limited",
                    "retry_after": exc.retry_after,
                    "retry_after_seconds": exc.retry_after,
                },
                status=status.HTTP_429_TOO_MANY_REQUESTS,
                headers={"Retry-After": str(exc.retry_after)},
            )
        except SMSDeliveryError as exc:
            if _is_dev_otp_bypass_active(phone_10):
                static_code = getattr(settings, "DEV_OTP_STATIC_CODE", "123456")
                logging.getLogger(__name__).warning(
                    "[DEV OTP BYPASS] phone=%s use OTP %s",
                    phone_10,
                    static_code,
                )
                return Response(
                    {
                        "ok": True,
                        "challenge_id": str(uuid.uuid4()),
                        "phone": phone_e164,
                        "expires_in": settings.OTP_EXPIRY_SECONDS,
                        "resend_after": settings.OTP_RESEND_SECONDS,
                        "dev_bypass": True,
                        "detail": f"Dev test OTP active. Enter {static_code} to sign in.",
                        "message": f"Dev test OTP active. Enter {static_code} to sign in.",
                    },
                    status=status.HTTP_200_OK,
                )
            if settings.DEBUG:
                logging.getLogger(__name__).warning(
                    "DEV_OTP phone=%s otp=%s gateway_error=%s",
                    phone_e164,
                    exc.debug_otp,
                    exc.gateway_error,
                )
                return Response(
                    {
                        "detail": "Sparrow SMS gateway rejected the request.",
                        "code": "sms_delivery_failed",
                        "debug_otp": exc.debug_otp,
                        "gateway_error": exc.gateway_error or {"ok": False, "detail": str(exc)},
                    },
                    status=status.HTTP_502_BAD_GATEWAY,
                )
            return Response(
                {
                    "detail": "Unable to send verification SMS right now. Please try again shortly.",
                    "code": "sms_delivery_failed",
                },
                status=status.HTTP_503_SERVICE_UNAVAILABLE,
            )

        # Generic response that does not reveal account existence or OTP value
        return Response(
            {
                "challenge_id": str(challenge.id),
                "phone": phone_e164,
                "expires_in": settings.OTP_EXPIRY_SECONDS,
                "resend_after": settings.OTP_RESEND_SECONDS,
                "message": "If this number can receive SMS, a verification code has been sent.",
            },
            status=status.HTTP_200_OK,
        )


class OTPVerifyView(APIView):
    permission_classes = [AllowAny]

    @extend_schema(request=OTPVerifySerializer)
    def post(self, request):
        serializer = OTPVerifySerializer(data=request.data)
        serializer.is_valid(raise_exception=True)

        raw_challenge_id = serializer.validated_data.get("challenge_id")
        challenge_id = str(raw_challenge_id) if raw_challenge_id else None
        phone_e164 = serializer.validated_data["phone"]
        phone_10 = normalize_nepal_phone_10(phone_e164)
        otp_code = serializer.validated_data["otp"]
        app_context = serializer.validated_data.get("app_context", "customer")
        device_id = serializer.validated_data["device_id"]
        ip_address = _client_ip(request)

        used_dev_bypass = _is_dev_otp_bypass_active(phone_10) and otp_code == getattr(settings, "DEV_OTP_STATIC_CODE", "123456")
        if used_dev_bypass:
            logging.getLogger(__name__).warning("[DEV OTP BYPASS] verified phone=%s", phone_10)
        else:
            try:
                verify_and_consume_otp(
                    challenge_id=challenge_id,
                    phone_e164=phone_e164,
                    otp_code=otp_code,
                    ip_address=ip_address,
                    device_id=device_id,
                )
            except OTPVerificationError as exc:
                return Response(
                    {"detail": str(exc), "code": exc.code},
                    status=status.HTTP_400_BAD_REQUEST,
                )

        with transaction.atomic():
            user = User.objects.filter(Q(phone_e164=phone_e164) | Q(phone_e164=phone_10)).first()
            if user is None:
                user = User.objects.create_user(phone_e164=phone_e164, phone_verified=True)
                created = True
            else:
                created = False
            if not user.phone_verified:
                user.phone_verified = True
                user.save(update_fields=["phone_verified"])

            if not user.is_active:
                return Response(
                    {"detail": "Account is suspended.", "code": "account_suspended"},
                    status=status.HTTP_403_FORBIDDEN,
                )

            # Every verified phone gets CUSTOMER access only.
            # Vendor or admin privileges are NEVER auto-granted on OTP verification.
            AppMembership.objects.get_or_create(
                user=user,
                app_code=AppMembership.AppCode.CUSTOMER,
                defaults={"status": AppMembership.Status.ACTIVE},
            )
            if app_context == "vendor":
                AppMembership.objects.get_or_create(
                    user=user,
                    app_code=AppMembership.AppCode.VENDOR,
                    defaults={"status": AppMembership.Status.PENDING},
                )

            access, refresh = _issue_token_pair(user, device_id=device_id, ip_address=ip_address)
            AuditLog.objects.create(
                actor=user,
                event_type="auth_login_otp",
                phone_e164=phone_e164,
                ip_address=ip_address,
                device_id=device_id[:128],
                metadata={"is_new_user": created, "app_context": app_context},
            )

        return Response(
            {
                "access": access,
                "refresh": refresh,
                "is_new_user": created,
                "app_context": app_context,
                "user": UserProfileSerializer(user).data,
                "profile": UserProfileSerializer(user).data,
                **_build_identity_payload(user),
            },
            status=status.HTTP_200_OK,
        )


class TokenRefreshRotateView(APIView):
    permission_classes = [AllowAny]

    @extend_schema(request=TokenRefreshInputSerializer)
    def post(self, request):
        serializer = TokenRefreshInputSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)

        raw_refresh = serializer.validated_data["refresh"]
        device_id = serializer.validated_data["device_id"]
        ip_address = _client_ip(request)

        try:
            old_token = RefreshToken(raw_refresh)
            old_jti = str(old_token["jti"])
            user_id = str(old_token["user_id"])
        except TokenError:
            return Response(
                {"detail": "Invalid or expired refresh token.", "code": "invalid_token"},
                status=status.HTTP_401_UNAUTHORIZED,
            )

        now = timezone.now()
        with transaction.atomic():
            record = RefreshTokenRecord.objects.select_for_update().filter(jti=old_jti, user_id=user_id).first()
            if not record or record.revoked_at is not None or now >= record.expires_at:
                return Response(
                    {"detail": "Refresh token has been revoked or expired.", "code": "token_revoked"},
                    status=status.HTTP_401_UNAUTHORIZED,
                )

            user = User.objects.filter(id=user_id, is_active=True).first()
            if not user:
                return Response(
                    {"detail": "User account is inactive.", "code": "account_inactive"},
                    status=status.HTTP_401_UNAUTHORIZED,
                )

            access, new_refresh = _issue_token_pair(user, device_id=device_id, ip_address=ip_address)
            new_jti = str(RefreshToken(new_refresh)["jti"])
            record.revoked_at = now
            record.replaced_by_jti = new_jti
            record.save(update_fields=["revoked_at", "replaced_by_jti"])

        return Response({"access": access, "refresh": new_refresh}, status=status.HTTP_200_OK)


class LogoutView(APIView):
    permission_classes = [IsAuthenticated]

    @extend_schema(request=LogoutSerializer)
    def post(self, request):
        serializer = LogoutSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        raw_refresh = serializer.validated_data.get("refresh", "").strip()
        now = timezone.now()

        if raw_refresh:
            try:
                jti = str(RefreshToken(raw_refresh)["jti"])
                RefreshTokenRecord.objects.filter(
                    user=request.user,
                    jti=jti,
                    revoked_at__isnull=True,
                ).update(revoked_at=now)
            except TokenError:
                pass
        else:
            # Revoke all active refresh tokens for this user if no single token specified
            RefreshTokenRecord.objects.filter(
                user=request.user,
                revoked_at__isnull=True,
            ).update(revoked_at=now)

        AuditLog.objects.create(
            actor=request.user,
            event_type="auth_logout",
            phone_e164=request.user.phone_e164,
            ip_address=_client_ip(request),
        )
        return Response({"detail": "Logged out successfully."}, status=status.HTTP_200_OK)


class MeView(APIView):
    permission_classes = [IsAuthenticated]

    @extend_schema(responses=UserProfileSerializer)
    def get(self, request):
        profile_data = UserProfileSerializer(request.user).data
        return Response(
            {
                **profile_data,
                "profile": profile_data,
                **_build_identity_payload(request.user),
            },
            status=status.HTTP_200_OK,
        )

    @extend_schema(request=UserProfileSerializer, responses=UserProfileSerializer)
    def patch(self, request):
        serializer = UserProfileSerializer(request.user, data=request.data, partial=True)
        serializer.is_valid(raise_exception=True)
        serializer.save()
        AuditLog.objects.create(
            actor=request.user,
            event_type="profile_updated",
            phone_e164=request.user.phone_e164,
            ip_address=_client_ip(request),
        )
        return Response(serializer.data, status=status.HTTP_200_OK)

    def put(self, request):
        return self.patch(request)

    def post(self, request):
        return self.patch(request)


class MeAppsView(APIView):
    permission_classes = [IsAuthenticated]

    def get(self, request):
        return Response(_build_identity_payload(request.user), status=status.HTTP_200_OK)


class VendorAccessRequestView(APIView):
    permission_classes = [IsAuthenticated]

    @extend_schema(request=VendorAccessRequestSerializer, responses=VendorProfileSerializer)
    def post(self, request):
        serializer = VendorAccessRequestSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        data = serializer.validated_data

        qa_auto_approve = bool(settings.DEBUG and getattr(settings, "OTP_TEST_BYPASS", False))
        initial_vp_status = VendorProfile.ApprovalStatus.APPROVED if qa_auto_approve else VendorProfile.ApprovalStatus.PENDING
        initial_mem_status = AppMembership.Status.ACTIVE if qa_auto_approve else AppMembership.Status.PENDING

        with transaction.atomic():
            vendor_profile, created = VendorProfile.objects.get_or_create(
                user=request.user,
                defaults={
                    "business_name": data["business_name"],
                    "category": data["category"],
                    "phone_contact": data["phone_contact"] or request.user.phone_e164,
                    "locality": data["locality"],
                    "municipality": data["municipality"],
                    "district": data["district"],
                    "landmark": data["landmark"],
                    "approval_status": initial_vp_status,
                    "approved_at": timezone.now() if qa_auto_approve else None,
                    "is_open": qa_auto_approve,
                },
            )
            if not created and vendor_profile.approval_status == VendorProfile.ApprovalStatus.APPROVED:
                Store.objects.get_or_create(
                    vendor=vendor_profile,
                    defaults={
                        "name": vendor_profile.business_name,
                        "category": vendor_profile.category or "Food & Bakery",
                        "phone_contact": vendor_profile.phone_contact or request.user.phone_e164,
                        "locality": vendor_profile.locality or "Thamel",
                        "municipality": vendor_profile.municipality or "Kathmandu",
                        "district": vendor_profile.district or "Kathmandu",
                        "latitude": 27.715400,
                        "longitude": 85.312300,
                        "is_open": True,
                        "is_verified": True,
                    },
                )
                return Response(
                    {
                        "detail": "Vendor access is already approved.",
                        **_build_identity_payload(request.user),
                    },
                    status=status.HTTP_200_OK,
                )

            membership, _ = AppMembership.objects.get_or_create(
                user=request.user,
                app_code=AppMembership.AppCode.VENDOR,
                defaults={"status": initial_mem_status},
            )
            if qa_auto_approve:
                if vendor_profile.approval_status != VendorProfile.ApprovalStatus.APPROVED:
                    vendor_profile.approval_status = VendorProfile.ApprovalStatus.APPROVED
                    vendor_profile.approved_at = timezone.now()
                    vendor_profile.is_open = True
                    vendor_profile.save(update_fields=["approval_status", "approved_at", "is_open"])
                if membership.status != AppMembership.Status.ACTIVE:
                    membership.status = AppMembership.Status.ACTIVE
                    membership.save(update_fields=["status"])
                Store.objects.get_or_create(
                    vendor=vendor_profile,
                    defaults={
                        "name": vendor_profile.business_name,
                        "category": vendor_profile.category or "Food & Bakery",
                        "phone_contact": vendor_profile.phone_contact or request.user.phone_e164,
                        "locality": vendor_profile.locality or "Thamel",
                        "municipality": vendor_profile.municipality or "Kathmandu",
                        "district": vendor_profile.district or "Kathmandu",
                        "latitude": 27.715400,
                        "longitude": 85.312300,
                        "is_open": True,
                        "is_verified": True,
                    },
                )

            AuditLog.objects.create(
                actor=request.user,
                event_type="vendor_access_requested",
                phone_e164=request.user.phone_e164,
                ip_address=_client_ip(request),
                metadata={"created": created, "approval_status": vendor_profile.approval_status},
            )

        return Response(
            {
                "detail": "Vendor access request submitted and pending admin approval.",
                "membership": AppMembershipSerializer(membership).data,
                **_build_identity_payload(request.user),
            },
            status=status.HTTP_201_CREATED if created else status.HTTP_200_OK,
        )
