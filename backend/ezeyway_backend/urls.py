from django.conf import settings
from django.conf.urls.static import static
from django.contrib import admin
from django.http import JsonResponse
from django.urls import include, path
from drf_spectacular.views import SpectacularAPIView, SpectacularSwaggerView

from offers.views import ImageUploadView


def health_check(_request):
    return JsonResponse({"status": "ok", "service": "ezeyway-api"})


urlpatterns = [
    path("admin/", admin.site.urls),
    path("api/v1/health/", health_check, name="health-check"),
    path("api/v1/auth/", include("accounts.urls")),
    path("api/v1/stores/", include("stores.urls")),
    path("api/v1/offers/", include("offers.urls")),
    path("api/v1/vendor/", include("offers.vendor_urls")),
    path("api/v1/uploads/", ImageUploadView.as_view(), name="image-upload"),
    path("api/v1/vouchers/", include("vouchers.urls")),
    path("api/v1/reviews/", include("reviews.urls")),
    path("api/schema/", SpectacularAPIView.as_view(), name="schema"),
    path("api/docs/", SpectacularSwaggerView.as_view(url_name="schema"), name="swagger-ui"),
]

if settings.DEBUG:
    urlpatterns += static(settings.MEDIA_URL, document_root=settings.MEDIA_ROOT)
