import secrets
import uuid

from django.conf import settings
from django.db import models

from offers.models import Offer


def generate_qr_token() -> str:
    alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    code = "".join(secrets.choice(alphabet) for _ in range(8))
    return f"EZV-{code}"


class Voucher(models.Model):
    class Status(models.TextChoices):
        ACTIVE = "ACTIVE", "Active"
        REDEEMED = "REDEEMED", "Redeemed"
        EXPIRED = "EXPIRED", "Expired"
        CANCELLED = "CANCELLED", "Cancelled"

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    offer = models.ForeignKey(Offer, on_delete=models.CASCADE, related_name="vouchers")
    customer = models.ForeignKey(settings.AUTH_USER_MODEL, on_delete=models.CASCADE, related_name="vouchers")
    qr_token = models.CharField(max_length=24, unique=True, default=generate_qr_token, db_index=True)
    status = models.CharField(max_length=16, choices=Status.choices, default=Status.ACTIVE, db_index=True)
    claimed_at = models.DateTimeField(auto_now_add=True)
    expires_at = models.DateTimeField(db_index=True)
    redeemed_at = models.DateTimeField(null=True, blank=True)
    redeemed_by = models.ForeignKey(
        settings.AUTH_USER_MODEL,
        null=True,
        blank=True,
        on_delete=models.SET_NULL,
        related_name="redeemed_vouchers",
    )

    class Meta:
        db_table = "ezeyway_vouchers"
        constraints = [
            models.UniqueConstraint(fields=["offer", "customer"], name="uniq_customer_offer_voucher"),
        ]
        indexes = [
            models.Index(fields=["customer", "status"]),
            models.Index(fields=["offer", "status"]),
        ]

    def __str__(self) -> str:
        return f"{self.qr_token} ({self.status})"
