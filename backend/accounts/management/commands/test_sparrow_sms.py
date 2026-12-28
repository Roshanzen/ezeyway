import json
import secrets

from django.conf import settings
from django.core.management.base import BaseCommand, CommandError

from accounts.phone import normalize_nepal_phone_10
from accounts.sms import SMSDeliveryError, send_sparrow_otp


class Command(BaseCommand):
    help = "Verify Sparrow SMS configuration and optionally send a test OTP SMS to TEST_OTP_PHONE."

    def add_arguments(self, parser):
        parser.add_argument(
            "--send",
            action="store_true",
            help="Actually dispatch a billable test SMS via Sparrow SMS.",
        )
        parser.add_argument(
            "--phone",
            type=str,
            default="",
            help="Optional Nepal mobile number override (defaults to TEST_OTP_PHONE).",
        )

    def handle(self, *args, **options):
        raw_phone = (options.get("phone") or getattr(settings, "TEST_OTP_PHONE", "")).strip()
        if not raw_phone:
            raise CommandError("TEST_OTP_PHONE is not set and --phone was not provided.")

        try:
            phone_10 = normalize_nepal_phone_10(raw_phone)
        except ValueError as exc:
            raise CommandError(str(exc)) from exc

        api_url = (getattr(settings, "SPARROW_SMS_API_URL", "") or "").strip()
        sender_from = (getattr(settings, "SPARROW_SMS_FROM", "") or "").strip()
        token_configured = bool((getattr(settings, "SPARROW_SMS_TOKEN", "") or "").strip())

        self.stdout.write(f"SMS_PROVIDER={settings.SMS_PROVIDER}")
        self.stdout.write(f"SPARROW_SMS_API_URL={api_url or '(missing)'}")
        self.stdout.write(f"SPARROW_SMS_FROM={sender_from or '(missing)'}")
        self.stdout.write(f"SPARROW_SMS_TOKEN={'configured' if token_configured else 'missing'}")
        self.stdout.write(f"TARGET_PHONE_10={phone_10}")

        if not options["send"]:
            self.stdout.write(
                self.style.WARNING("Dry run complete. Pass --send to dispatch a real billable Sparrow SMS.")
            )
            return

        if not token_configured or not api_url or not sender_from:
            raise CommandError("Cannot send SMS: SPARROW_SMS_API_URL, SPARROW_SMS_TOKEN, or SPARROW_SMS_FROM is missing.")

        otp_code = f"{secrets.randbelow(10**6):06d}"
        try:
            result = send_sparrow_otp(phone=phone_10, otp_code=otp_code)
        except SMSDeliveryError as exc:
            raise CommandError(f"Sparrow SMS delivery failed: {exc}") from exc

        self.stdout.write(self.style.SUCCESS(f"HTTP Status: {result['http_status']}"))
        self.stdout.write(f"Response: {json.dumps(result['response'])}")
