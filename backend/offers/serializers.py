from rest_framework import serializers

from .models import BOOST_PLAN_PRICES_NPR, BoostListing, Offer, OfferComment


class PublicOfferSerializer(serializers.ModelSerializer):
    """
    Public-safe serializer for unauthenticated discovery & Showcase GPS Demo.
    Intentionally omits qr_code (redemption secret) and merchant-private fields.
    """

    discount_label = serializers.CharField(source="badge_label", read_only=True)
    ends_at = serializers.DateTimeField(source="expires_at", read_only=True)
    max_claims = serializers.IntegerField(source="total_slots", read_only=True)
    remaining_slots = serializers.IntegerField(read_only=True)
    remaining_stock = serializers.IntegerField(source="remaining_slots", read_only=True)
    claims_count = serializers.IntegerField(source="claimed_count", read_only=True)
    store_id = serializers.UUIDField(read_only=True)
    store_name = serializers.CharField(source="store.name", read_only=True)
    store_logo = serializers.SerializerMethodField()
    locality = serializers.CharField(source="store.locality", read_only=True)
    district = serializers.CharField(source="store.district", read_only=True)
    latitude = serializers.SerializerMethodField()
    longitude = serializers.SerializerMethodField()
    distance_km = serializers.FloatField(read_only=True, required=False)
    distance_label = serializers.CharField(read_only=True, required=False)
    is_boosted = serializers.BooleanField(read_only=True, required=False, default=False)
    boost_expires_at = serializers.DateTimeField(read_only=True, required=False, allow_null=True)
    likes_count = serializers.SerializerMethodField()
    liked_by_user = serializers.SerializerMethodField()
    reviews_count = serializers.SerializerMethodField()

    class Meta:
        model = Offer
        fields = (
            "id",
            "title",
            "description",
            "discount_label",
            "original_price",
            "deal_price",
            "image_url",
            "starts_at",
            "ends_at",
            "max_claims",
            "claimed_count",
            "claims_count",
            "remaining_slots",
            "remaining_stock",
            "store_id",
            "store_name",
            "store_logo",
            "locality",
            "district",
            "latitude",
            "longitude",
            "distance_km",
            "distance_label",
            "is_boosted",
            "boost_expires_at",
            "likes_count",
            "liked_by_user",
            "reviews_count",
        )
        read_only_fields = fields

    def get_store_logo(self, obj: Offer) -> str:
        return obj.store.logo_url or ""

    def get_latitude(self, obj: Offer) -> float | None:
        return float(obj.store.latitude) if obj.store.latitude is not None else None

    def get_longitude(self, obj: Offer) -> float | None:
        return float(obj.store.longitude) if obj.store.longitude is not None else None

    def get_likes_count(self, obj: Offer) -> int:
        return obj.likes.count()

    def get_liked_by_user(self, obj: Offer) -> bool:
        request = self.context.get("request")
        if not request or not getattr(request.user, "is_authenticated", False):
            return False
        return obj.likes.filter(user=request.user).exists()

    def get_reviews_count(self, obj: Offer) -> int:
        from reviews.models import Review

        return Review.objects.filter(voucher__offer=obj).count() + obj.comments.count()


class OfferSerializer(serializers.ModelSerializer):
    store = serializers.UUIDField(source="store_id", read_only=True)
    store_id = serializers.UUIDField(read_only=True)
    store_name = serializers.CharField(source="store.name", read_only=True)
    locality = serializers.CharField(source="store.locality", read_only=True)
    district = serializers.CharField(source="store.district", read_only=True)
    latitude = serializers.DecimalField(source="store.latitude", max_digits=9, decimal_places=6, read_only=True)
    longitude = serializers.DecimalField(source="store.longitude", max_digits=9, decimal_places=6, read_only=True)
    remaining_slots = serializers.IntegerField(read_only=True)
    remaining_stock = serializers.IntegerField(source="remaining_slots", read_only=True)
    claims_count = serializers.IntegerField(source="claimed_count", read_only=True)
    distance_km = serializers.FloatField(read_only=True, required=False)
    distance_label = serializers.CharField(read_only=True, required=False)
    image = serializers.ImageField(write_only=True, required=False)
    image_url = serializers.CharField(required=False, allow_blank=True, allow_null=True, default="")
    qr_code = serializers.CharField(max_length=32, required=False, allow_blank=True, default="", validators=[])
    likes_count = serializers.SerializerMethodField()
    reviews_count = serializers.SerializerMethodField()

    class Meta:
        model = Offer
        fields = (
            "id",
            "store",
            "store_id",
            "store_name",
            "title",
            "description",
            "badge_label",
            "qr_code",
            "original_price",
            "deal_price",
            "total_slots",
            "claimed_count",
            "claims_count",
            "remaining_slots",
            "remaining_stock",
            "status",
            "starts_at",
            "expires_at",
            "image",
            "image_url",
            "locality",
            "district",
            "latitude",
            "longitude",
            "distance_km",
            "distance_label",
            "likes_count",
            "reviews_count",
            "created_at",
            "updated_at",
        )
        read_only_fields = ("id", "store", "store_id", "claimed_count", "created_at", "updated_at")

    def get_likes_count(self, obj: Offer) -> int:
        return obj.likes.count()

    def get_reviews_count(self, obj: Offer) -> int:
        from reviews.models import Review

        return Review.objects.filter(voucher__offer=obj).count() + obj.comments.count()

    def validate_image_url(self, value: str | None) -> str:
        cleaned = (value or "").strip()
        if not cleaned:
            return ""
        if cleaned.startswith("http://") or cleaned.startswith("https://") or cleaned.startswith("/media/"):
            return cleaned
        return ""

    def create(self, validated_data):
        import os
        import secrets
        import uuid
        from django.conf import settings
        from django.core.files.storage import default_storage

        image_file = validated_data.pop("image", None)
        if image_file is not None:
            ext = os.path.splitext(image_file.name or "")[1].lower() or ".jpg"
            saved_rel = default_storage.save(f"offers/{uuid.uuid4().hex}{ext}", image_file)
            rel_url = f"{settings.MEDIA_URL.rstrip('/')}/{saved_rel.lstrip('/')}"
            request = self.context.get("request")
            validated_data["image_url"] = request.build_absolute_uri(rel_url) if request else rel_url

        raw_qr = (validated_data.get("qr_code") or "").strip()
        if not raw_qr or raw_qr.startswith("QR #") or Offer.objects.filter(qr_code=raw_qr).exists():
            alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            for _ in range(12):
                suffix = "".join(secrets.choice(alphabet) for _ in range(6))
                candidate = f"EZ-{suffix}"
                if not Offer.objects.filter(qr_code=candidate).exists():
                    validated_data["qr_code"] = candidate
                    break
        return super().create(validated_data)


class BoostListingSerializer(serializers.ModelSerializer):
    offer_title = serializers.CharField(source="offer.title", read_only=True)
    store_name = serializers.CharField(source="store.name", read_only=True)

    class Meta:
        model = BoostListing
        fields = (
            "id",
            "offer",
            "offer_title",
            "store",
            "store_name",
            "duration_days",
            "price_npr",
            "status",
            "payment_reference",
            "starts_at",
            "expires_at",
            "created_at",
            "updated_at",
        )
        read_only_fields = ("id", "store", "price_npr", "status", "starts_at", "expires_at", "created_at", "updated_at")

    def validate_duration_days(self, value: int) -> int:
        if value not in BOOST_PLAN_PRICES_NPR:
            raise serializers.ValidationError("Choose a valid boost duration: 1, 3, or 7 days.")
        return value
