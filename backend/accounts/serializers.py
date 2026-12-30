from rest_framework import serializers

from .models import AppMembership, OTPChallenge, User, VendorProfile
from .phone import normalize_nepal_phone


def _validate_app_context(value: str) -> str:
    normalized = (value or "customer").strip().lower()
    if normalized not in ("customer", "vendor"):
        raise serializers.ValidationError("app_context must be 'customer' or 'vendor'.")
    return normalized


class OTPRequestSerializer(serializers.Serializer):
    phone = serializers.CharField(max_length=24)
    purpose = serializers.ChoiceField(
        choices=OTPChallenge.Purpose.choices,
        default=OTPChallenge.Purpose.AUTH,
        required=False,
    )
    app_context = serializers.CharField(max_length=16, required=False, allow_blank=True, default="customer")
    device_id = serializers.CharField(max_length=128, required=False, allow_blank=True, default="")

    def validate_phone(self, value: str) -> str:
        try:
            return normalize_nepal_phone(value)
        except ValueError as exc:
            raise serializers.ValidationError(str(exc)) from exc

    def validate_app_context(self, value: str) -> str:
        return _validate_app_context(value)


class OTPVerifySerializer(serializers.Serializer):
    challenge_id = serializers.UUIDField(required=False, allow_null=True, default=None)
    phone = serializers.CharField(max_length=24)
    otp = serializers.RegexField(regex=r"^\d{6}$", error_messages={"invalid": "Enter a 6-digit verification code."})
    app_context = serializers.CharField(max_length=16, required=False, allow_blank=True, default="customer")
    device_id = serializers.CharField(max_length=128, required=False, allow_blank=True, default="")

    def validate_phone(self, value: str) -> str:
        try:
            return normalize_nepal_phone(value)
        except ValueError as exc:
            raise serializers.ValidationError(str(exc)) from exc

    def validate_app_context(self, value: str) -> str:
        return _validate_app_context(value)


class TokenRefreshInputSerializer(serializers.Serializer):
    refresh = serializers.CharField()
    device_id = serializers.CharField(max_length=128, required=False, allow_blank=True, default="")


class LogoutSerializer(serializers.Serializer):
    refresh = serializers.CharField(required=False, allow_blank=True, default="")


class UserProfileSerializer(serializers.ModelSerializer):
    class Meta:
        model = User
        fields = ("id", "phone_e164", "phone_verified", "full_name", "username", "avatar_url", "email", "is_active", "created_at", "updated_at")
        read_only_fields = ("id", "phone_e164", "phone_verified", "is_active", "created_at", "updated_at")


class AppMembershipSerializer(serializers.ModelSerializer):
    class Meta:
        model = AppMembership
        fields = ("app_code", "status", "created_at", "updated_at")


class VendorProfileSerializer(serializers.ModelSerializer):
    class Meta:
        model = VendorProfile
        fields = (
            "id",
            "business_name",
            "category",
            "phone_contact",
            "approval_status",
            "latitude",
            "longitude",
            "locality",
            "municipality",
            "district",
            "landmark",
            "is_open",
            "approved_at",
            "created_at",
            "updated_at",
        )
        read_only_fields = ("id", "approval_status", "approved_at", "created_at", "updated_at")


class VendorAccessRequestSerializer(serializers.Serializer):
    business_name = serializers.CharField(max_length=160)
    category = serializers.CharField(max_length=80, required=False, allow_blank=True, default="")
    phone_contact = serializers.CharField(max_length=24, required=False, allow_blank=True, default="")
    locality = serializers.CharField(max_length=120, required=False, allow_blank=True, default="")
    municipality = serializers.CharField(max_length=120, required=False, allow_blank=True, default="")
    district = serializers.CharField(max_length=120, required=False, allow_blank=True, default="")
    landmark = serializers.CharField(max_length=255, required=False, allow_blank=True, default="")

    def validate_phone_contact(self, value: str) -> str:
        if not value.strip():
            return ""
        try:
            return normalize_nepal_phone(value)
        except ValueError as exc:
            raise serializers.ValidationError(str(exc)) from exc
