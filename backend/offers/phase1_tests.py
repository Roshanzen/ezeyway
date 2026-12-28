from datetime import timedelta

from django.test import TestCase
from django.utils import timezone
from rest_framework.test import APIClient
from rest_framework_simplejwt.tokens import RefreshToken

from accounts.models import AppMembership, User, VendorProfile
from offers.models import BoostListing, Offer
from stores.models import FavoriteStore, Store
from vouchers.models import Voucher


class Phase1BackendTests(TestCase):
    def setUp(self):
        self.customer = User.objects.create_user(phone_e164="+9779803000001", phone_verified=True, full_name="Asha")
        AppMembership.objects.create(user=self.customer, app_code=AppMembership.AppCode.CUSTOMER, status=AppMembership.Status.ACTIVE)

        self.vendor_user = User.objects.create_user(phone_e164="+9779803000002", phone_verified=True)
        AppMembership.objects.create(user=self.vendor_user, app_code=AppMembership.AppCode.VENDOR, status=AppMembership.Status.ACTIVE)
        self.vendor = VendorProfile.objects.create(
            user=self.vendor_user,
            business_name="Thamel Bakery",
            approval_status=VendorProfile.ApprovalStatus.APPROVED,
        )
        self.store_near = Store.objects.create(
            vendor=self.vendor,
            name="Thamel Bakery",
            category="Food & Bakery",
            latitude="27.715400",
            longitude="85.312300",
            locality="Thamel",
            district="Kathmandu",
            is_open=True,
        )
        self.store_far = Store.objects.create(
            vendor=self.vendor,
            name="Pokhara Branch",
            category="Food & Bakery",
            latitude="28.209600",
            longitude="83.985600",
            locality="Lakeside",
            district="Kaski",
            is_open=True,
        )
        self.offer_near = Offer.objects.create(
            store=self.store_near,
            title="Croissant Box",
            badge_label="30% OFF",
            qr_code="EZ-P1A",
            deal_price="350.00",
            total_slots=10,
            expires_at=timezone.now() + timedelta(days=3),
        )
        self.offer_boosted = Offer.objects.create(
            store=self.store_near,
            title="Boosted Pastry Combo",
            badge_label="20% OFF",
            qr_code="EZ-P1B",
            deal_price="400.00",
            total_slots=10,
            expires_at=timezone.now() + timedelta(days=3),
        )
        self.offer_far_boosted = Offer.objects.create(
            store=self.store_far,
            title="Far Lakeside Deal",
            badge_label="50% OFF",
            qr_code="EZ-P1FAR",
            deal_price="250.00",
            total_slots=10,
            expires_at=timezone.now() + timedelta(days=3),
        )

    def _auth(self, user: User) -> APIClient:
        c = APIClient()
        c.credentials(HTTP_AUTHORIZATION=f"Bearer {RefreshToken.for_user(user).access_token}")
        return c

    def test_favorite_stores_add_list_remove_and_auth(self):
        self.assertEqual(APIClient().get("/api/v1/stores/favorites/").status_code, 401)
        client = self._auth(self.customer)
        add1 = client.post(f"/api/v1/stores/favorites/{self.store_near.id}/")
        self.assertEqual(add1.status_code, 201)
        # Idempotent second add
        add2 = client.post(f"/api/v1/stores/favorites/{self.store_near.id}/")
        self.assertEqual(add2.status_code, 200)
        self.assertEqual(FavoriteStore.objects.filter(user=self.customer).count(), 1)

        lst = client.get("/api/v1/stores/favorites/")
        self.assertEqual(lst.status_code, 200)
        self.assertEqual(lst.data["count"], 1)

        rem = client.delete(f"/api/v1/stores/favorites/{self.store_near.id}/")
        self.assertEqual(rem.status_code, 200)
        self.assertEqual(FavoriteStore.objects.filter(user=self.customer).count(), 0)

    def test_vendor_dashboard_conversion_and_privacy(self):
        vc = self._auth(self.vendor_user)
        # Zero claims -> 0.0% conversion (no divide-by-zero)
        empty_dash = vc.get("/api/v1/vendor/dashboard/?range=today")
        self.assertEqual(empty_dash.status_code, 200)
        self.assertEqual(empty_dash.data["conversion_percent"], 0.0)

        # Create 2 claims, 1 redeemed -> 50.0% conversion
        u2 = User.objects.create_user(phone_e164="+9779803000099", phone_verified=True)
        Voucher.objects.create(offer=self.offer_near, customer=self.customer, status=Voucher.Status.REDEEMED, expires_at=self.offer_near.expires_at, redeemed_at=timezone.now())
        Voucher.objects.create(offer=self.offer_near, customer=u2, status=Voucher.Status.ACTIVE, expires_at=self.offer_near.expires_at)

        dash = vc.get("/api/v1/vendor/dashboard/?range=7d")
        self.assertEqual(dash.status_code, 200)
        self.assertEqual(dash.data["vouchers_claimed"], 2)
        self.assertEqual(dash.data["customers_visited"], 1)
        self.assertEqual(dash.data["conversion_percent"], 50.0)
        # Ensure no customer PII in recent activity
        for act in dash.data["recent_activity"]:
            self.assertNotIn("phone", act)
            self.assertNotIn("email", act)
            self.assertNotIn("customer", act)

    def test_boost_pending_payment_distance_relevance_and_auto_expiry(self):
        vc = self._auth(self.vendor_user)
        # Invalid duration rejected
        bad = vc.post("/api/v1/vendor/boosts/", {"offer": str(self.offer_boosted.id), "duration_days": 5}, format="json")
        self.assertEqual(bad.status_code, 400)

        # Valid boost starts in PENDING_PAYMENT (never fake paid)
        created = vc.post("/api/v1/vendor/boosts/", {"offer": str(self.offer_boosted.id), "duration_days": 3}, format="json")
        self.assertEqual(created.status_code, 201)
        self.assertEqual(created.data["status"], BoostListing.Status.PENDING_PAYMENT)
        self.assertEqual(created.data["price_npr"], 499)

        # Admin activates both near and far boosts
        BoostListing.objects.filter(id=created.data["id"]).update(
            status=BoostListing.Status.ACTIVE,
            starts_at=timezone.now() - timedelta(minutes=5),
            expires_at=timezone.now() + timedelta(days=3),
        )
        BoostListing.objects.create(
            offer=self.offer_far_boosted,
            store=self.store_far,
            duration_days=7,
            price_npr=999,
            status=BoostListing.Status.ACTIVE,
            starts_at=timezone.now() - timedelta(minutes=5),
            expires_at=timezone.now() + timedelta(days=7),
        )

        # Nearby query at 3 km returns boosted near offer FIRST, and excludes 50+ km far boosted offer!
        pub = APIClient().get("/api/v1/offers/?lat=27.7154&lng=85.3123&radius_km=3")
        self.assertEqual(pub.status_code, 200)
        self.assertEqual(pub.data["count"], 2)
        self.assertEqual(pub.data["results"][0]["id"], str(self.offer_boosted.id))
        self.assertTrue(pub.data["results"][0]["is_boosted"])

        # Expired boost auto-updates to EXPIRED when vendor lists boosts
        BoostListing.objects.filter(id=created.data["id"]).update(expires_at=timezone.now() - timedelta(seconds=10))
        lst = vc.get("/api/v1/vendor/boosts/")
        self.assertEqual(lst.status_code, 200)
        boost_row = next(r for r in lst.data["results"] if r["id"] == created.data["id"])
        self.assertEqual(boost_row["status"], BoostListing.Status.EXPIRED)
