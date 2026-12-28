import os
from datetime import timedelta
from pathlib import Path

from dotenv import load_dotenv

BASE_DIR = Path(__file__).resolve().parent.parent
load_dotenv(BASE_DIR / ".env")

SECRET_KEY = os.getenv("DJANGO_SECRET_KEY", "dev-only-insecure-change-in-production")
DEBUG = os.getenv("DJANGO_DEBUG", os.getenv("DEBUG", "false")).lower() in ("1", "true", "yes")
ALLOWED_HOSTS = [
    h.strip() for h in os.getenv("DJANGO_ALLOWED_HOSTS", "localhost,127.0.0.1").split(",") if h.strip()
]

INSTALLED_APPS = [
    "django.contrib.admin",
    "django.contrib.auth",
    "django.contrib.contenttypes",
    "django.contrib.sessions",
    "django.contrib.messages",
    "django.contrib.staticfiles",
    "corsheaders",
    "rest_framework",
    "drf_spectacular",
    "accounts",
    "stores",
    "offers",
    "vouchers",
    "reviews",
]

MIDDLEWARE = [
    "corsheaders.middleware.CorsMiddleware",
    "django.middleware.security.SecurityMiddleware",
    "django.contrib.sessions.middleware.SessionMiddleware",
    "django.middleware.common.CommonMiddleware",
    "django.middleware.csrf.CsrfViewMiddleware",
    "django.contrib.auth.middleware.AuthenticationMiddleware",
    "django.contrib.messages.middleware.MessageMiddleware",
    "django.middleware.clickjacking.XFrameOptionsMiddleware",
]

ROOT_URLCONF = "ezeyway_backend.urls"

TEMPLATES = [
    {
        "BACKEND": "django.template.backends.django.DjangoTemplates",
        "DIRS": [],
        "APP_DIRS": True,
        "OPTIONS": {
            "context_processors": [
                "django.template.context_processors.request",
                "django.contrib.auth.context_processors.auth",
                "django.contrib.messages.context_processors.messages",
            ],
        },
    },
]

WSGI_APPLICATION = "ezeyway_backend.wsgi.application"

# Authoritative Database: MySQL
if os.getenv("USE_SQLITE_FOR_TESTS", "0") == "1":
    DATABASES = {
        "default": {
            "ENGINE": "django.db.backends.sqlite3",
            "NAME": BASE_DIR / "test_sqlite.db",
        }
    }
else:
    DATABASES = {
        "default": {
            "ENGINE": "django.db.backends.mysql",
            "NAME": os.getenv("MYSQL_DATABASE", "ezeyway_db"),
            "USER": os.getenv("MYSQL_USER", "root"),
            "PASSWORD": os.getenv("MYSQL_PASSWORD", ""),
            "HOST": os.getenv("MYSQL_HOST", "127.0.0.1"),
            "PORT": os.getenv("MYSQL_PORT", "3306"),
            "OPTIONS": {
                "charset": "utf8mb4",
                "init_command": "SET sql_mode='STRICT_TRANS_TABLES'",
            },
            "CONN_MAX_AGE": 60,
        }
    }

AUTH_USER_MODEL = "accounts.User"

AUTH_PASSWORD_VALIDATORS = [
    {"NAME": "django.contrib.auth.password_validation.UserAttributeSimilarityValidator"},
    {"NAME": "django.contrib.auth.password_validation.MinimumLengthValidator"},
    {"NAME": "django.contrib.auth.password_validation.CommonPasswordValidator"},
    {"NAME": "django.contrib.auth.password_validation.NumericPasswordValidator"},
]

LANGUAGE_CODE = "en-us"
TIME_ZONE = os.getenv("DJANGO_TIME_ZONE", "Asia/Kathmandu")
USE_I18N = True
USE_TZ = True

STATIC_URL = "static/"
STATIC_ROOT = BASE_DIR / "staticfiles"

DEFAULT_AUTO_FIELD = "django.db.models.BigAutoField"

# Redis Cache for production OTP throttling; safe local memory fallback in dev/test
REDIS_URL = os.getenv("REDIS_URL", "").strip()
if REDIS_URL:
    CACHES = {
        "default": {
            "BACKEND": "django.core.cache.backends.redis.RedisCache",
            "LOCATION": REDIS_URL,
        }
    }
else:
    CACHES = {
        "default": {
            "BACKEND": "django.core.cache.backends.locmem.LocMemCache",
            "LOCATION": "ezeyway-dev-cache",
        }
    }

# CORS — explicit trusted origins only (never CORS_ALLOW_ALL_ORIGINS=True in production)
_env_cors = [o.strip() for o in os.getenv("CORS_ALLOWED_ORIGINS", "").split(",") if o.strip()]
_dev_cors = [
    "http://localhost:3000",
    "http://127.0.0.1:3000",
    "http://localhost:5173",
    "http://127.0.0.1:5173",
] if DEBUG else []
CORS_ALLOWED_ORIGINS = list(dict.fromkeys([*_env_cors, *_dev_cors]))

MEDIA_URL = "/media/"
MEDIA_ROOT = BASE_DIR / "media"

