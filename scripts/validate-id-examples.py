"""Validate the ID tutorials with Python 3.12+ and Node.js on PATH.

Run: python -B scripts/validate-id-examples.py
Optional: add --report outputs/id-series/examples-validation.json
"""

import argparse
import json
import re
import sqlite3
import subprocess
import sys
import tempfile
import uuid
from concurrent.futures import ProcessPoolExecutor, ThreadPoolExecutor
from contextlib import closing, contextmanager
from pathlib import Path
from unittest.mock import patch

ROOT = Path(__file__).resolve().parents[1]
EXAMPLES = ROOT / "public/examples/id-generation"
ARTICLES = ROOT / "src/content/posts/id-generation"
sys.path.insert(0, str(EXAMPLES))
sys.dont_write_bytecode = True

import orders_demo as orders
import segments_demo as segments
import snowflake_demo as snow
import sortable_demo as sortable
import uuid_demo as uuids


@contextmanager
def raises(kind):
    try:
        yield
    except kind:
        return
    raise AssertionError(f"expected {kind.__name__}")


def reserve_in_process(task):
    path, count = task
    return [segments.allocate(Path(path), "parallel", 13) for _ in range(count)]


def validate_articles():
    mapping = {
        "uuid": "uuid_demo.py",
        "snowflake": "snowflake_demo.py",
        "segments": "segments_demo.py",
        "sortable": "sortable_demo.py",
        "choosing": "orders_demo.py",
    }
    snippet_count = 0
    for order, (slug, filename) in enumerate(mapping.items(), 1):
        text = (ARTICLES / f"{slug}.md").read_text(encoding="utf-8")
        assert f"seriesOrder: {order}\n" in text
        assert "series: 唯一 ID 的生成与选择\n" in text
        assert not re.search(r"```(?:java|kotlin)(?:\s|$)", text)
        blocks = re.findall(r"```python\n(.*?)\n```", text, re.S)
        source = (EXAMPLES / filename).read_text(encoding="utf-8").rstrip()
        assert source in blocks, f"download differs from article: {slug}"
        run = subprocess.run(
            [sys.executable, "-B", str(EXAMPLES / filename)],
            capture_output=True, text=True, check=True, timeout=15,
        )
        assert run.stdout.strip() in re.findall(r"```text\n(.*?)\n```", text, re.S)
        for index, block in enumerate(blocks):
            compile(block, f"{slug}:python:{index}", "exec")
            if block == source or "uuid.uuid7()" in block:
                continue  # Python 3.14-only snippet is documented, not run on 3.12.
            subprocess.run(
                [sys.executable, "-B", "-c", block], cwd=EXAMPLES,
                capture_output=True, text=True, check=True, timeout=15,
            )
            snippet_count += 1
        for block in re.findall(r"```javascript\n(.*?)\n```", text, re.S):
            run = subprocess.run(
                ["node", "--input-type=module", "-e", block],
                capture_output=True, text=True, check=True, timeout=15,
            )
            assert run.stdout.splitlines() == [
                "9007199254740992", "9007199254740993", "9007199254740994"
            ]
            snippet_count += 1
        for block in re.findall(r"```sql\n(.*?)\n```", text, re.S):
            with closing(sqlite3.connect(":memory:")) as db:
                db.executescript(block)
                assert db.execute("SELECT id, product FROM orders").fetchone() == (1, "book")
            snippet_count += 1
    return {"articles": 5, "complete_examples": 5, "additional_snippets": snippet_count}


def validate_uuid():
    # RFC 9562 Appendix A.6 UUIDv7 field example, independent of our encoder.
    entropy = (0xCC3 << 62) | 0x18C4DC0C0C07398F
    value = uuids.uuid7_at(1645557742000, entropy=entropy)
    assert str(value) == "017f22e2-79b0-7cc3-98c4-dc0c0c07398f"
    assert value.version == 7 and value.variant == uuid.RFC_4122
    assert uuids.uuid7_at((1 << 48) - 1, entropy=(1 << 74) - 1).int < (1 << 128)
    for timestamp, entropy in [(-1, 0), (1 << 48, 0), (0, -1), (0, 1 << 74)]:
        with raises(ValueError):
            uuids.uuid7_at(timestamp, entropy=entropy)
    return "RFC vector, version/variant and timestamp/entropy boundaries"


def validate_snowflake():
    clock = [snow.EPOCH_MS + 100]
    generator = snow.Snowflake(7, lambda: clock[0])
    values = [generator.next_id() for _ in range(4096)]
    assert len(set(values)) == 4096 and values == sorted(values)
    with raises(snow.SequenceExhausted):
        generator.next_id()
    clock[0] -= 1
    with raises(snow.ClockMovedBackwards):
        generator.next_id()
    clock[0] += 2
    assert snow.decode(generator.next_id())["sequence"] == 0
    maximum = snow.Snowflake(1023, lambda: snow.EPOCH_MS + (1 << 41) - 1)
    assert [maximum.next_id() for _ in range(4096)][-1] == (1 << 63) - 1
    for node in [-1, 1024]:
        with raises(ValueError):
            snow.Snowflake(node)
    for timestamp in [snow.EPOCH_MS - 1, snow.EPOCH_MS + (1 << 41)]:
        with raises(ValueError):
            snow.Snowflake(1, lambda: timestamp).next_id()
    threaded = snow.Snowflake(8, lambda: clock[0])
    with ThreadPoolExecutor(max_workers=8) as pool:
        concurrent_values = list(pool.map(lambda _: threaded.next_id(), range(4000)))
    assert len(set(concurrent_values)) == 4000
    # Confirm the documented limitation rather than hiding it behind a passing stress test.
    assert snow.Snowflake(7, lambda: clock[0]).next_id() == snow.Snowflake(7, lambda: clock[0]).next_id()
    return "4096 capacity, exhaustion/recovery, rollback, 63-bit max, 4000 concurrent calls, duplicate-node limitation"


