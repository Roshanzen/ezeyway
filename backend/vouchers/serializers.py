from rest_framework import serializers

from .models import Voucher


class VoucherSerializer(serializers.ModelSerializer):
    offer_title = serializers.CharField(source="offer.title", read_only=True)
    store_name = serializers.CharField(source="offer.store.name", read_only=True)
    deal_price = serializers.DecimalField(source="offer.deal_price", max_digits=10, decimal_places=2, read_only=True)
    customer_name = serializers.CharField(source="customer.full_name", read_only=True)
    customer_phone = serializers.CharField(source="customer.phone_e164", read_only=True)
    voucher_code = serializers.CharField(source="qr_token", read_only=True)

    class Meta:
        model = Voucher
        fields = (
            "id",
            "offer",
            "offer_title",
            "store_name",
            "deal_price",
            "customer_name",
            "customer_phone",
            "qr_token",
            "voucher_code",
            "status",
            "claimed_at",
            "expires_at",
            "redeemed_at",
        )
        read_only_fields = fields


class VoucherClaimSerializer(serializers.Serializer):
    offer_id = serializers.UUIDField(required=False)


class VoucherVerifySerializer(serializers.Serializer):
    qr_token = serializers.CharField(max_length=64, required=False, allow_blank=True)
    voucher_code = serializers.CharField(max_length=64, required=False, allow_blank=True)

    def validate(self, attrs):
        raw = (attrs.get("qr_token") or attrs.get("voucher_code") or "").strip()
        if not raw:
            raise serializers.ValidationError({"qr_token": "Provide qr_token or voucher_code."})
        attrs["resolved_token"] = raw.upper()
        return attrs
