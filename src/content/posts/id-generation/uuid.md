---
title: UUID：从随机生成到时间有序
image: ./images/uuid-cover.webp
published: 2026-12-04
description: 用 Python 理解 UUIDv4 与 UUIDv7 的结构、碰撞概率和存储方式，分清随机唯一、时间排序与严格递增。
tags: [ID 生成, UUID, Python]
category: 系统设计
slug: id-generation/uuid
series: 唯一 ID 的生成与选择
seriesOrder: 1
---

订单服务开了三个实例，每个实例都从 `1` 开始编号，合并数据时很快就会遇到重复主键。一个自然的想法是：让各个实例独立生成足够长的随机编号，省去每次向同一个地方申请号码的过程。

UUID 是这条思路里很常见的选择。不过，UUID 有多个版本，其中既有随机生成的，也有根据名称计算的，还有把时间放在前面的。选型时需要同时看**生成规则、唯一性的条件、排序行为和存储成本**。

本文完整示例使用 **Python 3.12 及以上版本**，只依赖标准库。Python 3.14 新增的 `uuid.uuid7()` 另行说明。

## 先分清一个值和它的写法

UUID 是一个 **128 位，也就是 16 字节的值**。常见字符串写成五组十六进制数字：

```text
018cc251-f400-7000-8000-000000000000
-------- ---- ---- ---- ------------
   8      4    4    4        12
```

一共 32 个十六进制字符，加上 4 个连字符，得到 36 个字符。连字符方便阅读，不增加随机性；去掉连字符也不会缩小这个值本身所需的二进制位数。

