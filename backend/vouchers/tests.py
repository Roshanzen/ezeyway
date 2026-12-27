from datetime import timedelta

from django.test import TestCase
from django.utils import timezone
from rest_framework.test import APIClient
from rest_framework_simplejwt.tokens import RefreshToken

from accounts.models import AppMembership, User, VendorProfile
from offers.models import Offer
from stores.models import Store


class MarketplaceFlowTests(TestCase):
    def setUp(self):
        self.customer = User.objects.create_user(phone_e164="+9779801000001", phone_verified=True, full_name="Maya")
        AppMembership.objects.create(user=self.customer, app_code=AppMembership.AppCode.CUSTOMER, status=AppMembership.Status.ACTIVE)

        self.vendor_user = User.objects.create_user(phone_e164="+9779801000002", phone_verified=True, full_name="Owner A")
        AppMembership.objects.create(user=self.vendor_user, app_code=AppMembership.AppCode.VENDOR, status=AppMembership.Status.ACTIVE)
        self.vendor = VendorProfile.objects.create(
            user=self.vendor_user,
            business_name="Himalayan Bakehouse",
            approval_status=VendorProfile.ApprovalStatus.APPROVED,
        )

        self.other_vendor_user = User.objects.create_user(phone_e164="+9779801000003", phone_verified=True)
        AppMembership.objects.create(user=self.other_vendor_user, app_code=AppMembership.AppCode.VENDOR, status=AppMembership.Status.ACTIVE)
        self.other_vendor = VendorProfile.objects.create(
            user=self.other_vendor_user,
            business_name="Other Store",
            approval_status=VendorProfile.ApprovalStatus.APPROVED,
        )

        self.store = Store.objects.create(
            vendor=self.vendor,
            name="Himalayan Bakehouse",
            category="Food & Bakery",
            latitude="27.715400",
            longitude="85.312300",
            locality="Thamel",
            district="Kathmandu",
            is_open=True,
        )
        self.offer = Offer.objects.create(
            store=self.store,
            title="Morning Croissant Box",
            badge_label="30% OFF",
            qr_code="EZ-901",
            original_price="500.00",
            deal_price="350.00",
            total_slots=2,
            expires_at=timezone.now() + timedelta(hours=2),
        )

    def _auth_client(self, user: User) -> APIClient:
        c = APIClient()
        token = str(RefreshToken.for_user(user).access_token)
        c.credentials(HTTP_AUTHORIZATION=f"Bearer {token}")
        return c

    def test_public_geo_radius_discovery(self):
        client = APIClient()
        near = client.get("/api/v1/offers/?lat=27.7172&lng=85.3240&radius_km=3")
        self.assertEqual(near.status_code, 200)
        self.assertEqual(near.data["count"], 1)
        self.assertIn("distance_label", near.data["results"][0])

        far = client.get("/api/v1/offers/?lat=28.2096&lng=83.9856&radius_km=3")
        self.assertEqual(far.status_code, 200)
        self.assertEqual(far.data["count"], 0)

    def test_atomic_store_location_update_and_ownership(self):
        owner_client = self._auth_client(self.vendor_user)
        upd = owner_client.patch(
            f"/api/v1/stores/vendor/{self.store.id}/location/",
            {
                "latitude": "27.678900",
                "longitude": "85.309500",
                "locality": "Jhamsikhel",
                "municipality": "Lalitpur",
                "district": "Lalitpur",
                "landmark": "Near Labim",
            },
            format="json",
        )
        self.assertEqual(upd.status_code, 200)
        self.assertEqual(upd.data["locality"], "Jhamsikhel")

        # Other vendor cannot update this store
        other_client = self._auth_client(self.other_vendor_user)
        blocked = other_client.patch(
            f"/api/v1/stores/vendor/{self.store.id}/location/",
            {"latitude": "27.700000", "longitude": "85.300000"},
            format="json",
        )
        self.assertEqual(blocked.status_code, 404)

    def test_claim_verify_single_use_and_locked_review(self):
        cust_client = self._auth_client(self.customer)
        vendor_client = self._auth_client(self.vendor_user)
        other_vendor_client = self._auth_client(self.other_vendor_user)

        # Customer claims offer
        claim = cust_client.post("/api/v1/vouchers/claim/", {"offer_id": str(self.offer.id)}, format="json")
        self.assertEqual(claim.status_code, 201)
        qr_token = claim.data["qr_token"]
        voucher_id = claim.data["id"]
        self.offer.refresh_from_db()
        self.assertEqual(self.offer.claimed_count, 1)

        # Duplicate claim rejected
        dup = cust_client.post("/api/v1/vouchers/claim/", {"offer_id": str(self.offer.id)}, format="json")
        self.assertEqual(dup.status_code, 400)

        # Review blocked BEFORE redemption
        early_rev = cust_client.post("/api/v1/reviews/", {"voucher": voucher_id, "rating": 5, "comment": "Great"}, format="json")
        self.assertEqual(early_rev.status_code, 400)

        # Other vendor cannot verify this voucher
        wrong_vendor = other_vendor_client.post("/api/v1/vouchers/verify/", {"qr_token": qr_token}, format="json")
        self.assertEqual(wrong_vendor.status_code, 403)

        # Real owner verifies voucher once
        verify = vendor_client.post("/api/v1/vouchers/verify/", {"qr_token": qr_token}, format="json")
        self.assertEqual(verify.status_code, 200)
        self.assertEqual(verify.data["status"], "REDEEMED")

        # Second scan rejected
        replay = vendor_client.post("/api/v1/vouchers/verify/", {"qr_token": qr_token}, format="json")
        self.assertEqual(replay.status_code, 400)

        # Review NOW succeeds after redemption
        rev = cust_client.post("/api/v1/reviews/", {"voucher": voucher_id, "rating": 5, "comment": "Fresh!"}, format="json")
        self.assertEqual(rev.status_code, 201)
        self.assertEqual(rev.data["rating"], 5)
