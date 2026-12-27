from django.urls import path

from .views import (
    LogoutView,
    MeAppsView,
    MeView,
    OTPRequestView,
    OTPVerifyView,
    TokenRefreshRotateView,
    VendorAccessRequestView,
)

urlpatterns = [
    path("otp/request/", OTPRequestView.as_view(), name="auth-otp-request"),
    path("otp/verify/", OTPVerifyView.as_view(), name="auth-otp-verify"),
    path("token/refresh/", TokenRefreshRotateView.as_view(), name="auth-token-refresh"),
    path("logout/", LogoutView.as_view(), name="auth-logout"),
    path("me/", MeView.as_view(), name="auth-me"),
    path("me/apps/", MeAppsView.as_view(), name="auth-me-apps"),
    path("vendor/access/", VendorAccessRequestView.as_view(), name="auth-vendor-access"),
]