def validate_segments():
    with tempfile.TemporaryDirectory() as directory:
        path = Path(directory) / "segments.sqlite3"
        segments.init_db(path)
        with ProcessPoolExecutor(max_workers=4) as pool:
            batches = list(pool.map(reserve_in_process, [(str(path), 10)] * 4))
        ranges = sorted(pair for batch in batches for pair in batch)
        assert ranges == [(i * 13 + 1, (i + 1) * 13) for i in range(40)]
        a = segments.SegmentGenerator(path, "restart", 3)
        assert [a.next_id(), a.next_id()] == [1, 2]
        assert segments.SegmentGenerator(path, "restart", 3).next_id() == 4
        live = segments.SegmentGenerator(path, "outage", 3)
        assert live.next_id() == 1
        with closing(sqlite3.connect(path, isolation_level=None)) as blocker:
            blocker.execute("BEGIN IMMEDIATE")
            assert [live.next_id(), live.next_id()] == [2, 3]
            with raises(sqlite3.OperationalError):
                live.next_id()
            blocker.execute("ROLLBACK")
        assert live.next_id() == 4
        with closing(sqlite3.connect(path)) as db, db:
            db.execute("INSERT INTO id_alloc VALUES ('full', ?)", (segments.MAX_ID - 1,))
        with raises(OverflowError):
            segments.allocate(path, "full", 2)
        assert segments.allocate(path, "full", 1) == (segments.MAX_ID, segments.MAX_ID)
        for step in [0, -1]:
            with raises(ValueError):
                segments.allocate(path, "orders", step)
    return "4 processes / 40 segments, restart gaps, cached use during DB lock, bounded failure/recovery, overflow rollback"


def validate_sortable():
    assert sortable.ulid_at(0, entropy=0) == "0" * 26
    assert sortable.ulid_at((1 << 48) - 1, entropy=(1 << 80) - 1) == "7" + "Z" * 25
    # Official KSUID README inspection vector: raw 0669F7EF + payload.
    ksuid = "0ujtsYcgvSTl8PAuAdqWYSMnLOv"
    payload = int("B5A1CD34B5F99D1154FB6853345C9735", 16)
    assert sortable.ksuid_at(1507608047, entropy=payload) == ksuid
    assert sortable.parse_ksuid(ksuid) == (1507608047, payload)
    for malformed in ["8" + "0" * 25, "I" * 26, "0" * 25, "a" * 26]:
        with raises(ValueError):
            sortable.parse_ulid(malformed)
    for malformed in ["z" * 27, "0" * 26, "!" * 27]:
        with raises(ValueError):
            sortable.parse_ksuid(malformed)
    for make, timestamp in [(sortable.ulid_at, -1), (sortable.ulid_at, 1 << 48),
                            (sortable.ksuid_at, sortable.KSUID_EPOCH - 1),
                            (sortable.ksuid_at, sortable.KSUID_EPOCH + (1 << 32))]:
        with raises(ValueError):
            make(timestamp)
    assert sortable.ulid_at(2, entropy=(1 << 80) - 1) < sortable.ulid_at(3, entropy=0)
    assert sortable.ksuid_at(1400000002, entropy=(1 << 128) - 1) < sortable.ksuid_at(1400000003, entropy=0)
    return "ULID extrema, independent KSUID vector, malformed/overflow rejection and cross-bucket sorting"


def validate_orders():
    with tempfile.TemporaryDirectory() as directory:
        path = Path(directory) / "orders.sqlite3"
        with closing(sqlite3.connect(path)) as db:
            orders.init_db(db)

        def submit(_):
            with closing(sqlite3.connect(path)) as db:
                db.row_factory = sqlite3.Row
                return orders.create_order(db, "one-operation", "book")["id"]

        with ThreadPoolExecutor(max_workers=8) as pool:
            assert set(pool.map(submit, range(16))) == {1}
        with closing(sqlite3.connect(path)) as db:
            db.row_factory = sqlite3.Row
            with raises(ValueError):
                orders.create_order(db, "one-operation", "other-book")
            with patch.object(orders.uuid, "uuid4", return_value=uuid.UUID(int=0)):
                orders.create_order(db, "second-operation", "book")
                with raises(sqlite3.IntegrityError):
                    orders.create_order(db, "third-operation", "book")
            assert db.execute("SELECT COUNT(*) FROM orders").fetchone()[0] == 2
    return "16 concurrent retries => one order, parameter mismatch, public-ID collision remains an error"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--report", type=Path)
    args = parser.parse_args()
    result = {
        "python": sys.version.split()[0],
        "sqlite": sqlite3.sqlite_version,
        "checks": {},
        "not_executed": ["Python 3.14 uuid.uuid7 snippet: documentation-verified; current runtime is Python 3.12"],
    }
    for check in [validate_articles, validate_uuid, validate_snowflake,
                  validate_segments, validate_sortable, validate_orders]:
        result["checks"][check.__name__] = check()
    result["passed"] = True
    report = json.dumps(result, ensure_ascii=False, indent=2)
    if args.report:
        args.report.parent.mkdir(parents=True, exist_ok=True)
        args.report.write_text(report + "\n", encoding="utf-8")
    print(report)


if __name__ == "__main__":
    main()
