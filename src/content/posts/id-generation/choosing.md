---
title: 订单、用户与公开链接：ID 该怎么选
image: ./images/choosing-cover.webp
published: 2026-12-04
description: 从生成位置、排序范围和故障依赖选择 ID，用一个可运行的订单示例分开内部主键、公开标识与请求幂等键。
tags: [ID 生成, 系统设计, Python]
category: 系统设计
slug: id-generation/choosing
series: 唯一 ID 的生成与选择
seriesOrder: 5
---

订单表希望主键紧凑，公开链接希望编号便于传输，用户点击两次提交又希望只创建一笔订单。这几个要求经常被塞进同一个“订单 ID”里，结果讨论算法时很难判断真正要解决哪个问题。

先把标识的职责分清，再比较 [UUID](../uuid/)、[雪花](../snowflake/)、[号段](../segments/)以及 [ULID 与 KSUID](../sortable/)，选择会具体很多。

本文的完整示例使用 **Python 3.12 及以上版本与标准库 SQLite**；最后附一个可在现代浏览器或 Node.js 中执行的 JavaScript 大整数例子。

## 先问五个能改变决定的问题

| 问题 | 对选型的影响 |
| --- | --- |
| ID 在哪里产生 | 插入数据库时生成，还是客户端、多个服务提前生成 |
| 唯一性覆盖哪里 | 单表、单业务，还是合并后的多个数据源 |
| 排序需要到什么程度 | 时间聚集、单生成器递增，还是跨节点的严格业务顺序 |
| 能维护哪些依赖 | 数据库分配、节点编号、时钟，或可靠随机源 |
| ID 如何存储和传输 | 64 位整数、128 位值、固定宽度文本，以及接口是否支持它们 |

例如，一个只有单库写入的管理后台，可以先用数据库自增主键。离线客户端要先创建对象、联网后再合并，则需要在没有中心发号服务时也能生成标识。两个场景的起点不同。

## 把常见方案放回它的条件里

| 方案 | 通常适合的需求 | 需要承担的条件 |
| --- | --- | --- |
| 数据库自增或序列 | 单一分配域内，插入或调用数据库时取号 | 依赖分配数据库，跨独立数据库需另行协调 |
| UUIDv4 | 各节点独立生成，接受 128 位值 | 可靠随机源；不按创建时间排序 |
| UUIDv7 | 独立生成并希望时间聚集，使用 UUID 格式 | 核对实现的计数器、并发和回拨行为 |
| Snowflake | 希望在本地生成紧凑的 64 位整数 | 安全分配节点编号，管理时钟与重启 |
| 号段 | 多服务共用整数空间，批量申请后在内存发号 | 维护分配数据库，接受跳号与批次间乱序 |
| ULID / KSUID | 希望得到带时间前缀的固定长度字符串 | 核对字符排序、时间精度和单调作用域 |

表中“独立生成”的随机方案依赖概率和随机源质量，不表示数学上绝无碰撞。数据库唯一约束仍然有用；各方案中“按时间聚集”的描述也不等于全局严格有序。

## 同一个订单可以有三种标识

| 字段 | 职责 | 示例 |
| --- | --- | --- |
| `id` | 数据库内部关联 | 自增整数，供订单明细外键引用 |
| `public_id` | API 和公开页面中的稳定标识 | UUID 字符串 |
| `request_key` | 识别一次创建操作的重复请求 | 客户端在第一次提交前生成并在重试时复用的键 |

它们可以分开，也可以在简单系统中合用一部分，但决定应来自查询和协议需求。

新生成的 UUID 只能区分两次生成动作。如果客户端第一次提交超时，重试时又生成一个新请求键，服务端仍会把它当成新订单。幂等需要围绕同一业务操作稳定地复用键，并检查这次请求的参数是否与第一次一致。

## 完整例子：重试仍然返回同一笔订单

下面的单用户演示把内部主键交给 SQLite，把公开 ID 交给 UUIDv4，再对请求键设置唯一约束。相同键和相同商品返回已有订单；相同键却换了商品则拒绝。

保存为 `orders_demo.py`，或下载[完整源码](/lueurs-sous-la-pluie/examples/id-generation/orders_demo.py)。

```python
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
```

运行：

```shell
python orders_demo.py
```

输出：

