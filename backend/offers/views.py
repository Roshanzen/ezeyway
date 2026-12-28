import math

from django.shortcuts import get_object_or_404
from django.utils import timezone
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.exceptions import PermissionDenied
from rest_framework.permissions import AllowAny
from rest_framework.response import Response
from rest_framework.views import APIView

from accounts.permissions import IsApprovedVendor
from stores.geo import format_distance_label, haversine_km
from stores.models import Store

from .models import BOOST_PLAN_PRICES_NPR, BoostListing, Offer
from .serializers import BoostListingSerializer, OfferSerializer, PublicOfferSerializer

KATHMANDU_VALLEY_BOUNDS = {
    "min_lat": 27.60,
    "max_lat": 27.80,
    "min_lng": 85.20,
    "max_lng": 85.46,
}
MAX_PUBLIC_RESULTS = 50


class PublicOfferListView(APIView):
    permission_classes = [AllowAny]

    @extend_schema(responses=PublicOfferSerializer(many=True))
    def get(self, request):
        now = timezone.now()
        raw_lat = request.query_params.get("lat")
        raw_lng = request.query_params.get("lng")
        raw_radius = request.query_params.get("radius_km", "5")

        try:
            radius_km = float(raw_radius)
        except (TypeError, ValueError):
            return Response(
                {"detail": "radius_km must be a valid number.", "code": "invalid_radius"},
                status=status.HTTP_400_BAD_REQUEST,
            )
        if not (0 < radius_km <= 50.0):
            return Response(
                {"detail": "radius_km must be between 0 and 50.", "code": "invalid_radius"},
                status=status.HTTP_400_BAD_REQUEST,
            )

        base_qs = Offer.objects.select_related("store").filter(
            status=Offer.Status.LIVE,
            starts_at__lte=now,
            expires_at__gte=now,
            store__is_open=True,
        )

        # Require both lat and lng together if either is supplied
        if (raw_lat is not None) != (raw_lng is not None):
            return Response(
                {"detail": "Both lat and lng query parameters are required together.", "code": "invalid_coordinates"},
                status=status.HTTP_400_BAD_REQUEST,
            )

        # Without coordinates, return latest valid public offers inside Kathmandu Valley only
        if raw_lat is None and raw_lng is None:
            valley_qs = (
                base_qs.filter(
                    store__latitude__gte=KATHMANDU_VALLEY_BOUNDS["min_lat"],
                    store__latitude__lte=KATHMANDU_VALLEY_BOUNDS["max_lat"],
                    store__longitude__gte=KATHMANDU_VALLEY_BOUNDS["min_lng"],
                    store__longitude__lte=KATHMANDU_VALLEY_BOUNDS["max_lng"],
                )
                .order_by("-created_at")[:MAX_PUBLIC_RESULTS]
            )
            data = PublicOfferSerializer(valley_qs, many=True).data
            return Response({"count": len(data), "radius_km": radius_km, "results": data})

        try:
            lat = float(raw_lat)
            lng = float(raw_lng)
        except (TypeError, ValueError):
            return Response(
                {"detail": "lat and lng must be valid numbers.", "code": "invalid_coordinates"},
                status=status.HTTP_400_BAD_REQUEST,
            )
        if not (-90.0 <= lat <= 90.0 and -180.0 <= lng <= 180.0):
            return Response(
                {"detail": "lat must be in [-90, 90] and lng in [-180, 180].", "code": "invalid_coordinates"},
                status=status.HTTP_400_BAD_REQUEST,
            )

        # Bounding-box prefilter before exact Haversine calculation
        lat_delta = radius_km / 111.0
        cos_lat = max(0.01, math.cos(math.radians(lat)))
        lng_delta = radius_km / (111.0 * cos_lat)
        candidates = base_qs.filter(
            store__latitude__isnull=False,
            store__longitude__isnull=False,
            store__latitude__gte=lat - lat_delta,
            store__latitude__lte=lat + lat_delta,
            store__longitude__gte=lng - lng_delta,
            store__longitude__lte=lng + lng_delta,
        )

        # Map active non-expired boosts so boosted offers sort first INSIDE the requested radius
        active_boosts = {
            b.offer_id: b.expires_at
            for b in BoostListing.objects.filter(status=BoostListing.Status.ACTIVE, expires_at__gt=now)
        }

        results = []
        for offer in candidates:
            dist = haversine_km(lat, lng, float(offer.store.latitude), float(offer.store.longitude))
            if dist <= radius_km:
                boost_exp = active_boosts.get(offer.id)
                row = PublicOfferSerializer(offer).data
                row["distance_km"] = round(dist, 2)
                row["distance_label"] = format_distance_label(dist)
                row["is_boosted"] = boost_exp is not None
                row["boost_expires_at"] = boost_exp.isoformat() if boost_exp else None
                results.append(row)

        # Boosted listings appear first ONLY within the distance-filtered nearby results
        results.sort(key=lambda r: (0 if r["is_boosted"] else 1, r["distance_km"]))
        bounded = results[:MAX_PUBLIC_RESULTS]
        return Response({"count": len(bounded), "radius_km": radius_km, "results": bounded})


