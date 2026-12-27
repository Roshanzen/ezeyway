from __future__ import annotations

import re
from datetime import timedelta
from unittest.mock import patch

from django.core.cache import cache
from django.test import TestCase, override_settings
from django.utils import timezone
from rest_framework.test import APIClient, APIRequestFactory

from .models import AppMembership, OTPChallenge, RefreshTokenRecord, User, VendorProfile
from .permissions import IsAdminStaff, IsApprovedVendor, IsCustomerMember, IsVendorOwner
from .phone import normalize_nepal_phone
from .sms import MockSMSProvider, SMSDeliveryError


def _extract_last_otp(phone_e164: str) -> str:
    msg = MockSMSProvider.last_sent[phone_e164]
    match = re.search(r"\b(\d{6})\b", msg)
    assert match, f"No 6-digit OTP found in message: {msg}"
    return match.group(1)


@override_settings(
    OTP_EXPIRY_SECONDS=300,
    OTP_RESEND_SECONDS=60,
    OTP_MAX_ATTEMPTS=5,
    OTP_RATE_PHONE_PER_HOUR=5,
    OTP_RATE_IP_PER_HOUR=20,
    OTP_RATE_DEVICE_PER_HOUR=10,
    SMS_PROVIDER="mock",
    DEBUG=True,
)
class NepalPhoneOTPTests(TestCase):
    def setUp(self):
        cache.clear()
        MockSMSProvider.last_sent.clear()
        self.client = APIClient()

    def test_nepal_phone_normalization(self):
        self.assertEqual(normalize_nepal_phone("9804128810"), "+9779804128810")
        self.assertEqual(normalize_nepal_phone("09804128810"), "+9779804128810")
        self.assertEqual(normalize_nepal_phone("+977 980-412-8810"), "+9779804128810")
        self.assertEqual(normalize_nepal_phone("9779712345678"), "+9779712345678")
        with self.assertRaises(ValueError):
            normalize_nepal_phone("+14155552671")
        with self.assertRaises(ValueError):
            normalize_nepal_phone("9504128810")

    def test_otp_request_verify_hmac_and_no_plaintext(self):
        req = self.client.post(
            "/api/v1/auth/otp/request/",
            {"phone": "9804128810", "device_id": "dev-1"},
            format="json",
        )
        self.assertEqual(req.status_code, 200)
        self.assertNotIn("otp", req.data)
        challenge_id = req.data["challenge_id"]
        otp = _extract_last_otp("+9779804128810")

        challenge = OTPChallenge.objects.get(id=challenge_id)
        self.assertNotEqual(challenge.otp_hmac_digest, otp)
        self.assertEqual(len(challenge.otp_hmac_digest), 64)

        verify = self.client.post(
            "/api/v1/auth/otp/verify/",
            {"challenge_id": challenge_id, "phone": "+9779804128810", "otp": otp, "device_id": "dev-1"},
            format="json",
        )
        self.assertEqual(verify.status_code, 200)
        self.assertIn("access", verify.data)
        self.assertIn("refresh", verify.data)
        self.assertTrue(verify.data["is_new_user"])
        # Only CUSTOMER membership is granted on phone verification
        apps = {a["app_code"]: a["status"] for a in verify.data["apps"]}
        self.assertEqual(apps, {"CUSTOMER": "ACTIVE"})

    def test_otp_single_use_and_duplicate_registration_maps_one_user(self):
        req = self.client.post("/api/v1/auth/otp/request/", {"phone": "9801112233"}, format="json")
        challenge_id = req.data["challenge_id"]
        otp = _extract_last_otp("+9779801112233")

        first = self.client.post(
            "/api/v1/auth/otp/verify/",
            {"challenge_id": challenge_id, "phone": "9801112233", "otp": otp},
            format="json",
        )
        self.assertEqual(first.status_code, 200)

        # Replay of consumed challenge must fail
        second = self.client.post(
            "/api/v1/auth/otp/verify/",
            {"challenge_id": challenge_id, "phone": "9801112233", "otp": otp},
            format="json",
        )
        self.assertEqual(second.status_code, 400)
        self.assertEqual(second.data["code"], "already_used")

        # Verify subsequent OTP login maps to the SAME user
        OTPChallenge.objects.filter(id=challenge_id).update(created_at=timezone.now() - timedelta(seconds=120))
        req2 = self.client.post("/api/v1/auth/otp/request/", {"phone": "9801112233"}, format="json")
        otp2 = _extract_last_otp("+9779801112233")
        again = self.client.post(
            "/api/v1/auth/otp/verify/",
            {"challenge_id": req2.data["challenge_id"], "phone": "9801112233", "otp": otp2},
            format="json",
        )
        self.assertEqual(again.status_code, 200)
        self.assertFalse(again.data["is_new_user"])
        self.assertEqual(User.objects.filter(phone_e164="+9779801112233").count(), 1)

    def test_otp_expiry(self):
        req = self.client.post("/api/v1/auth/otp/request/", {"phone": "9802223344"}, format="json")
        challenge_id = req.data["challenge_id"]
        otp = _extract_last_otp("+9779802223344")
        OTPChallenge.objects.filter(id=challenge_id).update(expires_at=timezone.now() - timedelta(seconds=1))

        res = self.client.post(
            "/api/v1/auth/otp/verify/",
            {"challenge_id": challenge_id, "phone": "9802223344", "otp": otp},
            format="json",
        )
        self.assertEqual(res.status_code, 400)
        self.assertEqual(res.data["code"], "expired")

    def test_otp_max_attempts_invalidates_challenge(self):
        req = self.client.post("/api/v1/auth/otp/request/", {"phone": "9803334455"}, format="json")
        challenge_id = req.data["challenge_id"]
        otp = _extract_last_otp("+9779803334455")
        wrong = "000000" if otp != "000000" else "999999"

        for _ in range(5):
            r = self.client.post(
                "/api/v1/auth/otp/verify/",
                {"challenge_id": challenge_id, "phone": "9803334455", "otp": wrong},
                format="json",
            )
            self.assertEqual(r.status_code, 400)

        # Even the correct OTP fails after 5 wrong attempts
        final = self.client.post(
            "/api/v1/auth/otp/verify/",
            {"challenge_id": challenge_id, "phone": "9803334455", "otp": otp},
            format="json",
        )
        self.assertEqual(final.status_code, 400)
        self.assertEqual(final.data["code"], "invalidated")

    def test_resend_cooldown_and_previous_challenge_invalidation(self):
        req1 = self.client.post("/api/v1/auth/otp/request/", {"phone": "9804445566"}, format="json")
        self.assertEqual(req1.status_code, 200)
        ch1_id = req1.data["challenge_id"]
        otp1 = _extract_last_otp("+9779804445566")

        # Immediate resend must be blocked by 60s cooldown
        too_soon = self.client.post("/api/v1/auth/otp/request/", {"phone": "9804445566"}, format="json")
        self.assertEqual(too_soon.status_code, 429)

        # After cooldown, resend succeeds and invalidates ch1
        OTPChallenge.objects.filter(id=ch1_id).update(created_at=timezone.now() - timedelta(seconds=65))
        req2 = self.client.post("/api/v1/auth/otp/request/", {"phone": "9804445566"}, format="json")
        self.assertEqual(req2.status_code, 200)

        old_verify = self.client.post(
            "/api/v1/auth/otp/verify/",
            {"challenge_id": ch1_id, "phone": "9804445566", "otp": otp1},
            format="json",
        )
        self.assertEqual(old_verify.status_code, 400)
        self.assertEqual(old_verify.data["code"], "invalidated")

    @patch("accounts.otp_service.get_sms_provider")
    def test_sms_failure_invalidates_challenge_and_returns_503(self, mock_get_provider):
        mock_provider = mock_get_provider.return_value
        mock_provider.name = "http"
        mock_provider.send_otp.side_effect = SMSDeliveryError("Gateway timeout")

        res = self.client.post("/api/v1/auth/otp/request/", {"phone": "9805556677"}, format="json")
        self.assertEqual(res.status_code, 503)
        ch = OTPChallenge.objects.filter(phone_e164="+9779805556677").first()
        self.assertIsNotNone(ch)
        self.assertIsNotNone(ch.invalidated_at)

    def test_jwt_rotation_and_logout_revocation(self):
        req = self.client.post("/api/v1/auth/otp/request/", {"phone": "9806667788"}, format="json")
        otp = _extract_last_otp("+9779806667788")
        verify = self.client.post(
            "/api/v1/auth/otp/verify/",
            {"challenge_id": req.data["challenge_id"], "phone": "9806667788", "otp": otp},
            format="json",
        )
        access = verify.data["access"]
        old_refresh = verify.data["refresh"]

        # Rotate refresh token
        ref = self.client.post("/api/v1/auth/token/refresh/", {"refresh": old_refresh}, format="json")
        self.assertEqual(ref.status_code, 200)
        new_refresh = ref.data["refresh"]
        self.assertNotEqual(old_refresh, new_refresh)

        # Reusing rotated old refresh token fails
        reuse = self.client.post("/api/v1/auth/token/refresh/", {"refresh": old_refresh}, format="json")
        self.assertEqual(reuse.status_code, 401)

        # Logout revokes new refresh token
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {access}")
        out = self.client.post("/api/v1/auth/logout/", {"refresh": new_refresh}, format="json")
        self.assertEqual(out.status_code, 200)

        after_logout = self.client.post("/api/v1/auth/token/refresh/", {"refresh": new_refresh}, format="json")
        self.assertEqual(after_logout.status_code, 401)

    def test_me_profile_and_vendor_access_permissions(self):
        req = self.client.post("/api/v1/auth/otp/request/", {"phone": "9807778899"}, format="json")
        otp = _extract_last_otp("+9779807778899")
        verify = self.client.post(
            "/api/v1/auth/otp/verify/",
            {"challenge_id": req.data["challenge_id"], "phone": "9807778899", "otp": otp},
            format="json",
        )
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {verify.data['access']}")

        patch_res = self.client.patch("/api/v1/auth/me/", {"full_name": "Sita Shrestha"}, format="json")
        self.assertEqual(patch_res.status_code, 200)
        self.assertEqual(patch_res.data["full_name"], "Sita Shrestha")

        # Request vendor access -> PENDING, never auto-approved
        vreq = self.client.post(
            "/api/v1/auth/vendor/access/",
            {"business_name": "Sita Bakery", "category": "Food & Bakery", "locality": "Jhamsikhel", "district": "Lalitpur"},
            format="json",
        )
        self.assertEqual(vreq.status_code, 201)
        self.assertEqual(vreq.data["vendor_profile"]["approval_status"], "PENDING")

        user = User.objects.get(phone_e164="+9779807778899")
        other_user = User.objects.create_user(phone_e164="+9779809990001", phone_verified=True)
        vendor_profile = VendorProfile.objects.get(user=user)

        rf = APIRequestFactory()
        request = rf.get("/")
        request.user = user

        self.assertTrue(IsCustomerMember().has_permission(request, None))
        self.assertFalse(IsApprovedVendor().has_permission(request, None))
        self.assertFalse(IsAdminStaff().has_permission(request, None))
        self.assertTrue(IsVendorOwner().has_object_permission(request, None, vendor_profile))

        # Approve vendor -> now passes IsApprovedVendor
        vendor_profile.approval_status = VendorProfile.ApprovalStatus.APPROVED
        vendor_profile.save(update_fields=["approval_status"])
        AppMembership.objects.filter(user=user, app_code=AppMembership.AppCode.VENDOR).update(
            status=AppMembership.Status.ACTIVE
        )
        self.assertTrue(IsApprovedVendor().has_permission(request, None))

        # Other user cannot pass object-level ownership check
        other_req = rf.get("/")
        other_req.user = other_user
        self.assertFalse(IsVendorOwner().has_object_permission(other_req, None, vendor_profile))
