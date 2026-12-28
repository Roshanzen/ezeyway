from __future__ import annotations

import hashlib
import hmac
import secrets
from datetime import timedelta

from django.conf import settings
from django.core.cache import cache
from django.db import transaction
from django.utils import timezone

from .models import AuditLog, OTPChallenge
from .sms import SMSDeliveryError, get_sms_provider


class OTPThrottleError(Exception):
    def __init__(self, message: str, retry_after: int = 60):
        super().__init__(message)
        self.retry_after = retry_after


class OTPVerificationError(Exception):
    def __init__(self, message: str, code: str = "invalid_otp"):
        super().__init__(message)
        self.code = code


def generate_otp_code(length: int = 6) -> str:
    upper = 10**length
    return f"{secrets.randbelow(upper):0{length}d}"


def compute_otp_digest(challenge_id: str, phone_e164: str, otp_code: str) -> str:
    secret = settings.OTP_SECRET.encode("utf-8")
    msg = f"{challenge_id}:{phone_e164}:{otp_code}".encode("utf-8")
    return hmac.new(secret, msg, hashlib.sha256).hexdigest()


def _remaining_window_seconds(key: str, default_window: int) -> int:
    exp_ts = cache.get(f"{key}:exp")
    if exp_ts is not None:
        return max(1, int(exp_ts - timezone.now().timestamp()))
    return default_window


def _check_counter_under_limit(key: str, window_seconds: int, limit: int) -> tuple[bool, int]:
    current = cache.get(key) or 0
    if current >= limit:
        return False, _remaining_window_seconds(key, window_seconds)
    return True, 0


def _record_counter_hit(key: str, window_seconds: int) -> None:
    if cache.add(key, 1, timeout=window_seconds):
        cache.set(f"{key}:exp", timezone.now().timestamp() + window_seconds, timeout=window_seconds)
        return
    try:
        cache.incr(key)
    except ValueError:
        cache.set(key, 1, timeout=window_seconds)
        cache.set(f"{key}:exp", timezone.now().timestamp() + window_seconds, timeout=window_seconds)


def _rate_limit_keys(phone_e164: str, ip_address: str | None, device_id: str) -> list[tuple[str, int, str]]:
    window = getattr(settings, "OTP_RATE_WINDOW_SECONDS", 900)
    phone_hash = hashlib.sha256(phone_e164.encode("utf-8")).hexdigest()[:16]
    entries = [
        (f"otp:rl:phone:{phone_hash}", settings.OTP_RATE_PHONE_PER_HOUR, "Too many OTP requests for this phone number."),
    ]
    if ip_address:
        ip_hash = hashlib.sha256(ip_address.encode("utf-8")).hexdigest()[:16]
        entries.append((f"otp:rl:ip:{ip_hash}", settings.OTP_RATE_IP_PER_HOUR, "Too many OTP requests from this network."))
    if device_id:
        dev_hash = hashlib.sha256(device_id.encode("utf-8")).hexdigest()[:16]
        entries.append((f"otp:rl:dev:{dev_hash}", settings.OTP_RATE_DEVICE_PER_HOUR, "Too many OTP requests from this device."))
    return [(k, lim, msg) for k, lim, msg in entries]


def check_otp_rate_limits(phone_e164: str, ip_address: str | None, device_id: str) -> None:
    window = getattr(settings, "OTP_RATE_WINDOW_SECONDS", 900)
    for key, limit, msg in _rate_limit_keys(phone_e164, ip_address, device_id):
        allowed, retry_after = _check_counter_under_limit(key, window, limit)
        if not allowed:
            raise OTPThrottleError(f"{msg} Please wait {retry_after} seconds.", retry_after=retry_after)


def record_otp_rate_limit_hits(phone_e164: str, ip_address: str | None, device_id: str) -> None:
    window = getattr(settings, "OTP_RATE_WINDOW_SECONDS", 900)
    for key, _, _ in _rate_limit_keys(phone_e164, ip_address, device_id):
        _record_counter_hit(key, window)