class PublicOfferDetailView(APIView):
    permission_classes = [AllowAny]

    @extend_schema(responses=PublicOfferSerializer)
    def get(self, request, pk):
        now = timezone.now()
        offer = get_object_or_404(
            Offer.objects.select_related("store").filter(
                status=Offer.Status.LIVE,
                starts_at__lte=now,
                expires_at__gte=now,
                store__is_open=True,
            ),
            pk=pk,
        )
        return Response(PublicOfferSerializer(offer).data)


class VendorOfferListCreateView(APIView):
    """Strictly merchant-scoped offers endpoint. Never falls back to public offers."""

    permission_classes = [IsApprovedVendor]

    def get_queryset(self):
        return (
            Offer.objects.select_related("store", "store__vendor")
            .filter(store__vendor__user=self.request.user)
            .order_by("-created_at")
        )

    @extend_schema(responses=OfferSerializer(many=True))
    def get(self, request):
        qs = self.get_queryset()
        return Response({"count": qs.count(), "results": OfferSerializer(qs, many=True).data})

    @extend_schema(request=OfferSerializer, responses=OfferSerializer)
    def post(self, request):
        # Strictly derive the store from the authenticated vendor; NEVER trust client-supplied store/store_id.
        owned_store = (
            Store.objects.filter(vendor__user=request.user)
            .order_by("created_at")
            .first()
        )
        if not owned_store:
            raise PermissionDenied("No authorized store found.")

        # Reject explicit forged store / store_id targeting another merchant's store
        forged_id = request.data.get("store_id") or request.data.get("store")
        if forged_id is not None and str(forged_id).strip() != "":
            is_owned = Store.objects.filter(id=forged_id, vendor__user=request.user).exists()
            if not is_owned:
                raise PermissionDenied("Cannot create an offer for another merchant's store.")
            owned_store = Store.objects.get(id=forged_id, vendor__user=request.user)

        serializer = OfferSerializer(data=request.data, context={"request": request})
        serializer.is_valid(raise_exception=True)
        offer = serializer.save(store=owned_store)
        return Response(OfferSerializer(offer).data, status=status.HTTP_201_CREATED)


class VendorOfferDetailView(APIView):
    permission_classes = [IsApprovedVendor]

    def get_queryset(self):
        return Offer.objects.select_related("store", "store__vendor").filter(
            store__vendor__user=self.request.user
        )

    def _get_owned(self, pk):
        return get_object_or_404(self.get_queryset(), pk=pk)

    @extend_schema(responses=OfferSerializer)
    def get(self, request, pk):
        return Response(OfferSerializer(self._get_owned(pk)).data)

    @extend_schema(request=OfferSerializer, responses=OfferSerializer)
    def patch(self, request, pk):
        offer = self._get_owned(pk)
        # Prevent transferring an offer to another merchant's store
        forged_id = request.data.get("store_id") or request.data.get("store")
        if forged_id is not None and str(forged_id).strip() != "" and str(forged_id) != str(offer.store_id):
            raise PermissionDenied("Cannot transfer an offer to another merchant's store.")
        serializer = OfferSerializer(offer, data=request.data, partial=True, context={"request": request})
        serializer.is_valid(raise_exception=True)
        serializer.save(store=offer.store)
        return Response(OfferSerializer(offer).data)

    def delete(self, request, pk):
        offer = self._get_owned(pk)
        offer.delete()
        return Response(status=status.HTTP_204_NO_CONTENT)


class VendorBoostListCreateView(APIView):
    """
    Creates boost listings in PENDING_PAYMENT state.
    TODO(payments): Connect eSewa / Khalti payment verification webhook before auto-activating.
    Admin/manual activation is available via Django Admin.
    """

    permission_classes = [IsApprovedVendor]

    @extend_schema(responses=BoostListingSerializer(many=True))
    def get(self, request):
        now = timezone.now()
        # Server-side auto-expiry check
        BoostListing.objects.filter(
            store__vendor__user=request.user,
            status=BoostListing.Status.ACTIVE,
            expires_at__lte=now,
        ).update(status=BoostListing.Status.EXPIRED)
        qs = (
            BoostListing.objects.select_related("offer", "store")
            .filter(store__vendor__user=request.user)
            .order_by("-created_at")
        )
        return Response({"count": qs.count(), "plans": BOOST_PLAN_PRICES_NPR, "results": BoostListingSerializer(qs, many=True).data})

    @extend_schema(request=BoostListingSerializer, responses=BoostListingSerializer)
    def post(self, request):
        serializer = BoostListingSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        offer = serializer.validated_data["offer"]
        duration_days = serializer.validated_data["duration_days"]

        if offer.store.vendor.user_id != request.user.id:
            raise PermissionDenied("Cannot boost another merchant's offer.")

        price_npr = BOOST_PLAN_PRICES_NPR[duration_days]
        boost = BoostListing.objects.create(
            offer=offer,
            store=offer.store,
            duration_days=duration_days,
            price_npr=price_npr,
            status=BoostListing.Status.PENDING_PAYMENT,
            payment_reference=serializer.validated_data.get("payment_reference", ""),
        )
        return Response(BoostListingSerializer(boost).data, status=status.HTTP_201_CREATED)
