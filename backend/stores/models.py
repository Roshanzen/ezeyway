import uuid
from decimal import Decimal

from django.db import models

from accounts.models import VendorProfile


class Store(models.Model):
    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    vendor = models.ForeignKey(VendorProfile, on_delete=models.CASCADE, related_name="stores")
    name = models.CharField(max_length=160)
    category = models.CharField(max_length=80, blank=True, default="")
    short_description = models.CharField(max_length=320, blank=True, default="")
    phone_contact = models.CharField(max_length=20, blank=True, default="")
    logo_url = models.URLField(blank=True, default="")
    cover_image_url = models.URLField(blank=True, default="")
    latitude = models.DecimalField(max_digits=9, decimal_places=6, null=True, blank=True)
    longitude = models.DecimalField(max_digits=9, decimal_places=6, null=True, blank=True)
    locality = models.CharField(max_length=120, blank=True, default="")
    municipality = models.CharField(max_length=120, blank=True, default="")
    district = models.CharField(max_length=120, blank=True, default="")
    landmark = models.CharField(max_length=255, blank=True, default="")
    is_open = models.BooleanField(default=False)
    is_verified = models.BooleanField(default=False)
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    class Meta:
        db_table = "ezeyway_stores"
        indexes = [
            models.Index(fields=["is_open", "is_verified"]),
            models.Index(fields=["latitude", "longitude"]),
            models.Index(fields=["vendor", "is_open"]),
        ]

    @property
    def has_valid_location(self) -> bool:
        return (
            self.latitude is not None
            and self.longitude is not None
            and Decimal("-90") <= self.latitude <= Decimal("90")
            and Decimal("-180") <= self.longitude <= Decimal("180")
        )

    def __str__(self) -> str:
        return self.name


class FavoriteStore(models.Model):
    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    user = models.ForeignKey("accounts.User", on_delete=models.CASCADE, related_name="favorite_stores")
    store = models.ForeignKey(Store, on_delete=models.CASCADE, related_name="favorited_by")
    created_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        db_table = "ezeyway_favorite_stores"
        constraints = [
            models.UniqueConstraint(fields=["user", "store"], name="uniq_user_favorite_store"),
        ]
        indexes = [
            models.Index(fields=["user", "created_at"]),
        ]

    def __str__(self) -> str:
        return f"{self.user_id} ♥ {self.store_id}"
