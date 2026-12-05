"""Python 3.12+: separate an internal key, public ID and idempotency key."""

import sqlite3
import uuid
from contextlib import closing
from datetime import datetime, timezone


def init_db(db: sqlite3.Connection) -> None:
    db.execute("""CREATE TABLE orders (
        id INTEGER PRIMARY KEY,
        public_id TEXT NOT NULL UNIQUE,
        request_key TEXT NOT NULL UNIQUE,
        sku TEXT NOT NULL,
        created_at TEXT NOT NULL
    )""")


def create_order(db: sqlite3.Connection, request_key: str, sku: str) -> sqlite3.Row:
    if not request_key or not sku:
        raise ValueError("request_key and sku must be non-empty")
    with db:
        db.execute(
            """INSERT INTO orders (public_id, request_key, sku, created_at)
               VALUES (?, ?, ?, ?)
               ON CONFLICT(request_key) DO NOTHING""",
            (
                uuid.uuid4().hex,
                request_key,
                sku,
                datetime.now(timezone.utc).isoformat(),
            ),
        )
        row = db.execute(
            "SELECT * FROM orders WHERE request_key = ?", (request_key,)
        ).fetchone()
        if row["sku"] != sku:
            raise ValueError("request key already used with different parameters")
        return row


def main() -> None:
    with closing(sqlite3.connect(":memory:")) as db:
        db.row_factory = sqlite3.Row
        init_db(db)
        first = create_order(db, "checkout-001", "book-001")
        repeated = create_order(db, "checkout-001", "book-001")
        print("internal ID:", first["id"])
        print("public ID chars:", len(first["public_id"]))
        print("same order on retry:", first["id"] == repeated["id"])
        try:
            create_order(db, "checkout-001", "book-002")
        except ValueError:
            print("changed parameters rejected")
        print("order count:", db.execute("SELECT COUNT(*) FROM orders").fetchone()[0])


if __name__ == "__main__":
    main()
