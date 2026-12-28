import json
import secrets

from django.core.management.base import BaseCommand

from accounts.sms import send_sparrow_sms


class Command(BaseCommand):
    help = "Send a test Sparrow SMS OTP and print the exact gateway response JSON."

    def add_arguments(self, parser):
        parser.add_argument(
            "--to",
            type=str,
            default="9807778303",
            help="10-digit Nepali mobile number (default: 9807778303).",
        )

    def handle(self, *args, **options):
        to_phone = options["to"]
        otp_code = f"{secrets.randbelow(10**6):06d}"
        message = f"Your EZEYWAY verification code is {otp_code}. Valid for 5 minutes."
        result = send_sparrow_sms(to_phone, message)
        self.stdout.write(json.dumps(result, indent=2))
