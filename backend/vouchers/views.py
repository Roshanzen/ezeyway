from datetime import timedelta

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
    def post(self, request, pk=None):
        serializer = VoucherClaimSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        offer_id = pk or serializer.validated_data.get("offer_id")
        if not offer_id:
            return Response({"detail": "offer_id is required.", "code": "missing_offer_id"}, status=status.HTTP_400_BAD_REQUEST)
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
        token = serializer.validated_data["resolved_token"]
        now = timezone.now()

        with transaction.atomic():
            voucher = (
                Voucher.objects.select_for_update()
                .select_related("offer", "offer__store", "offer__store__vendor", "customer")
                .filter(qr_token=token)
                .first()
            )
            if not voucher:
                return Response({"detail": "Invalid QR voucher code.", "code": "not_found"}, status=status.HTTP_404_NOT_FOUND)
            if voucher.offer.store.vendor.user_id != request.user.id:
                return Response({"detail": "Voucher belongs to another store.", "code": "wrong_store"}, status=status.HTTP_403_FORBIDDEN)
            if voucher.status == Voucher.Status.REDEEMED:
                ts = voucher.redeemed_at.strftime("%Y-%m-%d %H:%M") if voucher.redeemed_at else "earlier"
                return Response({"detail": f"Voucher already redeemed at {ts}", "code": "already_redeemed"}, status=status.HTTP_400_BAD_REQUEST)
            if voucher.status != Voucher.Status.ACTIVE or now >= voucher.expires_at:
                return Response({"detail": "Offer has expired.", "code": "expired"}, status=status.HTTP_400_BAD_REQUEST)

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


class VendorDashboardMetricsView(APIView):
    """
    Real claimed-vs-visited conversion metrics scoped strictly to request.user's own stores.
    Supports ?range=today|7d|30d. Never exposes customer PII in activity logs.
    """

    permission_classes = [IsApprovedVendor]

    def get(self, request):
        range_param = request.query_params.get("range", "today").lower()
        now = timezone.now()
        if range_param == "7d":
            since = now - timedelta(days=7)
        elif range_param == "30d":
            since = now - timedelta(days=30)
        else:
            range_param = "today"
            since = now.replace(hour=0, minute=0, second=0, microsecond=0)

        vendor_offers = Offer.objects.select_related("store").filter(store__vendor__user=request.user)
        offers_live = vendor_offers.filter(status=Offer.Status.LIVE, expires_at__gt=now).count()

        vouchers_qs = Voucher.objects.select_related("offer").filter(
            offer__store__vendor__user=request.user,
            claimed_at__gte=since,
        )
        claimed_total = vouchers_qs.count()
        visited_total = vouchers_qs.filter(status=Voucher.Status.REDEEMED).count()
        conversion_pct = round((visited_total / claimed_total) * 100.0, 1) if claimed_total > 0 else 0.0

        breakdown = []
        for offer in vendor_offers.order_by("-created_at"):
            o_qs = vouchers_qs.filter(offer=offer)
            o_claimed = o_qs.count()
            o_visited = o_qs.filter(status=Voucher.Status.REDEEMED).count()
            breakdown.append(
                {
                    "offer_id": str(offer.id),
                    "title": offer.title,
                    "claimed": o_claimed,
                    "visited": o_visited,
                    "conversion_percent": round((o_visited / o_claimed) * 100.0, 1) if o_claimed > 0 else 0.0,
                    "remaining_quantity": offer.remaining_slots,
                    "expires_at": offer.expires_at.isoformat(),
                }
            )

        # Privacy-safe recent activity (no customer phone/email/name PII)
        recent = []
        for v in vouchers_qs.order_by("-claimed_at")[:20]:
            if v.redeemed_at:
                recent.append({"type": "REDEEMED", "offer_title": v.offer.title, "voucher_ref": v.qr_token[-4:], "at": v.redeemed_at.isoformat()})
            else:
                recent.append({"type": "CLAIMED", "offer_title": v.offer.title, "voucher_ref": v.qr_token[-4:], "at": v.claimed_at.isoformat()})

        return Response(
            {
                "range": range_param,
                "offers_live": offers_live,
                "vouchers_claimed": claimed_total,
                "customers_visited": visited_total,
                "conversion_percent": conversion_pct,
                "breakdown": breakdown,
                "recent_activity": recent,
            }
        )
