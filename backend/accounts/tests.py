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
    OTP_TEST_BYPASS=False,
    ALLOW_DEV_OTP_BYPASS=False,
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

    @override_settings(DEBUG=False)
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


@override_settings(
    OTP_EXPIRY_SECONDS=300,
    OTP_RESEND_SECONDS=60,
    OTP_MAX_ATTEMPTS=5,
    OTP_RATE_PHONE_PER_HOUR=5,
    OTP_RATE_IP_PER_HOUR=20,
    OTP_RATE_DEVICE_PER_HOUR=10,
    SMS_PROVIDER="mock",
)
class SparrowSMSAuthTests(TestCase):
    def setUp(self):
        cache.clear()
        MockSMSProvider.last_sent.clear()
        self.client = APIClient()

    def test_nepal_phone_normalization_10_and_e164(self):
        from .phone import normalize_nepal_phone, normalize_nepal_phone_10

        for raw in ("9855019823", "+9779855019823", "9779855019823", "09855019823", "+977 985-501-9823"):
            self.assertEqual(normalize_nepal_phone_10(raw), "9855019823")
            self.assertEqual(normalize_nepal_phone(raw), "+9779855019823")

        for invalid in ("1234567890", "+919855019823", "9555019823", "98550198", ""):
            with self.assertRaises(ValueError):
                normalize_nepal_phone_10(invalid)
            with self.assertRaises(ValueError):
                normalize_nepal_phone(invalid)

    @override_settings(
        SMS_PROVIDER="sparrow",
        SPARROW_SMS_API_URL="https://api.sparrowsms.com/v2/sms/",
        SPARROW_SMS_TOKEN="test-sparrow-token",
        SPARROW_SMS_FROM="34001",
    )
    @patch("accounts.sms.requests.post")
    def test_send_sparrow_otp_success(self, mock_post):
        from .sms import send_sparrow_otp

        mock_resp = mock_post.return_value
        mock_resp.status_code = 200
        mock_resp.json.return_value = {"response_code": 200, "response": "1 messages has been queued for delivery"}

        result = send_sparrow_otp("+9779855019823", "123456")

        self.assertEqual(result["provider"], "sparrow")
        self.assertEqual(result["http_status"], 200)
        self.assertEqual(result["response_code"], 200)
        self.assertNotIn("token", result["response"])

        mock_post.assert_called_once()
        _, kwargs = mock_post.call_args
        self.assertEqual(kwargs["timeout"], 10)
        self.assertEqual(kwargs["data"]["to"], "9855019823")
        self.assertEqual(kwargs["data"]["from"], "34001")
        self.assertEqual(kwargs["data"]["text"], "Your EZEYWAY verification code is 123456. Valid for 5 minutes.")

    @override_settings(
        SMS_PROVIDER="sparrow",
        SPARROW_SMS_API_URL="https://api.sparrowsms.com/v2/sms/",
        SPARROW_SMS_TOKEN="test-sparrow-token",
        SPARROW_SMS_FROM="34001",
    )
    @patch("accounts.sms.requests.post")
    def test_send_sparrow_otp_rejects_http_200_with_error_response_code(self, mock_post):
        from .sms import send_sparrow_otp

        mock_resp = mock_post.return_value
        mock_resp.status_code = 200
        mock_resp.json.return_value = {"response_code": 1002, "response": "Invalid token"}

        with self.assertRaises(SMSDeliveryError):
            send_sparrow_otp("9855019823", "123456")

    @override_settings(
        SMS_PROVIDER="sparrow",
        SPARROW_SMS_API_URL="https://api.sparrowsms.com/v2/sms/",
        SPARROW_SMS_TOKEN="test-sparrow-token",
        SPARROW_SMS_FROM="34001",
    )
    @patch("accounts.sms.requests.post")
    def test_send_sparrow_otp_timeout_raises_delivery_error(self, mock_post):
        import requests as req_lib
        from .sms import send_sparrow_otp

        mock_post.side_effect = req_lib.Timeout("Timed out")
        with self.assertRaises(SMSDeliveryError):
            send_sparrow_otp("9855019823", "123456")

    @override_settings(
        SMS_PROVIDER="sparrow",
        SPARROW_SMS_API_URL="https://api.sparrowsms.com/v2/sms/",
        SPARROW_SMS_TOKEN="",
        SPARROW_SMS_FROM="34001",
    )
    def test_send_sparrow_otp_missing_token_raises_delivery_error(self):
        from .sms import send_sparrow_otp

        with self.assertRaises(SMSDeliveryError):
            send_sparrow_otp("9855019823", "123456")

    def test_verify_without_challenge_id_and_vendor_context_not_auto_approved(self):
        req = self.client.post(
            "/api/v1/auth/otp/request/",
            {"phone": "9855019823", "app_context": "vendor"},
            format="json",
        )
        self.assertEqual(req.status_code, 200)
        otp = _extract_last_otp("+9779855019823")

        verify = self.client.post(
            "/api/v1/auth/otp/verify/",
            {"phone": "09855019823", "otp": otp, "app_context": "vendor"},
            format="json",
        )
        self.assertEqual(verify.status_code, 200)
        self.assertIn("access", verify.data)
        self.assertIn("refresh", verify.data)
        self.assertEqual(verify.data["app_context"], "vendor")
        apps = {item["app_code"]: item["status"] for item in verify.data["apps"]}
        self.assertEqual(apps.get("CUSTOMER"), "ACTIVE")
        self.assertEqual(apps.get("VENDOR"), "PENDING")
        self.assertIsNone(verify.data["vendor_profile"])


