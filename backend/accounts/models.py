import uuid
from decimal import Decimal

from django.contrib.auth.base_user import AbstractBaseUser, BaseUserManager
from django.contrib.auth.models import PermissionsMixin
from django.db import models
from django.utils import timezone


class UserManager(BaseUserManager):
    def create_user(self, phone_e164: str, password: str | None = None, **extra_fields):
        if not phone_e164:
            raise ValueError("phone_e164 is required.")
        user = self.model(phone_e164=phone_e164, **extra_fields)
        if password:
            user.set_password(password)
        else:
            user.set_unusable_password()
        user.save(using=self._db)
        return user

    def create_superuser(self, phone_e164: str, password: str, **extra_fields):
        extra_fields.setdefault("is_staff", True)
        extra_fields.setdefault("is_superuser", True)
        extra_fields.setdefault("phone_verified", True)
        if extra_fields.get("is_staff") is not True:
            raise ValueError("Superuser must have is_staff=True.")
        if extra_fields.get("is_superuser") is not True:
            raise ValueError("Superuser must have is_superuser=True.")
        return self.create_user(phone_e164, password, **extra_fields)


class User(AbstractBaseUser, PermissionsMixin):
    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    phone_e164 = models.CharField(max_length=20, unique=True, db_index=True)
    phone_verified = models.BooleanField(default=False)
    full_name = models.CharField(max_length=120, blank=True, default="")
    username = models.CharField(max_length=60, blank=True, default="")
    avatar_url = models.CharField(max_length=500, blank=True, default="")
    email = models.EmailField(blank=True, default="")
    is_active = models.BooleanField(default=True)
    is_staff = models.BooleanField(default=False)
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    USERNAME_FIELD = "phone_e164"
    REQUIRED_FIELDS = []

    objects = UserManager()

    class Meta:
        db_table = "ezeyway_users"
        indexes = [
            models.Index(fields=["phone_e164", "is_active"]),
        ]

    def __str__(self) -> str:
        return self.phone_e164


class OTPChallenge(models.Model):
    class Purpose(models.TextChoices):
        AUTH = "AUTH", "Login / Register"
        VENDOR_ACCESS = "VENDOR_ACCESS", "Vendor Access Verification"

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    phone_e164 = models.CharField(max_length=20, db_index=True)
    purpose = models.CharField(max_length=24, choices=Purpose.choices, default=Purpose.AUTH)
    otp_hmac_digest = models.CharField(max_length=64)
    expires_at = models.DateTimeField(db_index=True)
    consumed_at = models.DateTimeField(null=True, blank=True)
    invalidated_at = models.DateTimeField(null=True, blank=True)
    attempt_count = models.PositiveSmallIntegerField(default=0)
    max_attempts = models.PositiveSmallIntegerField(default=5)
    request_ip = models.GenericIPAddressField(null=True, blank=True)
    device_id = models.CharField(max_length=128, blank=True, default="")
    sms_provider = models.CharField(max_length=32, blank=True, default="")
    sms_message_id = models.CharField(max_length=128, blank=True, default="")
    created_at = models.DateTimeField(auto_now_add=True, db_index=True)

    class Meta:
        db_table = "ezeyway_otp_challenges"
        indexes = [
            models.Index(fields=["phone_e164", "purpose", "created_at"]),
            models.Index(fields=["phone_e164", "consumed_at", "invalidated_at"]),
        ]

    @property
    def is_expired(self) -> bool:
        return timezone.now() >= self.expires_at


