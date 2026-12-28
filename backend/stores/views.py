from django.db import transaction
from django.shortcuts import get_object_or_404
from drf_spectacular.utils import extend_schema
from rest_framework import status
from rest_framework.permissions import AllowAny
from rest_framework.response import Response
from rest_framework.views import APIView

from accounts.models import AuditLog, VendorProfile
from accounts.permissions import IsApprovedVendor, IsCustomerMember

from .geo import format_distance_label, haversine_km
from .models import FavoriteStore, Store
from .serializers import StoreLocationUpdateSerializer, StoreSerializer


class PublicStoreListView(APIView):
    permission_classes = [AllowAny]

    @extend_schema(responses=StoreSerializer(many=True))
    def get(self, request):
        try:
            lat = float(request.query_params["lat"])
            lng = float(request.query_params["lng"])
            radius_km = float(request.query_params.get("radius_km", 3.0))
        except (KeyError, ValueError):
            stores = Store.objects.filter(is_open=True, latitude__isnull=False, longitude__isnull=False).order_by("-created_at")[:50]
            return Response({"count": len(stores), "results": StoreSerializer(stores, many=True).data})

        qs = Store.objects.filter(is_open=True, latitude__isnull=False, longitude__isnull=False)
        results = []
        for s in qs:
            dist = haversine_km(lat, lng, float(s.latitude), float(s.longitude))
            if dist <= radius_km:
                row = StoreSerializer(s).data
                row["distance_km"] = round(dist, 2)
                row["distance_label"] = format_distance_label(dist)
                results.append(row)
        results.sort(key=lambda r: r["distance_km"])
        return Response({"count": len(results), "results": results})


class VendorStoreCreateView(APIView):
    permission_classes = [IsApprovedVendor]

    @extend_schema(request=StoreSerializer, responses=StoreSerializer)
    def post(self, request):
        vendor = get_object_or_404(VendorProfile, user=request.user)
        serializer = StoreSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        store = serializer.save(vendor=vendor)
        return Response(StoreSerializer(store).data, status=status.HTTP_201_CREATED)

    @extend_schema(responses=StoreSerializer(many=True))
    def get(self, request):
        stores = Store.objects.filter(vendor__user=request.user).order_by("-created_at")
        return Response({"count": stores.count(), "results": StoreSerializer(stores, many=True).data})


class VendorStoreDetailView(APIView):
    permission_classes = [IsApprovedVendor]

    def _get_owned_store(self, request, pk):
        return get_object_or_404(Store, pk=pk, vendor__user=request.user)

    @extend_schema(responses=StoreSerializer)
    def get(self, request, pk):
        store = self._get_owned_store(request, pk)
        return Response(StoreSerializer(store).data)

    @extend_schema(request=StoreSerializer, responses=StoreSerializer)
    def patch(self, request, pk):
        store = self._get_owned_store(request, pk)
        serializer = StoreSerializer(store, data=request.data, partial=True)
        serializer.is_valid(raise_exception=True)
        serializer.save()
        return Response(serializer.data)


class VendorStoreLocationUpdateView(APIView):
    permission_classes = [IsApprovedVendor]

    @extend_schema(request=StoreLocationUpdateSerializer, responses=StoreSerializer)
    def patch(self, request, pk):
        store = get_object_or_404(Store, pk=pk, vendor__user=request.user)
        serializer = StoreLocationUpdateSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        data = serializer.validated_data

        with transaction.atomic():
            store.latitude = data["latitude"]
            store.longitude = data["longitude"]
            store.locality = data["locality"]
            store.municipality = data["municipality"]
            store.district = data["district"]
            store.landmark = data["landmark"]
            store.save(update_fields=["latitude", "longitude", "locality", "municipality", "district", "landmark", "updated_at"])
            AuditLog.objects.create(
                actor=request.user,
                event_type="store_location_updated",
                phone_e164=request.user.phone_e164,
                metadata={"store_id": str(store.id), "locality": store.locality, "district": store.district},
            )

        return Response(StoreSerializer(store).data, status=status.HTTP_200_OK)


class FavoriteStoreListView(APIView):
    permission_classes = [IsCustomerMember]

    @extend_schema(responses=StoreSerializer(many=True))
    def get(self, request):
        stores = Store.objects.filter(favorited_by__user=request.user).order_by("-favorited_by__created_at")
        data = StoreSerializer(stores, many=True).data
        return Response({"count": len(data), "results": data})


class FavoriteStoreDetailView(APIView):
    permission_classes = [IsCustomerMember]

    def post(self, request, store_id):
        store = get_object_or_404(Store, pk=store_id)
        _, created = FavoriteStore.objects.get_or_create(user=request.user, store=store)
        return Response(
            {"store_id": str(store.id), "favorited": True, "created": created},
            status=status.HTTP_201_CREATED if created else status.HTTP_200_OK,
        )

    def delete(self, request, store_id):
        FavoriteStore.objects.filter(user=request.user, store_id=store_id).delete()
        return Response({"store_id": str(store_id), "favorited": False}, status=status.HTTP_200_OK)
