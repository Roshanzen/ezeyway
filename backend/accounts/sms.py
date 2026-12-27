from __future__ import annotations

import json
import logging
import time
import uuid
from abc import ABC, abstractmethod
from dataclasses import dataclass
from urllib.error import HTTPError, URLError
from urllib.request import Request, urlopen

from django.conf import settings

logger = logging.getLogger(__name__)


class SMSDeliveryError(Exception):
    """Raised when SMS delivery fails after retries."""


@dataclass(frozen=True)
class SMSResult:
    provider: str
    message_id: str


class SMSProvider(ABC):
    name: str

    @abstractmethod
    def send_otp(self, phone_e164: str, message: str) -> SMSResult:
        raise NotImplementedError


class MockSMSProvider(SMSProvider):
    """
    Development-only SMS provider.
    Never exposes OTP codes in API responses or logs; tests may inspect
    `last_sent` in-process only.
    """

    name = "mock"
    last_sent: dict[str, str] = {}

    def send_otp(self, phone_e164: str, message: str) -> SMSResult:
        if not settings.DEBUG and settings.SMS_PROVIDER != "mock":
            raise SMSDeliveryError("Mock SMS provider is disabled.")
        msg_id = f"mock-{uuid.uuid4().hex[:12]}"
        # Stored in-memory strictly for local dev/test harnesses; never logged.
        MockSMSProvider.last_sent[phone_e164] = message
        logger.info("mock_sms_dispatched provider=mock message_id=%s", msg_id)
        return SMSResult(provider=self.name, message_id=msg_id)


class HttpSMSProvider(SMSProvider):
    """
    Provider-independent HTTP SMS adapter configured via:
      SMS_API_URL, SMS_API_KEY, SMS_SENDER_ID, SMS_TIMEOUT_SECONDS, SMS_MAX_RETRIES
    """

    name = "http"

    def send_otp(self, phone_e164: str, message: str) -> SMSResult:
        if not settings.SMS_API_URL or not settings.SMS_API_KEY:
            raise SMSDeliveryError("SMS provider credentials are not configured.")

        payload = json.dumps(
            {
                "to": phone_e164,
                "from": settings.SMS_SENDER_ID,
                "message": message,
            }
        ).encode("utf-8")

        headers = {
            "Content-Type": "application/json",
            "Authorization": f"Bearer {settings.SMS_API_KEY}",
        }

        retries = max(0, settings.SMS_MAX_RETRIES)
        last_err: Exception | None = None

        for attempt in range(retries + 1):
            try:
                req = Request(settings.SMS_API_URL, data=payload, headers=headers, method="POST")
                with urlopen(req, timeout=settings.SMS_TIMEOUT_SECONDS) as resp:
                    if 200 <= resp.status < 300:
                        raw = resp.read().decode("utf-8", errors="replace")
                        msg_id = f"http-{uuid.uuid4().hex[:12]}"
                        try:
                            data = json.loads(raw)
                            msg_id = str(data.get("message_id") or data.get("id") or msg_id)
                        except json.JSONDecodeError:
                            pass
                        logger.info("sms_dispatched provider=http message_id=%s", msg_id)
                        return SMSResult(provider=self.name, message_id=msg_id)
                    last_err = SMSDeliveryError(f"SMS gateway HTTP {resp.status}")
            except (HTTPError, URLError, TimeoutError) as exc:
                last_err = exc
                logger.warning("sms_attempt_failed attempt=%d error_type=%s", attempt + 1, type(exc).__name__)
                if attempt < retries:
                    time.sleep(0.25 * (attempt + 1))

        raise SMSDeliveryError("Failed to deliver SMS verification code.") from last_err


def get_sms_provider() -> SMSProvider:
    if settings.SMS_PROVIDER == "http":
        return HttpSMSProvider()
    return MockSMSProvider()
