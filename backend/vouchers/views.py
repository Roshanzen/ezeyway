from django.db import IntegrityError, transaction
from django.utils import timezone
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.response import Response
from rest_framework.views import APIView

from accounts.models import AuditLog
from accounts.permissions import IsApprovedVendor, IsCustomerMember
from offers.models import Offer

from .models import Voucher
from .serializers import VoucherClaimSerializer, VoucherSerializer, VoucherVerifySerializer


class CustomerVoucherListView(APIView):
    permission_classes = [IsCustomerMember]

    @extend_schema(responses=VoucherSerializer(many=True))
    def get(self, request):
        qs = (
            Voucher.objects.select_related("offer", "offer__store")
            .filter(customer=request.user)
            .order_by("-claimed_at")
        )
        return Response({"count": qs.count(), "results": VoucherSerializer(qs, many=True).data})


class VoucherClaimView(APIView):
    permission_classes = [IsCustomerMember]

    @extend_schema(request=VoucherClaimSerializer, responses=VoucherSerializer)
    def post(self, request):
        serializer = VoucherClaimSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        offer_id = serializer.validated_data["offer_id"]
        now = timezone.now()

        try:
            with transaction.atomic():
                offer = Offer.objects.select_for_update().select_related("store").filter(id=offer_id).first()
                if not offer:
                    return Response({"detail": "Offer not found.", "code": "not_found"}, status=status.HTTP_404_NOT_FOUND)
                if offer.status != Offer.Status.LIVE or now >= offer.expires_at or not offer.store.is_open:
                    return Response({"detail": "Offer is no longer active.", "code": "offer_inactive"}, status=status.HTTP_400_BAD_REQUEST)
                if Voucher.objects.filter(offer=offer, customer=request.user).exists():
                    return Response({"detail": "You have already claimed this offer.", "code": "already_claimed"}, status=status.HTTP_400_BAD_REQUEST)
                if offer.claimed_count >= offer.total_slots:
                    return Response({"detail": "All flash-deal slots have been claimed.", "code": "sold_out"}, status=status.HTTP_400_BAD_REQUEST)

                offer.claimed_count += 1
                offer.save(update_fields=["claimed_count", "updated_at"])
                voucher = Voucher.objects.create(
                    offer=offer,
                    customer=request.user,
                    expires_at=offer.expires_at,
                )
                AuditLog.objects.create(
                    actor=request.user,
                    event_type="voucher_claimed",
                    phone_e164=request.user.phone_e164,
                    metadata={"offer_id": str(offer.id), "voucher_id": str(voucher.id)},
                )
        except IntegrityError:
            return Response({"detail": "You have already claimed this offer.", "code": "already_claimed"}, status=status.HTTP_400_BAD_REQUEST)

        return Response(VoucherSerializer(voucher).data, status=status.HTTP_201_CREATED)


class VoucherVerifyView(APIView):
    permission_classes = [IsApprovedVendor]

    @extend_schema(request=VoucherVerifySerializer, responses=VoucherSerializer)
    def post(self, request):
        serializer = VoucherVerifySerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        token = serializer.validated_data["qr_token"].strip().upper()
        now = timezone.now()

        with transaction.atomic():
            voucher = (
                Voucher.objects.select_for_update()
                .select_related("offer", "offer__store", "offer__store__vendor")
                .filter(qr_token=token)
                .first()
            )
            if not voucher:
                return Response({"detail": "Invalid QR voucher code.", "code": "not_found"}, status=status.HTTP_404_NOT_FOUND)
            if voucher.offer.store.vendor.user_id != request.user.id:
                return Response({"detail": "This voucher belongs to a different store.", "code": "wrong_store"}, status=status.HTTP_403_FORBIDDEN)
            if voucher.status == Voucher.Status.REDEEMED:
                return Response({"detail": "Voucher has already been redeemed.", "code": "already_redeemed"}, status=status.HTTP_400_BAD_REQUEST)
            if voucher.status != Voucher.Status.ACTIVE or now >= voucher.expires_at:
                return Response({"detail": "Voucher has expired or is inactive.", "code": "expired"}, status=status.HTTP_400_BAD_REQUEST)

            voucher.status = Voucher.Status.REDEEMED
            voucher.redeemed_at = now
            voucher.redeemed_by = request.user
            voucher.save(update_fields=["status", "redeemed_at", "redeemed_by"])
            AuditLog.objects.create(
                actor=request.user,
                event_type="voucher_redeemed",
                phone_e164=request.user.phone_e164,
                metadata={"voucher_id": str(voucher.id), "store_id": str(voucher.offer.store_id)},
            )

        return Response(VoucherSerializer(voucher).data, status=status.HTTP_200_OK)
