from rest_framework import serializers

from .models import BOOST_PLAN_PRICES_NPR, BoostListing, Offer


class PublicOfferSerializer(serializers.ModelSerializer):
    """
    Public-safe serializer for unauthenticated discovery & Showcase GPS Demo.
    Intentionally omits qr_code (redemption secret) and merchant-private fields.
    """

    discount_label = serializers.CharField(source="badge_label", read_only=True)
    ends_at = serializers.DateTimeField(source="expires_at", read_only=True)
    max_claims = serializers.IntegerField(source="total_slots", read_only=True)
    remaining_slots = serializers.IntegerField(read_only=True)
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
            "remaining_slots",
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
        )
        read_only_fields = fields

    def get_store_logo(self, obj: Offer) -> str:
        return obj.store.logo_url or ""

    def get_latitude(self, obj: Offer) -> float | None:
        return float(obj.store.latitude) if obj.store.latitude is not None else None

    def get_longitude(self, obj: Offer) -> float | None:
        return float(obj.store.longitude) if obj.store.longitude is not None else None


class OfferSerializer(serializers.ModelSerializer):
    store = serializers.UUIDField(source="store_id", read_only=True)
    store_id = serializers.UUIDField(read_only=True)
    store_name = serializers.CharField(source="store.name", read_only=True)
    locality = serializers.CharField(source="store.locality", read_only=True)
    district = serializers.CharField(source="store.district", read_only=True)
    latitude = serializers.DecimalField(source="store.latitude", max_digits=9, decimal_places=6, read_only=True)
    longitude = serializers.DecimalField(source="store.longitude", max_digits=9, decimal_places=6, read_only=True)
    remaining_slots = serializers.IntegerField(read_only=True)
    distance_km = serializers.FloatField(read_only=True, required=False)
    distance_label = serializers.CharField(read_only=True, required=False)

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
            "remaining_slots",
            "status",
            "starts_at",
            "expires_at",
            "image_url",
            "locality",
            "district",
            "latitude",
            "longitude",
            "distance_km",
            "distance_label",
            "created_at",
            "updated_at",
        )
        read_only_fields = ("id", "store", "store_id", "claimed_count", "created_at", "updated_at")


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