同一个 UUID 可以表示为字符串、整数或 16 字节二进制数据。设计接口时可以使用规范字符串，设计数据库字段时则应结合数据库支持的类型。比如 PostgreSQL 有专门的 [`uuid` 类型](https://www.postgresql.org/docs/18/datatype-uuid.html)，无需把 UUID 一律存成 36 字符文本。

## UUIDv4：把唯一性建立在随机空间上

UUIDv4 中有 4 位版本标识和 2 位变体标识，其余 **122 位用于随机数据**。结构由 [RFC 9562 §5.4](https://www.rfc-editor.org/rfc/rfc9562.html#section-5.4) 定义。

```python
import uuid

order_id = uuid.uuid4()
print(order_id)
print(order_id.version)     # 4
print(len(order_id.bytes))  # 16
```

各个实例可以独立调用它，部署时不需要先分配机器编号。这个便利建立在随机源足够可靠、实现正确的前提下。把固定种子的伪随机数生成器复制到多台机器，会破坏原来的假设。

### “空间很大”如何换算成碰撞概率

假设每个值独立且均匀地落在大小为 `N` 的空间中，生成 `n` 个值，至少发生一次碰撞的概率近似为：

```text
p ≈ 1 - exp(-n(n - 1) / (2N))

当概率很小时：p ≈ n(n - 1) / (2N)
UUIDv4：N = 2^122
```

生成十亿个 UUIDv4，代入第二个式子约为 `9.40 × 10^-20`。这里计算的是**这一批值中任意两个发生碰撞的概率**，不是某一次生成“必然不重复”的证明，也不能套用到随机源失效的情况。

数据库仍应保留唯一约束。它能把意外冲突变成明确失败，也能挡住应用错误地重复提交同一个 ID。处理冲突时要区分“随机 ID 碰撞”和“同一业务请求重试”，后一种情况通常应该返回已有结果。

## UUIDv7：把毫秒时间放在前面

UUIDv4 不包含生成时间，按数值排序不会得到创建顺序。UUIDv7 在高位放入 Unix 毫秒时间戳，适合需要时间局部性的场景：

```text
48 位毫秒时间 | 4 位版本 0111 | 12 位 rand_a | 2 位变体 10 | 62 位 rand_b
```

版本和变体之外的 74 位可以承载随机数据；规范还允许在其中安排计数器等机制，改善同一毫秒内的单调性。**v7 的位格式不等于所有实现都提供同一种排序保证。** 具体规则见 [RFC 9562 §5.7](https://www.rfc-editor.org/rfc/rfc9562.html#section-5.7)。

如果两个值的毫秒时间不同，按 UUID 数值比较时，时间部分先决定大小。如果它们处于同一毫秒，而后缀完全随机，则后生成的值也可能更小。

多个进程各自维护计数器，也无法直接得到跨进程的严格生成顺序。机器时钟有偏差或发生回拨时，ID 中记录的时间也不能代替业务上的提交顺序。

### Python 3.14 的标准库接口

Python 3.14 起可以直接生成 UUIDv7：

```python
# 仅适用于 Python 3.14 及以上版本。
import uuid

order_id = uuid.uuid7()
print(order_id.version)  # 7
print(order_id.time)     # UUID 内记录的 Unix 毫秒时间
```

Python 文档说明，这个接口采用 48 位时间戳和 42 位计数器，以支持同一毫秒内的单调生成。该特性属于这个接口的实现约定，不能推广为任意语言、任意进程组合下的全局保证。参见 [Python `uuid.uuid7()` 文档](https://docs.python.org/3.14/library/uuid.html#uuid.uuid7)。

## 完整示例：生成、拆开，再还原

下面的 `uuid7_at()` 用来观察字段如何拼接，采用随机后缀，**没有维护单调计数器或处理时钟回拨**。它可以在 Python 3.12 运行；实际项目应优先选择具有明确并发和时钟行为的成熟实现。

保存为 `uuid_demo.py`，或下载[完整源码](/lueurs-sous-la-pluie/examples/id-generation/uuid_demo.py)。不要将文件命名为 `uuid.py`，否则会遮住标准库模块。

```python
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
```

运行：

```shell
python uuid_demo.py
```

输出：

```text
v4 version: 4
binary bytes: 16
text chars: 36
round trip: True
v7: 018cc251-f400-7000-8000-000000000000
UTC: 2024-01-01T00:00:00+00:00
v4 collision probability: 9.40e-20
```

其中固定的 `entropy=0` 只用于得到可复现输出。实际生成时省略这个参数，让函数调用 [`secrets.randbits()`](https://docs.python.org/3.12/library/secrets.html#secrets.randbits) 获取随机数据；同一时间戳配上同一个固定后缀，会得到完全相同的 UUID。

位运算可以沿着构造式逐项检查：时间戳左移 80 位，给后面的字段留空间；`7 << 76` 放入版本；`2 << 62` 放入二进制 `10` 的变体。解析时右移 80 位，就能取回高位时间戳。

## 放进数据库时，还需要决定什么

| 问题 | 实际需要检查的内容 |
| --- | --- |
| 字段有多宽 | 128 位 UUID、64 位整数与文本存储的开销不同 |
| 按什么比较 | 原生 UUID、规范文本和自定义字节顺序需要确认比较语义 |
| 写入分布如何 | 随机主键与时间靠近的主键，在 B-tree 索引上可能有不同的缓存局部性 |
| 查询依赖什么时间 | `created_at`、支付时间、提交时间应使用独立字段 |
| 接口接收什么格式 | 解析后统一输出规范形式，避免把大小写或连字符差异当成不同身份 |

UUIDv7 给出了更有利于时间聚集的值布局，但数据库吞吐还受索引数量、页大小、并发写入和硬件影响。比较 v4 与 v7 时，应固定相同字段类型、数据量和索引，再测真实工作负载。

名称型 UUID 则解决另一类问题：例如 v5 根据“命名空间 + 名称”得到确定结果，相同输入会得到相同值。它适合稳定映射，生成独立订单时仍需要每笔订单不同的输入。

当你需要各节点独立生成 ID，能够接受 128 位宽度时，UUID 很方便；需要把 ID 控制在一个 64 位整数中，可以继续看[雪花算法](../snowflake/)。几种方案的取舍放在[场景选型](../choosing/)中比较。
