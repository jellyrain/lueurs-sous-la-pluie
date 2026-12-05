"""Python 3.12+: canonical ULID/KSUID encoding for teaching, no monotonic state."""

import secrets

BASE32 = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
BASE62 = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz"
KSUID_EPOCH = 1400000000


def encode_fixed(value: int, alphabet: str, width: int) -> str:
    if value < 0:
        raise ValueError("negative value")
    result = []
    for _ in range(width):
        value, remainder = divmod(value, len(alphabet))
        result.append(alphabet[remainder])
    if value:
        raise ValueError("value does not fit this width")
    return "".join(reversed(result))


def decode_fixed(text: str, alphabet: str, width: int, bits: int) -> int:
    if len(text) != width:
        raise ValueError("wrong length")
    value = 0
    for character in text:
        if character not in alphabet:
            raise ValueError("invalid character")
        value = value * len(alphabet) + alphabet.index(character)
    if value >= (1 << bits):
        raise ValueError("decoded value exceeds bit limit")
    return value


def ulid_at(timestamp_ms: int, *, entropy: int | None = None) -> str:
    if not 0 <= timestamp_ms < (1 << 48):
        raise ValueError("ULID timestamp must fit in 48 bits")
    entropy = secrets.randbits(80) if entropy is None else entropy
    if not 0 <= entropy < (1 << 80):
        raise ValueError("ULID entropy must fit in 80 bits")
    return encode_fixed((timestamp_ms << 80) | entropy, BASE32, 26)


def parse_ulid(text: str) -> tuple[int, int]:
    value = decode_fixed(text, BASE32, 26, 128)
    return value >> 80, value & ((1 << 80) - 1)


def ksuid_at(unix_seconds: int, *, entropy: int | None = None) -> str:
    delta = unix_seconds - KSUID_EPOCH
    if not 0 <= delta < (1 << 32):
        raise ValueError("KSUID timestamp must fit in 32 bits after its epoch")
    entropy = secrets.randbits(128) if entropy is None else entropy
    if not 0 <= entropy < (1 << 128):
        raise ValueError("KSUID entropy must fit in 128 bits")
    return encode_fixed((delta << 128) | entropy, BASE62, 27)


def parse_ksuid(text: str) -> tuple[int, int]:
    value = decode_fixed(text, BASE62, 27, 160)
    return (value >> 128) + KSUID_EPOCH, value & ((1 << 128) - 1)


def main() -> None:
    ms = 1704067200000
    first = ulid_at(ms, entropy=9)
    second = ulid_at(ms, entropy=1)
    later = ulid_at(ms + 1, entropy=0)
    ksuid = ksuid_at(KSUID_EPOCH + 1, entropy=0)
    print("ULID length:", len(first))
    print("KSUID length:", len(ksuid))
    print("different milliseconds ordered:", first < later)
    print("same millisecond generation order preserved:", first < second)
    print("ULID timestamp:", parse_ulid(first)[0])
    print("KSUID timestamp:", parse_ksuid(ksuid)[0])


if __name__ == "__main__":
    main()