def request_otp_challenge(
    phone_e164: str,
    purpose: str = OTPChallenge.Purpose.AUTH,
    ip_address: str | None = None,
    device_id: str = "",
) -> OTPChallenge:
    now = timezone.now()
    cooldown = settings.OTP_RESEND_SECONDS

    latest = (
        OTPChallenge.objects.filter(phone_e164=phone_e164, purpose=purpose)
        .order_by("-created_at")
        .first()
    )
    if latest:
        elapsed = (now - latest.created_at).total_seconds()
        if elapsed < cooldown:
            retry_after = max(1, int(cooldown - elapsed))
            raise OTPThrottleError(
                f"Please wait {retry_after} seconds before requesting a new code.",
                retry_after=retry_after,
            )

    check_otp_rate_limits(phone_e164, ip_address, device_id)

    otp_code = generate_otp_code(6)

    with transaction.atomic():
        # Invalidate all prior unconsumed challenges for this phone + purpose
        OTPChallenge.objects.filter(
            phone_e164=phone_e164,
            purpose=purpose,
            consumed_at__isnull=True,
            invalidated_at__isnull=True,
        ).update(invalidated_at=now)

        challenge = OTPChallenge.objects.create(
            phone_e164=phone_e164,
            purpose=purpose,
            otp_hmac_digest="",
            expires_at=now + timedelta(seconds=settings.OTP_EXPIRY_SECONDS),
            max_attempts=settings.OTP_MAX_ATTEMPTS,
            request_ip=ip_address,
            device_id=device_id[:128],
        )
        challenge.otp_hmac_digest = compute_otp_digest(str(challenge.id), phone_e164, otp_code)
        challenge.save(update_fields=["otp_hmac_digest"])

    provider = get_sms_provider()
    message = f"Your EZEYWAY verification code is {otp_code}. Valid for 5 minutes."
    try:
        sms_result = provider.send_otp(phone_e164, message)
        challenge.sms_provider = sms_result.provider
        challenge.sms_message_id = sms_result.message_id
        challenge.save(update_fields=["sms_provider", "sms_message_id"])
        # Only count toward OTP rate limit quota after SMS gateway succeeds
        record_otp_rate_limit_hits(phone_e164, ip_address, device_id)
    except SMSDeliveryError as exc:
        if settings.DEBUG:
            exc.debug_otp = otp_code
        challenge.invalidated_at = timezone.now()
        challenge.save(update_fields=["invalidated_at"])
        AuditLog.objects.create(
            event_type="otp_sms_failed",
            phone_e164=phone_e164,
            ip_address=ip_address,
            device_id=device_id[:128],
            metadata={
                "challenge_id": str(challenge.id),
                "provider": provider.name,
                "gateway_error": exc.gateway_error or {"detail": str(exc)},
            },
        )
        raise

    AuditLog.objects.create(
        event_type="otp_requested",
        phone_e164=phone_e164,
        ip_address=ip_address,
        device_id=device_id[:128],
        metadata={"challenge_id": str(challenge.id), "purpose": purpose},
    )
    return challenge


def verify_and_consume_otp(
    challenge_id: str | None,
    phone_e164: str,
    otp_code: str,
    ip_address: str | None = None,
    device_id: str = "",
) -> OTPChallenge:
    now = timezone.now()
    error: OTPVerificationError | None = None
    verified_challenge: OTPChallenge | None = None

    with transaction.atomic():
        qs = OTPChallenge.objects.select_for_update().filter(phone_e164=phone_e164)
        if challenge_id:
            challenge = qs.filter(id=challenge_id).first()
        else:
            challenge = (
                qs.filter(consumed_at__isnull=True, invalidated_at__isnull=True)
                .order_by("-created_at")
                .first()
            )
        if not challenge:
            error = OTPVerificationError("Invalid or expired verification challenge.", code="not_found")
        elif challenge.consumed_at is not None:
            error = OTPVerificationError("This verification code has already been used.", code="already_used")
        elif challenge.invalidated_at is not None:
            error = OTPVerificationError("This verification code is no longer valid. Request a new code.", code="invalidated")
        elif now >= challenge.expires_at:
            challenge.invalidated_at = now
            challenge.save(update_fields=["invalidated_at"])
            error = OTPVerificationError("This verification code has expired.", code="expired")
        elif challenge.attempt_count >= challenge.max_attempts:
            challenge.invalidated_at = now
            challenge.save(update_fields=["invalidated_at"])
            error = OTPVerificationError("Maximum verification attempts exceeded.", code="max_attempts")
        else:
            expected = challenge.otp_hmac_digest
            actual = compute_otp_digest(str(challenge.id), phone_e164, otp_code.strip())
            if not hmac.compare_digest(expected, actual):
                challenge.attempt_count += 1
                fields = ["attempt_count"]
                if challenge.attempt_count >= challenge.max_attempts:
                    challenge.invalidated_at = now
                    fields.append("invalidated_at")
                challenge.save(update_fields=fields)
                AuditLog.objects.create(
                    event_type="otp_verify_failed",
                    phone_e164=phone_e164,
                    ip_address=ip_address,
                    device_id=device_id[:128],
                    metadata={
                        "challenge_id": str(challenge.id),
                        "attempt_count": challenge.attempt_count,
                    },
                )
                error = OTPVerificationError("Incorrect verification code.", code="incorrect_code")
            else:
                challenge.consumed_at = now
                challenge.save(update_fields=["consumed_at"])
                AuditLog.objects.create(
                    event_type="otp_verified",
                    phone_e164=phone_e164,
                    ip_address=ip_address,
                    device_id=device_id[:128],
                    metadata={"challenge_id": str(challenge.id), "purpose": challenge.purpose},
                )
                verified_challenge = challenge

    if error is not None:
        raise error
    assert verified_challenge is not None
    return verified_challenge
