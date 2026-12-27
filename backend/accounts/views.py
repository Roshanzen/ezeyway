from __future__ import annotations

from datetime import datetime, timezone as dt_timezone

from django.conf import settings
from django.db import transaction
from django.utils import timezone
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.permissions import AllowAny, IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView
from rest_framework_simplejwt.exceptions import TokenError
from rest_framework_simplejwt.tokens import RefreshToken

from .models import AppMembership, AuditLog, RefreshTokenRecord, User, VendorProfile
from .otp_service import (
    OTPThrottleError,
    OTPVerificationError,
    request_otp_challenge,
    verify_and_consume_otp,
)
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


class OTPRequestView(APIView):
    permission_classes = [AllowAny]

    @extend_schema(request=OTPRequestSerializer)
    def post(self, request):
        serializer = OTPRequestSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)

        phone_e164 = serializer.validated_data["phone"]
        purpose = serializer.validated_data["purpose"]
        device_id = serializer.validated_data["device_id"]
        ip_address = _client_ip(request)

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
                },
                status=status.HTTP_429_TOO_MANY_REQUESTS,
                headers={"Retry-After": str(exc.retry_after)},
            )
        except SMSDeliveryError:
            return Response(
                {
                    "detail": "Unable to send verification code right now. Please try again later.",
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

        challenge_id = str(serializer.validated_data["challenge_id"])
        phone_e164 = serializer.validated_data["phone"]
        otp_code = serializer.validated_data["otp"]
        device_id = serializer.validated_data["device_id"]
        ip_address = _client_ip(request)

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
            user, created = User.objects.get_or_create(
                phone_e164=phone_e164,
                defaults={"phone_verified": True},
            )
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

            access, refresh = _issue_token_pair(user, device_id=device_id, ip_address=ip_address)
            AuditLog.objects.create(
                actor=user,
                event_type="auth_login_otp",
                phone_e164=phone_e164,
                ip_address=ip_address,
                device_id=device_id[:128],
                metadata={"is_new_user": created},
            )

        return Response(
            {
                "access": access,
                "refresh": refresh,
                "is_new_user": created,
                "user": UserProfileSerializer(user).data,
                "apps": _membership_payload(user),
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
        return Response(UserProfileSerializer(request.user).data, status=status.HTTP_200_OK)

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


class MeAppsView(APIView):
    permission_classes = [IsAuthenticated]

    def get(self, request):
        vendor_profile = VendorProfile.objects.filter(user=request.user).first()
        return Response(
            {
                "apps": _membership_payload(request.user),
                "vendor_profile": VendorProfileSerializer(vendor_profile).data if vendor_profile else None,
            },
            status=status.HTTP_200_OK,
        )


class VendorAccessRequestView(APIView):
    permission_classes = [IsAuthenticated]

    @extend_schema(request=VendorAccessRequestSerializer, responses=VendorProfileSerializer)
    def post(self, request):
        serializer = VendorAccessRequestSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        data = serializer.validated_data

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
                    "approval_status": VendorProfile.ApprovalStatus.PENDING,
                },
            )
            if not created and vendor_profile.approval_status == VendorProfile.ApprovalStatus.APPROVED:
                return Response(
                    {
                        "detail": "Vendor access is already approved.",
                        "vendor_profile": VendorProfileSerializer(vendor_profile).data,
                    },
                    status=status.HTTP_200_OK,
                )

            membership, _ = AppMembership.objects.get_or_create(
                user=request.user,
                app_code=AppMembership.AppCode.VENDOR,
                defaults={"status": AppMembership.Status.PENDING},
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
                "vendor_profile": VendorProfileSerializer(vendor_profile).data,
            },
            status=status.HTTP_201_CREATED if created else status.HTTP_200_OK,
        )
