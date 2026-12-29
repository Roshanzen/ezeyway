from datetime import timedelta

from django.test import TestCase
from django.utils import timezone
from rest_framework.test import APIClient
from rest_framework_simplejwt.tokens import RefreshToken

from accounts.models import AppMembership, User, VendorProfile
from offers.models import Offer
from stores.models import Store


class VendorOfferTenantIsolationTests(TestCase):
    def setUp(self):
        # Vendor A: CarunchyBag
        self.user_carunchy = User.objects.create_user(phone_e164="+9779802000001", phone_verified=True, full_name="CarunchyBag Owner")
        AppMembership.objects.create(user=self.user_carunchy, app_code=AppMembership.AppCode.VENDOR, status=AppMembership.Status.ACTIVE)
        self.vendor_carunchy = VendorProfile.objects.create(
            user=self.user_carunchy,
            business_name="CarunchyBag",
            approval_status=VendorProfile.ApprovalStatus.APPROVED,
        )
        self.store_carunchy = Store.objects.create(
            vendor=self.vendor_carunchy,
            name="CarunchyBag",
            category="Fashion",
            latitude="27.678900",
            longitude="85.309500",
            locality="Jhamsikhel",
            district="Lalitpur",
            is_open=True,
        )
        self.offer_carunchy = Offer.objects.create(
            store=self.store_carunchy,
            title="Leather Tote Flash Deal",
            badge_label="20% OFF",
            qr_code="EZ-CB01",
            deal_price="1200.00",
            total_slots=10,
            expires_at=timezone.now() + timedelta(days=2),
        )

        # Vendor B: Himalayan Bakehouse
        self.user_himalayan = User.objects.create_user(phone_e164="+9779802000002", phone_verified=True, full_name="Himalayan Owner")
        AppMembership.objects.create(user=self.user_himalayan, app_code=AppMembership.AppCode.VENDOR, status=AppMembership.Status.ACTIVE)
        self.vendor_himalayan = VendorProfile.objects.create(
            user=self.user_himalayan,
            business_name="Himalayan Bakehouse",
            approval_status=VendorProfile.ApprovalStatus.APPROVED,
        )
        self.store_himalayan = Store.objects.create(
            vendor=self.vendor_himalayan,
            name="Himalayan Bakehouse",
            category="Food & Bakery",
            latitude="27.715400",
            longitude="85.312300",
            locality="Thamel",
            district="Kathmandu",
            is_open=True,
        )
        self.offer_himalayan = Offer.objects.create(
            store=self.store_himalayan,
            title="Morning Croissant Box",
            badge_label="30% OFF",
            qr_code="EZ-HB01",
            deal_price="350.00",
            total_slots=20,
            expires_at=timezone.now() + timedelta(days=2),
        )

        # Vendor C: Approved vendor with NO authorized store
        self.user_no_store = User.objects.create_user(phone_e164="+9779802000003", phone_verified=True)
        AppMembership.objects.create(user=self.user_no_store, app_code=AppMembership.AppCode.VENDOR, status=AppMembership.Status.ACTIVE)
        VendorProfile.objects.create(
            user=self.user_no_store,
            business_name="No Store Vendor",
            approval_status=VendorProfile.ApprovalStatus.APPROVED,
        )

        # Customer account
        self.customer = User.objects.create_user(phone_e164="+9779802000004", phone_verified=True)
        AppMembership.objects.create(user=self.customer, app_code=AppMembership.AppCode.CUSTOMER, status=AppMembership.Status.ACTIVE)

    def _auth(self, user: User) -> APIClient:
        c = APIClient()
        token = str(RefreshToken.for_user(user).access_token)
        c.credentials(HTTP_AUTHORIZATION=f"Bearer {token}")
        return c

    def test_1_and_2_vendor_lists_only_own_offers(self):
        res_a = self._auth(self.user_carunchy).get("/api/v1/vendor/offers/")
        self.assertEqual(res_a.status_code, 200)
        self.assertEqual(res_a.data["count"], 1)
        self.assertEqual(res_a.data["results"][0]["id"], str(self.offer_carunchy.id))
        self.assertEqual(res_a.data["results"][0]["store_id"], str(self.store_carunchy.id))

        res_b = self._auth(self.user_himalayan).get("/api/v1/vendor/offers/")
        self.assertEqual(res_b.status_code, 200)
        self.assertEqual(res_b.data["count"], 1)
        self.assertEqual(res_b.data["results"][0]["id"], str(self.offer_himalayan.id))

    def test_3_and_4_cannot_retrieve_update_or_delete_other_vendor_offer(self):
        client_a = self._auth(self.user_carunchy)
        self.assertEqual(client_a.get(f"/api/v1/vendor/offers/{self.offer_himalayan.id}/").status_code, 404)
        self.assertEqual(
            client_a.patch(
                f"/api/v1/vendor/offers/{self.offer_himalayan.id}/",
                {"title": "Hacked Title"},
                format="json",
            ).status_code,
            404,
        )
        self.assertEqual(client_a.delete(f"/api/v1/vendor/offers/{self.offer_himalayan.id}/").status_code, 404)
        self.assertTrue(Offer.objects.filter(id=self.offer_himalayan.id).exists())

    def test_5_create_auto_assigns_authenticated_vendor_store(self):
        client_a = self._auth(self.user_carunchy)
        res = client_a.post(
            "/api/v1/vendor/offers/",
            {
                "title": "Backpack Weekend Offer",
                "badge_label": "15% OFF",
                "qr_code": "EZ-CB02",
                "deal_price": "950.00",
                "total_slots": 12,
                "expires_at": (timezone.now() + timedelta(days=3)).isoformat(),
            },
            format="json",
        )
        self.assertEqual(res.status_code, 201)
        self.assertEqual(res.data["store_id"], str(self.store_carunchy.id))

    def test_6_forged_store_id_is_rejected_on_create_and_update(self):
        client_a = self._auth(self.user_carunchy)
        forged_create = client_a.post(
            "/api/v1/vendor/offers/",
            {
                "store_id": str(self.store_himalayan.id),
                "title": "Spoofed Offer",
                "badge_label": "50% OFF",
                "qr_code": "EZ-SPOOF1",
                "deal_price": "100.00",
                "total_slots": 5,
                "expires_at": (timezone.now() + timedelta(days=3)).isoformat(),
            },
            format="json",
        )
        self.assertEqual(forged_create.status_code, 403)
        self.assertFalse(Offer.objects.filter(qr_code="EZ-SPOOF1").exists())

        forged_update = client_a.patch(
            f"/api/v1/vendor/offers/{self.offer_carunchy.id}/",
            {"store_id": str(self.store_himalayan.id)},
            format="json",
        )
        self.assertEqual(forged_update.status_code, 403)
        self.offer_carunchy.refresh_from_db()
        self.assertEqual(self.offer_carunchy.store_id, self.store_carunchy.id)

    def test_7_vendor_without_store_cannot_create_and_gets_empty_list(self):
        client_c = self._auth(self.user_no_store)
        lst = client_c.get("/api/v1/vendor/offers/")
        self.assertEqual(lst.status_code, 200)
        self.assertEqual(lst.data["count"], 0)

        crt = client_c.post(
            "/api/v1/vendor/offers/",
            {
                "title": "Orphan Offer",
                "qr_code": "EZ-ORPH1",
                "deal_price": "200.00",
                "total_slots": 5,
                "expires_at": (timezone.now() + timedelta(days=1)).isoformat(),
            },
            format="json",
        )
        self.assertEqual(crt.status_code, 403)

    def test_8_and_9_unauthenticated_and_customer_cannot_access_vendor_endpoint(self):
        self.assertEqual(APIClient().get("/api/v1/vendor/offers/").status_code, 401)
        self.assertEqual(self._auth(self.customer).get("/api/v1/vendor/offers/").status_code, 403)

    def test_10_status_transition_works_for_owner(self):
        client_a = self._auth(self.user_carunchy)
        res = client_a.patch(
            f"/api/v1/vendor/offers/{self.offer_carunchy.id}/",
            {"status": Offer.Status.PAUSED},
            format="json",
        )
        self.assertEqual(res.status_code, 200)
        self.assertEqual(res.data["status"], Offer.Status.PAUSED)

    def test_public_offers_filters_active_validates_params_and_hides_qr_secret(self):
        # Create expired, future, paused, and inactive-store offers
        Offer.objects.create(
            store=self.store_himalayan,
            title="Expired Deal",
            qr_code="EZ-EXP1",
            deal_price="100.00",
            expires_at=timezone.now() - timedelta(minutes=5),
        )
        Offer.objects.create(
            store=self.store_himalayan,
            title="Future Deal",
            qr_code="EZ-FUT1",
            deal_price="100.00",
            starts_at=timezone.now() + timedelta(hours=2),
            expires_at=timezone.now() + timedelta(hours=5),
        )
        Offer.objects.create(
            store=self.store_himalayan,
            title="Paused Deal",
            qr_code="EZ-PAU1",
            deal_price="100.00",
            status=Offer.Status.PAUSED,
            expires_at=timezone.now() + timedelta(hours=5),
        )
        closed_store = Store.objects.create(
            vendor=self.vendor_himalayan,
            name="Closed Branch",
            latitude="27.715500",
            longitude="85.312400",
            is_open=False,
        )
        Offer.objects.create(
            store=closed_store,
            title="Closed Store Offer",
            qr_code="EZ-CLS1",
            deal_price="100.00",
            expires_at=timezone.now() + timedelta(hours=5),
        )
        outside_store = Store.objects.create(
            vendor=self.vendor_himalayan,
            name="Pokhara Branch",
            latitude="28.209600",
            longitude="83.985600",
            is_open=True,
        )
        Offer.objects.create(
            store=outside_store,
            title="Outside Valley Offer",
            qr_code="EZ-PKR1",
            deal_price="100.00",
            expires_at=timezone.now() + timedelta(hours=5),
        )

        pub = APIClient()
        # Only active valley offers returned; no qr_code secret leaked
        valley = pub.get("/api/v1/offers/")
        self.assertEqual(valley.status_code, 200)
        self.assertEqual(valley.data["count"], 2)
        for row in valley.data["results"]:
            self.assertNotIn("qr_code", row)
            self.assertIn("discount_label", row)
            self.assertIn("ends_at", row)

        # Invalid params rejected
        self.assertEqual(pub.get("/api/v1/offers/?lat=27.71").status_code, 400)
        self.assertEqual(pub.get("/api/v1/offers/?lat=999&lng=85.3").status_code, 400)
        self.assertEqual(pub.get("/api/v1/offers/?radius_km=-5").status_code, 400)

        # Nearest-first radius check around Thamel
        near = pub.get("/api/v1/offers/?lat=27.7154&lng=85.3123&radius_km=1")
        self.assertEqual(near.status_code, 200)
        self.assertEqual(near.data["count"], 1)
        self.assertEqual(near.data["results"][0]["store_name"], "Himalayan Bakehouse")
        self.assertEqual(near.data["results"][0]["distance_label"], "50 m")

    def test_image_upload_201_and_vendor_offer_creation(self):
        from django.core.files.uploadedfile import SimpleUploadedFile

        client = APIClient()
        client.force_authenticate(user=self.user_carunchy)
        img = SimpleUploadedFile("test.jpg", b"\xff\xd8\xff\xe0\x00\x10JFIF", content_type="image/jpeg")
        upload_res = client.post("/api/v1/uploads/", {"image": img}, format="multipart")
        self.assertEqual(upload_res.status_code, 201)
        self.assertIn("url", upload_res.data)
        self.assertIn("image_url", upload_res.data)
        self.assertIn("file_url", upload_res.data)

        offer_res = client.post(
            "/api/v1/vendor/offers/",
            {
                "title": "Uploaded Photo Offer",
                "badge_label": "20% OFF",
                "qr_code": "EZ-UP201",
                "deal_price": "240.00",
                "total_slots": 15,
                "expires_at": (timezone.now() + timedelta(hours=4)).isoformat(),
                "image_url": upload_res.data["url"],
            },
            format="json",
        )
        self.assertEqual(offer_res.status_code, 201)
        self.assertEqual(offer_res.data["image_url"], upload_res.data["url"])

    def test_end_to_end_offer_qr_claim_and_single_use_redeem(self):
        # 1. Vendor publishes an offer and receives unique EZ-<6> qr_code and remaining_stock
        client = APIClient()
        client.force_authenticate(user=self.user_carunchy)
        offer_res = client.post(
            "/api/v1/vendor/offers/",
            {
                "title": "Flash Academic Bundle",
                "badge_label": "30% OFF",
                "deal_price": "350.00",
                "total_slots": 5,
                "expires_at": (timezone.now() + timedelta(hours=4)).isoformat(),
            },
            format="json",
        )
        self.assertEqual(offer_res.status_code, 201)
        offer_id = offer_res.data["id"]
        self.assertTrue(offer_res.data["qr_code"].startswith("EZ-"))
        self.assertEqual(offer_res.data["remaining_stock"], 5)

        # 2. Customer claims the offer -> remaining_stock decrements by 1 and unique EZV- voucher is created
        customer = User.objects.create_user(phone_e164="+9779855099887", phone_verified=True, full_name="Sita Customer")
        AppMembership.objects.create(user=customer, app_code=AppMembership.AppCode.CUSTOMER, status=AppMembership.Status.ACTIVE)
        cust_client = APIClient()
        cust_client.force_authenticate(user=customer)
        claim_res = cust_client.post(f"/api/v1/offers/{offer_id}/claim/", {}, format="json")
        self.assertEqual(claim_res.status_code, 201)
        voucher_code = claim_res.data["qr_token"]
        self.assertTrue(voucher_code.startswith("EZV-"))

        offer_after = Offer.objects.get(id=offer_id)
        self.assertEqual(offer_after.remaining_slots, 4)

        # 3. Vendor redeems the voucher code once -> 200 REDEEMED; duplicate scan -> 400
        redeem_res = client.post("/api/v1/offers/redeem/", {"voucher_code": voucher_code}, format="json")
        self.assertEqual(redeem_res.status_code, 200)
        self.assertEqual(redeem_res.data["status"], "REDEEMED")

        dup_res = client.post("/api/v1/offers/redeem/", {"voucher_code": voucher_code}, format="json")
        self.assertEqual(dup_res.status_code, 400)
        self.assertEqual(dup_res.data["code"], "already_redeemed")
