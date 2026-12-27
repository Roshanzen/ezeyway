"""
Django REST Framework Geospatial Query & Reverse-Geocoding Reference Module
Backend contract for https://ezeyway.com/api/v1/
"""

from __future__ import annotations

import math
from typing import Any
from urllib.request import urlopen
import json

from django.core.cache import cache
from django.db.models import F, FloatField, ExpressionWrapper
from django.db.models.functions import ACos, Cos, Radians, Sin
from rest_framework import status
from rest_framework.decorators import api_view, permission_classes
from rest_framework.permissions import AllowAny
from rest_framework.response import Response


def annotate_haversine_distance(queryset, user_lat: float, user_lng: float, lat_field: str = "latitude", lng_field: str = "longitude"):
    """
    Annotates a Django QuerySet with SQL Haversine `distance_km`.
    """
    lat_rad = Radians(F(lat_field))
    lng_rad = Radians(F(lng_field))
    u_lat_rad = math.radians(user_lat)
    u_lng_rad = math.radians(user_lng)

    cosine_arg = (
        math.sin(u_lat_rad) * Sin(lat_rad)
        + math.cos(u_lat_rad) * Cos(lat_rad) * Cos(lng_rad - u_lng_rad)
    )
    distance_expr = ExpressionWrapper(
        6371.0 * ACos(cosine_arg),
        output_field=FloatField(),
    )
    return queryset.exclude(**{f"{lat_field}__isnull": True, f"{lng_field}__isnull": True}).annotate(
        distance_km=distance_expr
    )


def format_distance_label(distance_km: float) -> str:
    if distance_km < 1.0:
        meters = max(50, round(distance_km * 1000))
        return f"{meters} m"
    return f"{distance_km:.1f} km"


def parse_geo_params(request) -> tuple[float, float, float, str]:
    lat = float(request.query_params.get("lat", 27.7172))
    lng = float(request.query_params.get("lng", 85.3240))
    radius_km = float(request.query_params.get("radius_km", 3.0))
    ordering = request.query_params.get("ordering", "distance")
    if ordering not in ("distance", "popularity"):
        ordering = "distance"
    return lat, lng, radius_km, ordering


@api_view(["GET"])
@permission_classes([AllowAny])
def public_offers_list(request, offer_queryset_provider, serializer_cls):
    """GET /api/v1/offers/?lat=<lat>&lng=<lng>&radius_km=3.0&ordering=distance|popularity"""
    lat, lng, radius_km, ordering = parse_geo_params(request)
    qs = annotate_haversine_distance(
        offer_queryset_provider().filter(status="live", store__is_open=True),
        lat,
        lng,
        lat_field="store__latitude",
        lng_field="store__longitude",
    ).filter(distance_km__lte=radius_km)

    qs = qs.order_by("distance_km") if ordering == "distance" else qs.order_by("-likes", "-claimed_count", "distance_km")
    data = serializer_cls(qs, many=True).data
    for row, obj in zip(data, qs):
        dist = float(getattr(obj, "distance_km", 0.0))
        row["distance_km"] = round(dist, 2)
        row["distance_label"] = format_distance_label(dist)
    return Response({"count": len(data), "results": data})


@api_view(["GET"])
@permission_classes([AllowAny])
def public_reels_list(request, offer_queryset_provider, serializer_cls):
    """GET /api/v1/reels/?lat=<lat>&lng=<lng>&radius_km=3.0&ordering=distance|popularity"""
    return public_offers_list(request, offer_queryset_provider, serializer_cls)


@api_view(["GET"])
@permission_classes([AllowAny])
def public_vendors_list(request, store_queryset_provider, serializer_cls):
    """GET /api/v1/vendors/?lat=<lat>&lng=<lng>&radius_km=3.0&ordering=distance|popularity"""
    lat, lng, radius_km, ordering = parse_geo_params(request)
    qs = annotate_haversine_distance(
        store_queryset_provider().filter(is_open=True),
        lat,
        lng,
    ).filter(distance_km__lte=radius_km)

    qs = qs.order_by("distance_km") if ordering == "distance" else qs.order_by("-rating", "-review_count", "distance_km")
    data = serializer_cls(qs, many=True).data
    for row, obj in zip(data, qs):
        dist = float(getattr(obj, "distance_km", 0.0))
        row["distance_km"] = round(dist, 2)
        row["distance_label"] = format_distance_label(dist)
    return Response({"count": len(data), "results": data})


@api_view(["GET"])
@permission_classes([AllowAny])
def reverse_geocode_view(request):
    """
    GET /api/v1/geo/reverse/?lat=<lat>&lng=<lng>
    Redis-cached reverse geocoding rounded to 4 decimal places (~11 m grid).
    """
    try:
        lat = round(float(request.query_params["lat"]), 4)
        lng = round(float(request.query_params["lng"]), 4)
    except (KeyError, ValueError):
        return Response({"detail": "Valid lat and lng query params required."}, status=status.HTTP_400_BAD_REQUEST)

    cache_key = f"ezeyway:geo:rev:{lat:.4f}:{lng:.4f}"
    cached: dict[str, Any] | None = cache.get(cache_key)
    if cached is not None:
        return Response({**cached, "cached": True})

    url = f"https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat={lat:.4f}&lon={lng:.4f}&accept-language=en"
    ward_area = "Kathmandu Valley"
    city = "Kathmandu"
    try:
        with urlopen(url, timeout=3) as resp:
            payload = json.loads(resp.read().decode("utf-8"))
        addr = payload.get("address", {})
        ward_area = addr.get("suburb") or addr.get("neighbourhood") or addr.get("road") or ward_area
        city = addr.get("city") or addr.get("town") or addr.get("municipality") or city
    except Exception:
        pass

    result = {
        "latitude": lat,
        "longitude": lng,
        "ward_area": ward_area,
        "city": city,
        "display_label": f"{ward_area}, {city}",
    }
    cache.set(cache_key, result, timeout=60 * 60 * 24 * 7)
    return Response({**result, "cached": False})
