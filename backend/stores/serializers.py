from rest_framework import serializers

from .models import Store


class StoreSerializer(serializers.ModelSerializer):
    distance_km = serializers.FloatField(read_only=True, required=False)
    distance_label = serializers.CharField(read_only=True, required=False)

    class Meta:
        model = Store
        fields = (
            "id",
            "name",
            "category",
            "short_description",
            "phone_contact",
            "logo_url",
            "cover_image_url",
            "latitude",
            "longitude",
            "locality",
            "municipality",
            "district",
            "landmark",
            "is_open",
            "is_verified",
            "distance_km",
            "distance_label",
            "created_at",
            "updated_at",
        )
        read_only_fields = ("id", "is_verified", "created_at", "updated_at")


class StoreLocationUpdateSerializer(serializers.Serializer):
    latitude = serializers.DecimalField(max_digits=9, decimal_places=6, min_value=-90, max_value=90)
    longitude = serializers.DecimalField(max_digits=9, decimal_places=6, min_value=-180, max_value=180)
    locality = serializers.CharField(max_length=120, allow_blank=True, required=False, default="")
    municipality = serializers.CharField(max_length=120, allow_blank=True, required=False, default="")
    district = serializers.CharField(max_length=120, allow_blank=True, required=False, default="")
    landmark = serializers.CharField(max_length=255, allow_blank=True, required=False, default="")
