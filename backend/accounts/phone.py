import re

NEPAL_MOBILE_E164_RE = re.compile(r"^\+9779[678]\d{8}$")


def normalize_nepal_phone(raw_phone: str) -> str:
    """
    Normalize a Nepal mobile number into strict E.164 format (+9779XXXXXXXXX).
    Accepts formats such as:
      - 9804128810
      - 09804128810
      - 9779804128810
      - +977 980-412-8810
    Raises ValueError for non-Nepal or invalid numbers.
    """
    if not isinstance(raw_phone, str):
        raise ValueError("Phone number must be a string.")

    cleaned = re.sub(r"[\s\-().]", "", raw_phone.strip())
    if cleaned.startswith("+977"):
        national = cleaned[4:]
    elif cleaned.startswith("977"):
        national = cleaned[3:]
    elif cleaned.startswith("00977"):
        national = cleaned[5:]
    else:
        national = cleaned

    if national.startswith("0"):
        national = national[1:]

    candidate = f"+977{national}"
    if not NEPAL_MOBILE_E164_RE.match(candidate):
        raise ValueError("Enter a valid Nepal mobile number (+977 98/97/96XXXXXXXX).")
    return candidate