@override_settings(
    OTP_EXPIRY_SECONDS=300,
    OTP_RESEND_SECONDS=0,
    OTP_MAX_ATTEMPTS=5,
    OTP_RATE_PHONE_PER_HOUR=20,
    OTP_RATE_IP_PER_HOUR=50,
    OTP_RATE_DEVICE_PER_HOUR=50,
    SMS_PROVIDER="mock",
)
class SharedIdentityAndAccountCreationTests(TestCase):
    def setUp(self):
        cache.clear()
        MockSMSProvider.last_sent.clear()
        self.client = APIClient()

    def _otp_login(self, phone: str, app_context: str = "customer"):
        req = self.client.post(
            "/api/v1/auth/otp/request/",
            {"phone": phone, "app_context": app_context},
            format="json",
        )
        self.assertEqual(req.status_code, 200)
        e164 = normalize_nepal_phone(phone)
        otp = _extract_last_otp(e164)
        return self.client.post(
            "/api/v1/auth/otp/verify/",
            {"challenge_id": req.data["challenge_id"], "phone": phone, "otp": otp, "app_context": app_context},
            format="json",
        )

    def test_customer_and_vendor_share_single_user_identity_with_stable_ids(self):
        from stores.models import Store

        # 1. New customer OTP verification creates real User & Customer membership
        cust_res = self._otp_login("9801122334", app_context="customer")
        self.assertEqual(cust_res.status_code, 200)
        self.assertTrue(cust_res.data["is_new_user"])
        self.assertIsNotNone(cust_res.data["user_id"])
        self.assertIsNotNone(cust_res.data["customer_id"])
        self.assertIsNone(cust_res.data["vendor_id"])
        self.assertIsNone(cust_res.data["store_id"])
        self.assertEqual(cust_res.data["phone"], "+9779801122334")
        self.assertEqual(User.objects.filter(phone_e164="+9779801122334").count(), 1)

        user_id = cust_res.data["user_id"]
        customer_id = cust_res.data["customer_id"]

        # 2. Returned JWT authenticates against /api/v1/auth/me/
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {cust_res.data['access']}")
        me_res = self.client.get("/api/v1/auth/me/")
        self.assertEqual(me_res.status_code, 200)
        self.assertEqual(me_res.data["user_id"], user_id)
        self.assertEqual(me_res.data["customer_id"], customer_id)
        self.assertIsNone(me_res.data["vendor_id"])

        # 3. Second customer login does not create duplicate user and preserves IDs
        self.client.credentials()
        cust_res2 = self._otp_login("+9779801122334", app_context="customer")
        self.assertEqual(cust_res2.status_code, 200)
        self.assertFalse(cust_res2.data["is_new_user"])
        self.assertEqual(cust_res2.data["user_id"], user_id)
        self.assertEqual(cust_res2.data["customer_id"], customer_id)
        self.assertEqual(User.objects.filter(phone_e164="+9779801122334").count(), 1)

        # 4. Same phone logs into Vendor App -> same User, adds PENDING VENDOR membership
        vend_res = self._otp_login("09801122334", app_context="vendor")
        self.assertEqual(vend_res.status_code, 200)
        self.assertEqual(vend_res.data["user_id"], user_id)
        self.assertEqual(vend_res.data["customer_id"], customer_id)
        self.assertEqual(vend_res.data["vendor_status"], "PENDING")
        self.assertIsNone(vend_res.data["vendor_id"])
        self.assertEqual(User.objects.filter(phone_e164="+9779801122334").count(), 1)

        # 5. Apply for vendor access -> creates one VendorProfile (PENDING)
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {vend_res.data['access']}")
        apply_res = self.client.post(
            "/api/v1/auth/vendor/access/",
            {"business_name": "Patan Roast", "category": "Tea & Coffee", "locality": "Jhamsikhel", "district": "Lalitpur"},
            format="json",
        )
        self.assertEqual(apply_res.status_code, 201)
        vendor_id = apply_res.data["vendor_id"]
        self.assertIsNotNone(vendor_id)
        self.assertEqual(apply_res.data["vendor_status"], "PENDING")

        # Duplicate application does not create a second VendorProfile
        apply_res2 = self.client.post(
            "/api/v1/auth/vendor/access/",
            {"business_name": "Second Attempt"},
            format="json",
        )
        self.assertEqual(apply_res2.status_code, 200)
        self.assertEqual(apply_res2.data["vendor_id"], vendor_id)
        self.assertEqual(VendorProfile.objects.filter(user_id=user_id).count(), 1)

        # 6. Admin approves vendor + store exists -> login returns stable vendor_id, store_id, APPROVED
        vp = VendorProfile.objects.get(id=vendor_id)
        vp.approval_status = VendorProfile.ApprovalStatus.APPROVED
        vp.save(update_fields=["approval_status"])
        AppMembership.objects.filter(user_id=user_id, app_code=AppMembership.AppCode.VENDOR).update(
            status=AppMembership.Status.ACTIVE
        )
        store = Store.objects.create(vendor=vp, name="Patan Roast", locality="Jhamsikhel", district="Lalitpur")

        self.client.credentials()
        vend_res2 = self._otp_login("9801122334", app_context="vendor")
        self.assertEqual(vend_res2.status_code, 200)
        self.assertEqual(vend_res2.data["user_id"], user_id)
        self.assertEqual(vend_res2.data["customer_id"], customer_id)
        self.assertEqual(vend_res2.data["vendor_id"], vendor_id)
        self.assertEqual(vend_res2.data["store_id"], str(store.id))
        self.assertEqual(vend_res2.data["vendor_status"], "APPROVED")

    @override_settings(
        SMS_PROVIDER="sparrow",
        SPARROW_SMS_API_URL="https://api.sparrowsms.com/v2/sms/",
        SPARROW_SMS_TOKEN="test-token",
        SPARROW_SMS_FROM="34001",
        SPARROW_SMS_FALLBACK_FROM="Demo",
    )
    @patch("accounts.sms.requests.post")
    def test_sparrow_fallback_sender_and_stop_on_auth_errors(self, mock_post):
        from .sms import send_sparrow_sms

        # Primary sender 34001 rejected with 1007 (invalid sender), fallback "Demo" succeeds
        r1 = mock_post.return_value
        r1_first = type("Resp", (), {"status_code": 200, "json": lambda self: {"response_code": 1007, "response": "Invalid from"}, "text": ""})()
        r1_second = type("Resp", (), {"status_code": 200, "json": lambda self: {"response_code": 200, "response": "1 messages has been queued"}, "text": ""})()
        mock_post.side_effect = [r1_first, r1_second]

        ok_res = send_sparrow_sms("9807778303", "Your EZEYWAY verification code is 123456. Valid for 5 minutes.")
        self.assertTrue(ok_res["ok"])
        self.assertEqual(ok_res["sender"], "Demo")
        self.assertEqual(mock_post.call_count, 2)

        # Error 1002 (Invalid Token) must stop immediately without retrying fallback sender
        mock_post.reset_mock()
        mock_post.side_effect = [
            type("Resp", (), {"status_code": 200, "json": lambda self: {"response_code": 1002, "response": "Invalid token"}, "text": ""})()
        ]
        err_res = send_sparrow_sms("9855019823", "Test")
        self.assertFalse(err_res["ok"])
        self.assertEqual(err_res["code"], 1002)
        self.assertEqual(mock_post.call_count, 1)

    @override_settings(
        DEBUG=True,
        OTP_TEST_BYPASS=False,
        ALLOW_DEV_OTP_BYPASS=False,
        SMS_PROVIDER="sparrow",
        SPARROW_SMS_API_URL="https://api.sparrowsms.com/v2/sms/",
        SPARROW_SMS_TOKEN="bad-token",
        SPARROW_SMS_FROM="34001",
        SPARROW_SMS_FALLBACK_FROM="Demo",
    )
    @patch("accounts.sms.requests.post")
    def test_otp_request_debug_true_returns_502_with_diagnostics(self, mock_post):
        mock_post.return_value = type(
            "Resp",
            (),
            {"status_code": 200, "json": lambda self: {"response_code": 1002, "response": "Invalid token"}, "text": ""},
        )()
        res = self.client.post("/api/v1/auth/otp/request/", {"phone": "9807778303"}, format="json")
        self.assertEqual(res.status_code, 502)
        self.assertEqual(res.data["code"], "sms_delivery_failed")
        self.assertIn("debug_otp", res.data)
        self.assertEqual(res.data["gateway_error"]["code"], 1002)

    @override_settings(
        DEBUG=True,
        ALLOW_DEV_OTP_BYPASS=True,
        DEV_OTP_TEST_PHONES=frozenset({"9807778303", "9855019823"}),
        DEV_OTP_STATIC_CODE="123456",
        SMS_PROVIDER="sparrow",
        SPARROW_SMS_API_URL="https://api.sparrowsms.com/v2/sms/",
        SPARROW_SMS_TOKEN="test-token",
        SPARROW_SMS_FROM="34001",
    )
    @patch("accounts.sms.requests.post")
    def test_dev_otp_bypass_request_and_verify_with_existing_user_and_jwt(self, mock_post):
        mock_post.return_value = type(
            "Resp",
            (),
            {"status_code": 200, "json": lambda self: {"response_code": 1001, "response": "Invalid IP Address"}, "text": ""},
        )()
        existing = User.objects.create_user(phone_e164="9807778303", phone_verified=True)

        req = self.client.post("/api/v1/auth/otp/request/", {"phone": "+977 9807778303", "app_context": "vendor"}, format="json")
        self.assertEqual(req.status_code, 200)
        self.assertTrue(req.data["ok"])
        self.assertTrue(req.data["dev_bypass"])
        self.assertIn("challenge_id", req.data)

        verify = self.client.post(
            "/api/v1/auth/otp/verify/",
            {"challenge_id": req.data["challenge_id"], "phone": "9807778303", "otp": "123456", "app_context": "vendor"},
            format="json",
        )
        self.assertEqual(verify.status_code, 200)
        self.assertEqual(verify.data["user_id"], str(existing.id))
        self.assertIn("access", verify.data)

        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {verify.data['access']}")
        me = self.client.get("/api/v1/auth/me/")
        self.assertEqual(me.status_code, 200)
        self.assertEqual(me.data["user_id"], str(existing.id))

    @override_settings(
        DEBUG=False,
        ALLOW_DEV_OTP_BYPASS=True,
        OTP_TEST_BYPASS=True,
        DEV_OTP_TEST_PHONES=frozenset({"9807778303"}),
        DEV_OTP_STATIC_CODE="123456",
    )
    def test_dev_otp_bypass_never_active_when_debug_false(self):
        from .views import _is_dev_otp_bypass_active

        self.assertFalse(_is_dev_otp_bypass_active("9807778303"))
        res = self.client.post("/api/v1/auth/otp/verify/", {"phone": "9807778303", "otp": "123456"}, format="json")
        self.assertEqual(res.status_code, 400)

    @override_settings(
        DEBUG=False,
        OTP_RESEND_SECONDS=0,
        OTP_RATE_PHONE_PER_HOUR=2,
        OTP_RATE_WINDOW_SECONDS=900,
    )
    @patch("accounts.otp_service.get_sms_provider")
    def test_failed_sms_does_not_consume_quota_and_429_returns_retry_after_seconds(self, mock_get_provider):
        mock_provider = mock_get_provider.return_value
        mock_provider.name = "sparrow"
        mock_provider.send_otp.side_effect = SMSDeliveryError("Gateway rejected")

        # 3 failed SMS attempts must NOT exhaust the 2-request quota
        for _ in range(3):
            r = self.client.post("/api/v1/auth/otp/request/", {"phone": "9802223344"}, format="json")
            self.assertEqual(r.status_code, 503)

        # Now SMS succeeds twice (quota = 2), then 3rd succeeds? No, 3rd returns 429 with retry_after_seconds
        mock_provider.send_otp.side_effect = None
        mock_provider.send_otp.return_value = type("SMSResult", (), {"provider": "sparrow", "message_id": "ok-1"})()
        self.assertEqual(self.client.post("/api/v1/auth/otp/request/", {"phone": "9802223344"}, format="json").status_code, 200)
        self.assertEqual(self.client.post("/api/v1/auth/otp/request/", {"phone": "9802223344"}, format="json").status_code, 200)

        throttled = self.client.post("/api/v1/auth/otp/request/", {"phone": "9802223344"}, format="json")
        self.assertEqual(throttled.status_code, 429)
        self.assertIn("retry_after_seconds", throttled.data)
        self.assertGreater(throttled.data["retry_after_seconds"], 0)
        self.assertLessEqual(throttled.data["retry_after_seconds"], 900)
