from rest_framework import serializers

from vouchers.models import Voucher

from .models import Review


class ReviewSerializer(serializers.ModelSerializer):
    store_name = serializers.CharField(source="store.name", read_only=True)
    customer_name = serializers.CharField(source="customer.full_name", read_only=True)

    class Meta:
        model = Review
        fields = (
            "id",
            "voucher",
            "store",
            "store_name",
            "customer_name",
            "rating",
            "comment",
            "merchant_reply",
            "created_at",
            "updated_at",
        )
        read_only_fields = ("id", "store", "store_name", "customer_name", "merchant_reply", "created_at", "updated_at")

    def validate_voucher(self, value: Voucher) -> Voucher:
        request = self.context.get("request")
        if request and value.customer_id != request.user.id:
            raise serializers.ValidationError("You can only review your own voucher.")
        if value.status != Voucher.Status.REDEEMED:
            raise serializers.ValidationError("Reviews unlock only after the voucher is verified in-store.")
        if hasattr(value, "review"):
            raise serializers.ValidationError("A review has already been submitted for this voucher.")
        return value
