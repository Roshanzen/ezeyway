from rest_framework import serializers

from .models import AppMembership, OTPChallenge, User, VendorProfile
from .phone import normalize_nepal_phone


class OTPRequestSerializer(serializers.Serializer):
    phone = serializers.CharField(max_length=24)
    purpose = serializers.ChoiceField(
        choices=OTPChallenge.Purpose.choices,
        default=OTPChallenge.Purpose.AUTH,
        required=False,
    )
    device_id = serializers.CharField(max_length=128, required=False, allow_blank=True, default="")

    def validate_phone(self, value: str) -> str:
        try:
            return normalize_nepal_phone(value)
        except ValueError as exc:
            raise serializers.ValidationError(str(exc)) from exc


class OTPVerifySerializer(serializers.Serializer):
    challenge_id = serializers.UUIDField()
    phone = serializers.CharField(max_length=24)
    otp = serializers.RegexField(regex=r"^\d{6}$", error_messages={"invalid": "Enter a 6-digit verification code."})
    device_id = serializers.CharField(max_length=128, required=False, allow_blank=True, default="")

    def validate_phone(self, value: str) -> str:
        try:
            return normalize_nepal_phone(value)
        except ValueError as exc:
            raise serializers.ValidationError(str(exc)) from exc


class TokenRefreshInputSerializer(serializers.Serializer):
    refresh = serializers.CharField()
    device_id = serializers.CharField(max_length=128, required=False, allow_blank=True, default="")


class LogoutSerializer(serializers.Serializer):
    refresh = serializers.CharField(required=False, allow_blank=True, default="")


class UserProfileSerializer(serializers.ModelSerializer):
    class Meta:
        model = User
        fields = ("id", "phone_e164", "phone_verified", "full_name", "email", "is_active", "created_at", "updated_at")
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
