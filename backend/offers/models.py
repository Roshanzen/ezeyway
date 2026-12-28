import uuid

from django.db import models
from django.utils import timezone

from stores.models import Store


class Offer(models.Model):
    class Status(models.TextChoices):
        DRAFT = "DRAFT", "Draft"
        LIVE = "LIVE", "Live"
        PAUSED = "PAUSED", "Paused"
        EXPIRED = "EXPIRED", "Expired"

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    store = models.ForeignKey(Store, on_delete=models.CASCADE, related_name="offers")
    title = models.CharField(max_length=160)
    description = models.TextField(blank=True, default="")
    badge_label = models.CharField(max_length=40, default="FLASH DEAL")
    qr_code = models.CharField(max_length=32, unique=True, db_index=True)
    original_price = models.DecimalField(max_digits=10, decimal_places=2, null=True, blank=True)
    deal_price = models.DecimalField(max_digits=10, decimal_places=2)
    total_slots = models.PositiveIntegerField(default=25)
    claimed_count = models.PositiveIntegerField(default=0)
    status = models.CharField(max_length=16, choices=Status.choices, default=Status.LIVE, db_index=True)
    starts_at = models.DateTimeField(default=timezone.now)
    expires_at = models.DateTimeField(db_index=True)
    image_url = models.URLField(blank=True, default="")
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "ezeyway_offers"
        indexes = [
            models.Index(fields=["status", "expires_at"]),
            models.Index(fields=["store", "status"]),
        ]

    @property
    def remaining_slots(self) -> int:
        return max(0, self.total_slots - self.claimed_count)

    @property
    def is_claimable(self) -> bool:
        return self.status == self.Status.LIVE and timezone.now() < self.expires_at and self.remaining_slots > 0

    def __str__(self) -> str:
        return f"{self.title} ({self.qr_code})"


BOOST_PLAN_PRICES_NPR = {
    1: 199,
    3: 499,
    7: 999,
}


class BoostListing(models.Model):
    class Status(models.TextChoices):
        PENDING_PAYMENT = "PENDING_PAYMENT", "Pending Payment"
        ACTIVE = "ACTIVE", "Active"
        EXPIRED = "EXPIRED", "Expired"
        CANCELLED = "CANCELLED", "Cancelled"

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    offer = models.ForeignKey(Offer, on_delete=models.CASCADE, related_name="boosts")
    store = models.ForeignKey(Store, on_delete=models.CASCADE, related_name="boosts")
    duration_days = models.PositiveSmallIntegerField()
    price_npr = models.PositiveIntegerField()
    status = models.CharField(
        max_length=20,
        choices=Status.choices,
        default=Status.PENDING_PAYMENT,
        db_index=True,
    )
    payment_reference = models.CharField(max_length=128, blank=True, default="")
    starts_at = models.DateTimeField(null=True, blank=True)
    expires_at = models.DateTimeField(null=True, blank=True, db_index=True)
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "ezeyway_boost_listings"
        indexes = [
            models.Index(fields=["status", "expires_at"]),
            models.Index(fields=["store", "status"]),
        ]

    @property
    def is_currently_active(self) -> bool:
        now = timezone.now()
        return (
            self.status == self.Status.ACTIVE
            and self.expires_at is not None
            and now < self.expires_at
        )

    def __str__(self) -> str:
        return f"Boost {self.offer.title} ({self.duration_days}d · {self.status})"
