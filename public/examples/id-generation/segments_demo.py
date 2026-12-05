"""Python 3.12+: transactional allocation of inclusive SQLite ID segments."""

import sqlite3
import tempfile
import threading
from contextlib import closing
from pathlib import Path

MAX_ID = (1 << 63) - 1


def init_db(path: Path) -> None:
    with closing(sqlite3.connect(path)) as db, db:
        db.execute("""CREATE TABLE IF NOT EXISTS id_alloc (
            biz TEXT PRIMARY KEY,
            max_id INTEGER NOT NULL CHECK (max_id >= 0)
        )""")


def allocate(path: Path, biz: str, step: int) -> tuple[int, int]:
    if not biz or step <= 0:
        raise ValueError("biz must be non-empty and step must be positive")
    with closing(sqlite3.connect(path, isolation_level=None, timeout=5)) as db:
        try:
            db.execute("BEGIN IMMEDIATE")
            db.execute(
                "INSERT INTO id_alloc VALUES (?, 0) ON CONFLICT(biz) DO NOTHING",
                (biz,),
            )
            old = db.execute(
                "SELECT max_id FROM id_alloc WHERE biz = ?", (biz,)
            ).fetchone()[0]
            end = old + step
            if end > MAX_ID:
                raise OverflowError("signed 64-bit ID space exhausted")
            db.execute("UPDATE id_alloc SET max_id = ? WHERE biz = ?", (end, biz))
            db.execute("COMMIT")
            return old + 1, end
        except BaseException:
            if db.in_transaction:
                db.execute("ROLLBACK")
            raise


class SegmentGenerator:
    def __init__(self, path: Path, biz: str = "orders", step: int = 3) -> None:
        if not biz or step <= 0:
            raise ValueError("biz must be non-empty and step must be positive")
        self.path, self.biz, self.step = path, biz, step
        self._next, self._end = 1, 0
        self._lock = threading.Lock()

    def next_id(self) -> int:
        with self._lock:
            if self._next > self._end:
                self._next, self._end = allocate(self.path, self.biz, self.step)
            result = self._next
            self._next += 1
            return result


def main() -> None:
    with tempfile.TemporaryDirectory() as directory:
        path = Path(directory) / "ids.sqlite3"
        init_db(path)
        a, b = SegmentGenerator(path), SegmentGenerator(path)
        print("A:", [a.next_id() for _ in range(2)])
        print("B:", [b.next_id() for _ in range(2)])
        del a  # Simulate losing A's in-memory remainder; do not reclaim its IDs.
        restarted = SegmentGenerator(path)
        print("restarted A:", [restarted.next_id() for _ in range(2)])


if __name__ == "__main__":
    main()
