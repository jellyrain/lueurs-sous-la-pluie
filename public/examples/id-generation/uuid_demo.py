"""Python 3.12+: UUIDv4 and an educational random-tail UUIDv7."""

import secrets
import uuid
from datetime import datetime, timezone


def uuid7_at(timestamp_ms: int, *, entropy: int | None = None) -> uuid.UUID:
    if not 0 <= timestamp_ms < (1 << 48):
        raise ValueError("timestamp must fit in 48 bits")
    if entropy is None:
        entropy = secrets.randbits(74)
    if not 0 <= entropy < (1 << 74):
        raise ValueError("entropy must fit in 74 bits")
    rand_a, rand_b = entropy >> 62, entropy & ((1 << 62) - 1)
    value = (
        (timestamp_ms << 80)
        | (7 << 76)
        | (rand_a << 64)
        | (2 << 62)
        | rand_b
    )
    return uuid.UUID(int=value)


def main() -> None:
    random_id = uuid.uuid4()
    print("v4 version:", random_id.version)
    print("binary bytes:", len(random_id.bytes))
    print("text chars:", len(str(random_id)))
    print("round trip:", uuid.UUID(bytes=random_id.bytes) == random_id)

    # Fixed entropy is only for a reproducible example. Omit it for real calls.
    timed_id = uuid7_at(1704067200000, entropy=0)
    timestamp_ms = timed_id.int >> 80
    print("v7:", timed_id)
    print("UTC:", datetime.fromtimestamp(timestamp_ms / 1000, timezone.utc).isoformat())
    n = 10**9
    approximate_probability = n * (n - 1) / (2 * 2**122)
    print("v4 collision probability:", f"{approximate_probability:.2e}")


if __name__ == "__main__":
    main()
