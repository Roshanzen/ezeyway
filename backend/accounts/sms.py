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
import requests

from .phone import normalize_nepal_phone_10

logger = logging.getLogger(__name__)


class SMSDeliveryError(Exception):
    """Raised when SMS delivery fails after retries."""

    def __init__(self, message: str, gateway_error: dict | None = None):
        super().__init__(message)
        self.gateway_error = gateway_error
        self.debug_otp: str | None = None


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


def send_sparrow_sms(raw_phone: str, message: str) -> dict:
    """
    Send an SMS via Sparrow SMS v2 API with optional fallback sender identity.
    Returns a structured dict: {"ok": True/False, "code": ..., "sender": ..., "detail": ...}
    Never logs API tokens or OTP codes.
    """
    try:
        phone = normalize_nepal_phone_10(raw_phone)
    except ValueError:
        return {"ok": False, "code": "INVALID_PHONE", "detail": f"Invalid 10-digit Nepal number: {raw_phone}"}

    token = (getattr(settings, "SPARROW_SMS_TOKEN", "") or "").strip()
    primary_from = (getattr(settings, "SPARROW_SMS_FROM", "") or "34001").strip()
    fallback_from = (getattr(settings, "SPARROW_SMS_FALLBACK_FROM", "") or "Demo").strip()
    api_url = (getattr(settings, "SPARROW_SMS_API_URL", "") or "https://api.sparrowsms.com/v2/sms/").strip()

    if not token:
        logger.error("sparrow_sms_misconfigured missing_token=true")
        return {"ok": False, "code": "MISSING_TOKEN", "detail": "SPARROW_SMS_TOKEN is not configured"}

    senders_to_try = [primary_from] if (not fallback_from or primary_from == fallback_from) else [primary_from, fallback_from]
    last_error: dict = {"ok": False, "code": "UNKNOWN", "detail": "No response from Sparrow SMS"}

    for sender in senders_to_try:
        try:
            resp = requests.post(
                api_url,
                data={
                    "token": token,
                    "from": sender,
                    "to": phone,
                    "text": message,
                },
                timeout=10,
            )
            try:
                payload = resp.json()
            except ValueError:
                payload = {}
            if not isinstance(payload, dict):
                payload = {}

            resp_code = payload.get("response_code")
            if resp.status_code == 200 and str(resp_code) == "200":
                msg_id = str(payload.get("id") or payload.get("message_id") or f"sparrow-{uuid.uuid4().hex[:12]}")
                sanitized = {k: v for k, v in payload.items() if k.lower() != "token"}
                logger.info(
                    "sms_dispatched provider=sparrow sender=%s http_status=%s response_code=%s message_id=%s",
                    sender,
                    resp.status_code,
                    resp_code,
                    msg_id,
                )
                return {
                    "ok": True,
                    "provider": "sparrow",
                    "code": 200,
                    "http_status": resp.status_code,
                    "response_code": resp_code,
                    "sender": sender,
                    "message_id": msg_id,
                    "detail": payload.get("response", "Queued"),
                    "response": sanitized,
                }

            err_code = resp_code if resp_code is not None else resp.status_code
            err_text = payload.get("response") or payload.get("message") or resp.text or f"HTTP {resp.status_code}"
            logger.error("sparrow_sms_rejected sender=%s http_status=%s code=%s", sender, resp.status_code, err_code)
            last_error = {"ok": False, "code": err_code, "sender": sender, "detail": str(err_text)}

            # Stop retrying other senders on IP/Token/Credit errors
            if err_code in (1001, 1002, 1003, 1013) or str(err_code) in ("1001", "1002", "1003", "1013"):
                break
        except requests.RequestException as exc:
            logger.warning("sparrow_sms_request_failed sender=%s error_type=%s", sender, type(exc).__name__)
            last_error = {"ok": False, "code": "NETWORK_ERROR", "sender": sender, "detail": str(exc)}
            break

    return last_error


def send_sparrow_otp(phone: str, otp_code: str) -> dict:
    """
    Send a 6-digit EZEYWAY OTP SMS via Sparrow SMS.
    Raises SMSDeliveryError if the gateway rejects the request.
    """
    message = f"Your EZEYWAY verification code is {otp_code}. Valid for 5 minutes."
    result = send_sparrow_sms(raw_phone=phone, message=message)
    if not result.get("ok"):
        raise SMSDeliveryError(
            f"Sparrow SMS rejected request ({result.get('code')}): {result.get('detail')}",
            gateway_error=result,
        )
    return result


class SparrowSMSProvider(SMSProvider):
    """
    Sparrow SMS v2 provider adapter configured via:
      SPARROW_SMS_API_URL, SPARROW_SMS_TOKEN, SPARROW_SMS_FROM, SPARROW_SMS_FALLBACK_FROM
    """

    name = "sparrow"

    def send_otp(self, phone_e164: str, message: str) -> SMSResult:
        result = send_sparrow_sms(raw_phone=phone_e164, message=message)
        if not result.get("ok"):
            raise SMSDeliveryError(
                f"Sparrow SMS rejected request ({result.get('code')}): {result.get('detail')}",
                gateway_error=result,
            )
        return SMSResult(provider=self.name, message_id=result["message_id"])


def get_sms_provider() -> SMSProvider:
    if settings.SMS_PROVIDER == "sparrow":
        return SparrowSMSProvider()
    if settings.SMS_PROVIDER == "http":
        return HttpSMSProvider()
    return MockSMSProvider()
