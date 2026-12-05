---
title: 号段模式：一次申请一批 ID
image: ./images/segments-cover.webp
published: 2026-12-04
description: 从数据库自增走到号段分配，用 Python 与 SQLite 演示事务抢号、内存发号和重启空洞，再理解双缓冲的作用。
tags: [ID 生成, 数据库, Python]
category: 系统设计
slug: id-generation/segments
series: 唯一 ID 的生成与选择
seriesOrder: 3
---

一个订单表只有一个写入数据库时，让数据库自动分配整数主键往往很省事。应用新增一行，数据库负责在这张表里挑出不冲突的值，业务代码不用维护发号状态。

当多个服务希望在插入订单之前拿到 ID，或者不同分片需要共用同一个编号空间时，可以把发号职责单独拿出来。号段模式的做法是：**数据库分配一段互不重叠的数字，服务在内存里逐个发出这些数字**。

本文使用 **Python 3.12 及以上版本和标准库 SQLite**，不需要安装数据库服务器。示例用于验证事务和号段边界，多机器部署时应使用所有分配者共享、具有明确故障切换保证的数据库服务。

## 数据库自增已经解决了什么

在 SQLite 中，下列表的 `id` 是 `ROWID` 的别名；插入时省略它，数据库会分配一个值：

```sql
CREATE TABLE orders (
    id INTEGER PRIMARY KEY,
    product TEXT NOT NULL
);

INSERT INTO orders (product) VALUES ('book');
SELECT id, product FROM orders;
-- 1 | book
```

这里的唯一性范围是这张表。两份相互独立的数据库都从 `1` 开始，并不会自动协调出一个共同空间。

SQLite 的 `AUTOINCREMENT` 还有特定含义：它改变自动选值规则，避免重新使用已删除行曾经用过的 `ROWID`，也带来额外开销。它不承诺编号无空洞，更不能直接套用为其他数据库的规则。参见 [SQLite 自增说明](https://www.sqlite.org/autoinc.html)。

## 将每次发号改成每次领一批

设数据库保存订单业务已经分配出去的最大值 `max_id`，初始为 `0`，每次申请 `1000` 个：

| 申请者 | 事务读到的旧上界 | 新上界 | 本次获得的闭区间 |
| --- | ---: | ---: | --- |
| 服务 A | 0 | 1000 | `[1, 1000]` |
| 服务 B | 1000 | 2000 | `[1001, 2000]` |
| 服务 C | 2000 | 3000 | `[2001, 3000]` |

发号服务自己记住“下一个值”和“本段末尾”。只要还有余量，就不需要为了每个 ID 访问数据库。

注意 `max_id` 表示**已经保留给各个服务的上界**，不是已创建订单的最大编号，也不是订单数量。分配数据库需要先记住未来可能发出的范围，服务才能安全使用这段号码。

## 核心是原子分配，不是先查再改

两个服务如果都先读到 `max_id=1000`，再分别把它改成 `2000`，就会错误地领取同一个号段。查询与更新必须处在有适当隔离和锁保护的事务中。

本文使用 SQLite 的 `BEGIN IMMEDIATE`：先启动写事务，再读取和更新分配表。SQLite 同一时刻只有一个写事务，其他写入者会等待或超时。这个语义可查 [SQLite 事务文档](https://www.sqlite.org/lang_transaction.html)。换到 PostgreSQL 或 MySQL，应按对应数据库使用行锁、原子更新等机制，不能照搬这条 SQLite 语句。

完整流程是：

```mermaid
sequenceDiagram
    participant A as 发号服务 A
    participant DB as 分配数据库
    participant B as 发号服务 B
    A->>DB: 开启写事务，读取上界 0
    A->>DB: 写入上界 1000 并提交
    DB-->>A: 可使用 1 至 1000
    B->>DB: 开启写事务，读取上界 1000
    B->>DB: 写入上界 2000 并提交
    DB-->>B: 可使用 1001 至 2000
    Note over A,B: 各自在内存中消费已经提交的号段
```

**提交成功之后才能向外发号。** 如果提交结果不明确，宁可放弃这一段重新申请，也不要假定事务没成功而重用范围。

## 完整例子：两个服务与一次重启

保存为 `segments_demo.py`，或下载[完整源码](/lueurs-sous-la-pluie/examples/id-generation/segments_demo.py)。每次运行都会使用新的临时数据库，不会改动已有文件。

```python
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
```

运行：

```shell
python segments_demo.py
```

输出：

```text
A: [1, 2]
B: [4, 5]
restarted A: [7, 8]
```

本例每次领 3 个。A 先领 `[1, 3]`，B 随后领 `[4, 6]`。删除 A 对象后，新对象不会尝试猜测旧对象用到了哪里，而是申请新的 `[7, 9]`。

`3` 成为未使用的号码，`6` 则仍留在 B 的内存号段里。出现跳号不会破坏唯一性；贸然回收余号，才可能在旧进程恢复时造成重复。

`allocate()` 每次使用独立连接，事务失败时回滚；`SegmentGenerator` 中的锁保护同一对象的内存游标。两层分别负责数据库分配与本地消费，不能互相替代。

## 断开数据库之后还能发多久

只要服务已经拿到号段，本段尚未耗尽，就能继续在内存发号。需要下一段时，数据库不可用会导致申请失败。设剩余 `R` 个号码、消耗速度约为每秒 `q` 个，可支撑的时间约为：

```text
剩余可用时间 ≈ R / q 秒
```

例如剩余 20 万个、每秒消耗 1 万个，大约还有 20 秒。流量增加时，这个窗口也会缩短。号段缓存给的是恢复缓冲，不能让服务无限期脱离数据库。

美团 Leaf 的[官方介绍](https://tech.meituan.com/2019/03/07/open-source-project-leaf.html)讨论了双缓冲：当前号段还在使用时，提前准备下一段，切换时减少等待。本文示例只实现按需申请，方便观察关键事务；双缓冲的后台任务还需要处理并发预取、失败重试和重复切换。

选择步长时，应同时观察申请频率、数据库延迟和未使用号段的损耗。更大的步长减少数据库访问，但会扩大进程故障后的空洞；更小的步长更频繁依赖数据库。

## 单调、唯一和无空洞是三个要求

服务 A 与 B 可以交替返回 `1、1001、2、1002`。号段互不重叠能保证唯一，但返回顺序不保证全局递增。即使每个服务内部递增，也不能把数值顺序直接当成业务事件顺序。

如果财务单据要求连续编号，应先明确编号何时生效、作废如何留痕、失败如何处理，再设计专门的业务流程。不能靠回收订单主键来凑出连续号码。

数据库故障恢复同样属于唯一性边界：如果恢复到一个过旧的分配表，而旧号段已对外发出，新的上界可能与旧范围重叠。上线前需要验证备份恢复、主从切换和历史上界保护，而不只是验证正常申请时的事务。

号段模式适合愿意维护统一分配数据库、希望得到紧凑整数 ID 的系统。它把协调集中在领取批次时；[雪花算法](../snowflake/)则把协调重点放在节点编号和时钟。两者都需要把故障条件写进设计。