# DRF + SimpleJWT + OpenAPI
REST_FRAMEWORK = {
    "DEFAULT_AUTHENTICATION_CLASSES": (
        "rest_framework_simplejwt.authentication.JWTAuthentication",
    ),
    "DEFAULT_PERMISSION_CLASSES": (
        "rest_framework.permissions.IsAuthenticated",
    ),
    "DEFAULT_RENDERER_CLASSES": (
        "rest_framework.renderers.JSONRenderer",
    ),
    "DEFAULT_SCHEMA_CLASS": "drf_spectacular.openapi.AutoSchema",
}

SIMPLE_JWT = {
    "ACCESS_TOKEN_LIFETIME": timedelta(minutes=int(os.getenv("JWT_ACCESS_MINUTES", "15"))),
    "REFRESH_TOKEN_LIFETIME": timedelta(days=int(os.getenv("JWT_REFRESH_DAYS", "30"))),
    "ROTATE_REFRESH_TOKENS": True,
    "BLACKLIST_AFTER_ROTATION": False,  # Managed explicitly via RefreshTokenRecord
    "UPDATE_LAST_LOGIN": True,
    "AUTH_HEADER_TYPES": ("Bearer",),
    "USER_ID_FIELD": "id",
    "USER_ID_CLAIM": "user_id",
}

SPECTACULAR_SETTINGS = {
    "TITLE": "EZEYWAY API",
    "DESCRIPTION": "Nepal hyperlocal marketplace backend with Phone OTP authentication, JWT rotation, and customer/vendor authorization.",
    "VERSION": "1.0.0",
    "SERVE_INCLUDE_SCHEMA": False,
}

# OTP & SMS Configuration
OTP_SECRET = os.getenv("OTP_SECRET", SECRET_KEY)
OTP_EXPIRY_SECONDS = int(os.getenv("OTP_EXPIRY_SECONDS", "300"))
OTP_RESEND_SECONDS = int(os.getenv("OTP_RESEND_SECONDS", "60"))
OTP_MAX_ATTEMPTS = int(os.getenv("OTP_MAX_ATTEMPTS", "5"))
OTP_RATE_PHONE_PER_HOUR = int(os.getenv("OTP_RATE_PHONE_PER_HOUR", "5"))
OTP_RATE_WINDOW_SECONDS = int(os.getenv("OTP_RATE_WINDOW_SECONDS", "900"))
OTP_RATE_IP_PER_HOUR = int(os.getenv("OTP_RATE_IP_PER_HOUR", "20"))
OTP_RATE_DEVICE_PER_HOUR = int(os.getenv("OTP_RATE_DEVICE_PER_HOUR", "10"))

SMS_PROVIDER = os.getenv("SMS_PROVIDER", "mock").strip().lower()
SMS_API_URL = os.getenv("SMS_API_URL", "").strip()
SMS_API_KEY = os.getenv("SMS_API_KEY", "").strip()
SMS_SENDER_ID = os.getenv("SMS_SENDER_ID", "EZEYWAY").strip()
SMS_TIMEOUT_SECONDS = float(os.getenv("SMS_TIMEOUT_SECONDS", "5"))
SMS_MAX_RETRIES = int(os.getenv("SMS_MAX_RETRIES", "2"))

SPARROW_SMS_API_URL = os.getenv("SPARROW_SMS_API_URL", "https://api.sparrowsms.com/v2/sms/").strip()
SPARROW_SMS_TOKEN = os.getenv("SPARROW_SMS_TOKEN", "").strip()
SPARROW_SMS_FROM = os.getenv("SPARROW_SMS_FROM", "34001").strip()
SPARROW_SMS_FALLBACK_FROM = os.getenv("SPARROW_SMS_FALLBACK_FROM", "Demo").strip()
TEST_OTP_PHONE = os.getenv("TEST_OTP_PHONE", "9855019823").strip()


def _parse_dev_test_phones(raw_value: str) -> frozenset[str]:
    normalized = set()
    for item in (raw_value or "").split(","):
        digits = "".join(ch for ch in item.strip() if ch.isdigit())
        if digits.startswith("977") and len(digits) == 13:
            digits = digits[3:]
        elif digits.startswith("0") and len(digits) == 11:
            digits = digits[1:]
        if len(digits) == 10 and digits.startswith("9"):
            normalized.add(digits)
    return frozenset(normalized)


# DEBUG-only Dev OTP Bypass (never active when DEBUG is False)
ALLOW_DEV_OTP_BYPASS = DEBUG and (os.getenv("ALLOW_DEV_OTP_BYPASS", "False").strip().lower() == "true")
OTP_TEST_BYPASS = DEBUG and (os.getenv("OTP_TEST_BYPASS", os.getenv("ALLOW_DEV_OTP_BYPASS", "False")).strip().lower() == "true")
DEV_OTP_TEST_PHONES = _parse_dev_test_phones(os.getenv("DEV_OTP_TEST_PHONES", ""))
DEV_OTP_STATIC_CODE = os.getenv("DEV_OTP_STATIC_CODE", "123456").strip()

# Structured logging (never logs OTP codes, API keys, or tokens)
LOGGING = {
    "version": 1,
    "disable_existing_loggers": False,
    "formatters": {
        "structured": {
            "format": '{"ts":"%(asctime)s","level":"%(levelname)s","logger":"%(name)s","msg":"%(message)s"}',
        },
    },
    "handlers": {
        "console": {
            "class": "logging.StreamHandler",
            "formatter": "structured",
        },
    },
    "root": {
        "handlers": ["console"],
        "level": "INFO",
    },
}