```text
internal ID: 1
public ID chars: 32
same order on retry: True
changed parameters rejected
order count: 1
```

`uuid.uuid4().hex` 使用 32 个十六进制字符，去掉连字符后仍然表示原来那个 UUID。它不自动变成一种更短位数的算法。

SQL 的 `ON CONFLICT(request_key) DO NOTHING` 只接住请求键冲突；如果公开 ID 的唯一约束失败，会明确报错，不会误认为找到了同一个业务请求。语义可对照 [SQLite UPSERT 文档](https://sqlite.org/lang_upsert.html)。先查询“没有订单”再插入也不够，因为两个并发请求可能同时查到不存在；最终需要数据库约束参与裁决。

这个示例只演示订单记录的创建。多用户系统应把幂等键限制在用户或租户范围，例如唯一约束 `(user_id, request_key)`，并比较数量、价格版本等所有会影响结果的参数。支付、扣库存和发消息还需要各自的事务与重试设计。

## 三个具体场景的起点

### 单库订单服务

可以从“内部整数主键 + 独立公开 ID”开始，先让数据库承担局部唯一约束。若订单确实要跨库提前发号，再评估号段或雪花，并把失联、重启和数据恢复纳入验证。

如果有人工核对的订单编号，比如带日期和校验位的显示编号，可以把它作为单独字段设计。它的长度、字符可读性和唯一性范围可能不同于数据库主键。

### 用户与公开个人页

若多端或多服务需要提前创建用户对象，可以考虑 UUID；若在单库完成注册，自增键也能满足内部关联。公开页面使用的标识需要稳定，并配合相应的访问权限检查。

随机 ID 能降低顺序枚举的便利，但**知道一个 ID 不应自动获得访问权**。只有某个用户有权查看订单，服务端才返回订单；ID 是否难猜和授权是否正确，是两项不同条件。

### 公开短链接

如果长度是核心限制，可以把短码当作另一个公开标识空间：明确字符表与长度，随机生成候选，依靠唯一约束检查冲突，冲突后有界重试。长度越短，可用空间越小，随着占用增加，重试和枚举风险都会变化。

对自增数进行 Base62 编码只改变表示方式，不会增加随机性；截取 UUID 的一小段则会缩小空间，需要重新估算碰撞。用户认证或找回密码链接应使用专门的安全令牌设计，包括有效期和使用次数。

## 64 位整数经过 JSON 时要保真

Python 可以准确保存一个很大的整数，但 JavaScript `Number` 能保证安全表示的整数上界是 `2^53 - 1`。这小于许多雪花 ID 的值域。依据见 [ECMAScript `Number.MAX_SAFE_INTEGER`](https://tc39.es/ecma262/multipage/numbers-and-dates.html#sec-number.max_safe_integer)。

在浏览器控制台或 Node.js 中运行：

```javascript
const broken = JSON.parse('{"id":9007199254740993}');
console.log(String(broken.id)); // 9007199254740992，已经失真

const preserved = JSON.parse('{"id":"9007199254740993"}');
console.log(preserved.id); // 9007199254740993
console.log((BigInt(preserved.id) + 1n).toString()); // 9007199254740994
```

需要用字符串传输时，从服务端序列化开始就保持字符串。客户端先把 JSON 数字解析成 `Number`，再转成字符串或 `BigInt`，无法找回丢失的位数。

Python 输出的写法可以是：

```python
import json

value = 9007199254740993
print(json.dumps({"id": str(value)}))
# {"id": "9007199254740993"}
```

数据库驱动、缓存和日志链路也应遵守同一协议。只修浏览器页面，仍可能在中间服务里发生截断。

## 用故障验证把选型落地

最终验证应覆盖方案实际依赖的条件：随机方案检查解析和冲突处理；雪花检查回拨、节点重复、序列耗尽与重启；号段检查并发领取、断库、号段耗尽及数据库恢复；接口检查往返传输后值是否完全相同。

性能比较则固定字段类型、索引、数据量和并发条件，记录吞吐和延迟分位数。一个发号函数在内存中的速度，无法代表插入整张业务表的速度。

先让标识承担清楚的职责，再选择满足这些条件的生成方式，后续扩展时就能看出究竟需要替换发号器、调整数据库字段，还是修改请求协议。
