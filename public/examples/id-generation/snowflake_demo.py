"""Python 3.12+: bounded, fail-fast Snowflake teaching implementation."""

import threading
import time
from collections.abc import Callable

EPOCH_MS = 1704067200000  # 2024-01-01T00:00:00Z


class ClockMovedBackwards(RuntimeError):
    pass


class SequenceExhausted(RuntimeError):
    pass


class Snowflake:
    def __init__(
        self,
        node_id: int,
        clock_ms: Callable[[], int] | None = None,
    ) -> None:
        if not 0 <= node_id < (1 << 10):
            raise ValueError("node_id must be between 0 and 1023")
        self.node_id = node_id
        self._clock_ms = clock_ms or (lambda: time.time_ns() // 1_000_000)
        self._last_ms = -1
        self._sequence = 0
        self._lock = threading.Lock()

    def next_id(self) -> int:
        with self._lock:
            now = self._clock_ms()
            delta = now - EPOCH_MS
            if not 0 <= delta < (1 << 41):
                raise ValueError("timestamp is outside this epoch's 41-bit range")
            if now < self._last_ms:
                raise ClockMovedBackwards(f"clock moved back {self._last_ms - now} ms")
            sequence = self._sequence + 1 if now == self._last_ms else 0
            if sequence >= (1 << 12):
                raise SequenceExhausted("sequence exhausted; retry after clock advances")
            value = (delta << 22) | (self.node_id << 12) | sequence
            self._last_ms, self._sequence = now, sequence
            return value


def decode(value: int) -> dict[str, int]:
    if not 0 <= value < (1 << 63):
        raise ValueError("ID must be a non-negative signed 64-bit integer")
    return {
        "timestamp_ms": (value >> 22) + EPOCH_MS,
        "node_id": (value >> 12) & 1023,
        "sequence": value & 4095,
    }


def main() -> None:
    clock = [EPOCH_MS + 1000]
    generator = Snowflake(7, lambda: clock[0])
    first, second = generator.next_id(), generator.next_id()
    print("IDs:", first, second)
    print("decoded:", decode(first))
    clock[0] -= 1
    try:
        generator.next_id()
    except ClockMovedBackwards:
        print("clock rollback rejected")
    clock[0] += 2
    print("next millisecond sequence:", decode(generator.next_id())["sequence"])


if __name__ == "__main__":
    main()
