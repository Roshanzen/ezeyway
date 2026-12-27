from rest_framework import serializers

from .models import Voucher


class VoucherSerializer(serializers.ModelSerializer):
    offer_title = serializers.CharField(source="offer.title", read_only=True)
    store_name = serializers.CharField(source="offer.store.name", read_only=True)
    deal_price = serializers.DecimalField(source="offer.deal_price", max_digits=10, decimal_places=2, read_only=True)

    class Meta:
        model = Voucher
        fields = (
            "id",
            "offer",
            "offer_title",
            "store_name",
            "deal_price",
            "qr_token",
            "status",
            "claimed_at",
            "expires_at",
            "redeemed_at",
        )
        read_only_fields = fields


class VoucherClaimSerializer(serializers.Serializer):
    offer_id = serializers.UUIDField()


class VoucherVerifySerializer(serializers.Serializer):
    qr_token = serializers.CharField(max_length=24)