class AppMembership(models.Model):
    class AppCode(models.TextChoices):
        CUSTOMER = "CUSTOMER", "Customer App"
        VENDOR = "VENDOR", "Vendor App"

    class Status(models.TextChoices):
        ACTIVE = "ACTIVE", "Active"
        PENDING = "PENDING", "Pending Approval"
        SUSPENDED = "SUSPENDED", "Suspended"
        REVOKED = "REVOKED", "Revoked"

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    user = models.ForeignKey(User, on_delete=models.CASCADE, related_name="app_memberships")
    app_code = models.CharField(max_length=16, choices=AppCode.choices)
    status = models.CharField(max_length=16, choices=Status.choices, default=Status.ACTIVE)
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "ezeyway_app_memberships"
        constraints = [
            models.UniqueConstraint(fields=["user", "app_code"], name="uniq_user_app_membership"),
        ]
        indexes = [
            models.Index(fields=["app_code", "status"]),
        ]


class VendorProfile(models.Model):
    class ApprovalStatus(models.TextChoices):
        PENDING = "PENDING", "Pending"
        APPROVED = "APPROVED", "Approved"
        REJECTED = "REJECTED", "Rejected"
        SUSPENDED = "SUSPENDED", "Suspended"

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    user = models.OneToOneField(User, on_delete=models.CASCADE, related_name="vendor_profile")
    business_name = models.CharField(max_length=160)
    category = models.CharField(max_length=80, blank=True, default="")
    phone_contact = models.CharField(max_length=20, blank=True, default="")
    approval_status = models.CharField(
        max_length=16,
        choices=ApprovalStatus.choices,
        default=ApprovalStatus.PENDING,
        db_index=True,
    )
    latitude = models.DecimalField(max_digits=9, decimal_places=6, null=True, blank=True)
    longitude = models.DecimalField(max_digits=9, decimal_places=6, null=True, blank=True)
    locality = models.CharField(max_length=120, blank=True, default="")
    municipality = models.CharField(max_length=120, blank=True, default="")
    district = models.CharField(max_length=120, blank=True, default="")
    landmark = models.CharField(max_length=255, blank=True, default="")
    is_open = models.BooleanField(default=False)
    approved_at = models.DateTimeField(null=True, blank=True)
    approved_by = models.ForeignKey(
        User,
        null=True,
        blank=True,
        on_delete=models.SET_NULL,
        related_name="approved_vendor_profiles",
    )
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "ezeyway_vendor_profiles"
        indexes = [
            models.Index(fields=["approval_status", "is_open"]),
            models.Index(fields=["latitude", "longitude"]),
        ]

    @property
    def has_valid_location(self) -> bool:
        return (
            self.latitude is not None
            and self.longitude is not None
            and Decimal("-90") <= self.latitude <= Decimal("90")
            and Decimal("-180") <= self.longitude <= Decimal("180")
        )


class RefreshTokenRecord(models.Model):
    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    user = models.ForeignKey(User, on_delete=models.CASCADE, related_name="refresh_tokens")
    jti = models.CharField(max_length=64, unique=True, db_index=True)
    device_id = models.CharField(max_length=128, blank=True, default="")
    ip_address = models.GenericIPAddressField(null=True, blank=True)
    expires_at = models.DateTimeField(db_index=True)
    revoked_at = models.DateTimeField(null=True, blank=True)
    replaced_by_jti = models.CharField(max_length=64, blank=True, default="")
    created_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        db_table = "ezeyway_refresh_tokens"
        indexes = [
            models.Index(fields=["user", "revoked_at"]),
        ]


class AuditLog(models.Model):
    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    actor = models.ForeignKey(User, null=True, blank=True, on_delete=models.SET_NULL, related_name="audit_logs")
    event_type = models.CharField(max_length=64, db_index=True)
    phone_e164 = models.CharField(max_length=20, blank=True, default="", db_index=True)
    ip_address = models.GenericIPAddressField(null=True, blank=True)
    device_id = models.CharField(max_length=128, blank=True, default="")
    metadata = models.JSONField(default=dict, blank=True)
    created_at = models.DateTimeField(auto_now_add=True, db_index=True)

    class Meta:
        db_table = "ezeyway_audit_logs"
        indexes = [
            models.Index(fields=["event_type", "created_at"]),
        ]
