import math

from django.db.models import ExpressionWrapper, F, FloatField, Value
from django.db.models.functions import ACos, Cos, Greatest, Least, Radians, Sin


def haversine_km(lat1: float, lng1: float, lat2: float, lng2: float) -> float:
    r = 6371.0
    d_lat = math.radians(lat2 - lat1)
    d_lng = math.radians(lng2 - lng1)
    a = (
        math.sin(d_lat / 2) ** 2
        + math.cos(math.radians(lat1)) * math.cos(math.radians(lat2)) * math.sin(d_lng / 2) ** 2
    )
    return r * 2 * math.atan2(math.sqrt(a), math.sqrt(max(0.0, 1.0 - a)))


def format_distance_label(distance_km: float) -> str:
    if distance_km < 1.0:
        return f"{max(50, round(distance_km * 1000))} m"
    return f"{distance_km:.1f} km"


def annotate_distance_sql(queryset, user_lat: float, user_lng: float, lat_field="latitude", lng_field="longitude"):
    """SQL Haversine distance annotation (for MySQL/PostgreSQL). Falls back in Python on SQLite."""
    lat_rad = Radians(F(lat_field))
    lng_rad = Radians(F(lng_field))
    u_lat_rad = math.radians(user_lat)
    u_lng_rad = math.radians(user_lng)
    cosine_arg = Least(
        Value(1.0),
        Greatest(
            Value(-1.0),
            math.sin(u_lat_rad) * Sin(lat_rad) + math.cos(u_lat_rad) * Cos(lat_rad) * Cos(lng_rad - u_lng_rad),
        ),
    )
    return queryset.exclude(**{f"{lat_field}__isnull": True, f"{lng_field}__isnull": True}).annotate(
        distance_km=ExpressionWrapper(6371.0 * ACos(cosine_arg), output_field=FloatField())
    )
