---
title: 雪花算法：生成 ID，以及处理时钟回拨
image: ./images/snowflake-cover.webp
published: 2026-12-04
description: 从时间、节点和序列拼出 64 位 ID，用可运行的 Python 示例观察时钟回拨、序列耗尽、并发与重启边界。
tags: [ID 生成, Snowflake, Python]
category: 系统设计
slug: id-generation/snowflake
series: 唯一 ID 的生成与选择
seriesOrder: 2
---

订单服务希望在本地生成一个能放进数据库 `BIGINT` 的 ID，同时让较晚生成的 ID 大体更大。把时间直接当编号还不够：同一毫秒会有很多订单，多台机器也可能读到相同的时间。

雪花算法把一个问题拆成三部分：**时间区分不同毫秒，节点编号区分生成者，序列区分同一生成者在同一毫秒内的多个值**。真正需要设计的，是这些部分在时钟、并发和部署变化时如何继续满足唯一性。

本文用 **Python 3.12 及以上版本**实现一个可观察故障行为的教学版本，不需要第三方依赖。

## 先约定这一版的位布局

本文采用下面的布局，最高位保持为零：

```text
0 | 41 位时间差 | 10 位节点编号 | 12 位毫秒内序列
```

| 字段 | 范围 | 意义 |
| --- | --- | --- |
| 时间差 | `0` 到 `2^41 - 1` 毫秒 | 相对约定纪元的时间，跨度约 69.7 年 |
| 节点编号 | `0` 到 `1023` | 同一分配域里最多 1024 个不同编号 |
| 毫秒内序列 | `0` 到 `4095` | 每个节点在同一毫秒最多表示 4096 个值 |

Twitter 的[历史实现](https://github.com/twitter-archive/snowflake/blob/snowflake-2010/src/main/scala/com/twitter/service/snowflake/IdWorker.scala)把节点部分拆成 5 位数据中心和 5 位工作节点。本文合并为 10 位，便于观察；纪元也单独选为 `2024-01-01T00:00:00Z`。解析 ID 时必须使用与生成端相同的约定。

每毫秒 4096 个值是**编码容量上限**，不能直接当成 Python 实现的性能测试结果。改变序列位数会挤占其他字段，改变节点位数也会改变容量分配。

## 一条公式里包含三个承诺

```text
ID = ((now_ms - epoch_ms) << 22) | (node_id << 12) | sequence
```

左移给右侧字段留空间，按位或把各段拼起来。只要三个字段都在自己的位宽内，它们就不会相互覆盖。

唯一性的推理依赖以下条件：

1. 同一时间段内，不同的活跃生成者使用不同节点编号。
2. 同一生成者在同一毫秒不会重复使用序列值。
3. 时钟和进程生命周期不会让已经使用过的“时间 + 节点 + 序列”再次出现。

位运算只能完成拼接，不能替部署系统保证这三个条件。

## 完整例子：遇到异常时明确拒绝

为了让行为容易检查，示例采用两项策略：发现时钟回拨立即抛出异常；同一毫秒的序列耗尽也立即抛出异常，由调用方决定何时重试。这样不会在时钟冻结时无限自旋。

保存为 `snowflake_demo.py`，或下载[完整源码](/lueurs-sous-la-pluie/examples/id-generation/snowflake_demo.py)。

```python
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
```

运行：

```shell
python snowflake_demo.py
```

输出：

```text
IDs: 4194332672 4194332673
decoded: {'timestamp_ms': 1704067201000, 'node_id': 7, 'sequence': 0}
clock rollback rejected
next millisecond sequence: 0
```

示例把“当前时间”放在可修改的列表中，通过函数传给生成器。因此不需要修改操作系统时间，就能准确模拟回拨。实际使用时可以直接创建 `Snowflake(7)`，默认时钟来自 `time.time_ns()`。

`next_id()` 的锁保护的是“读时间、检查上次时间、选择序列、更新状态”这一整组操作。异常路径没有提前修改状态；恢复到安全时间之后，后续调用仍能继续检查。

## 四个故障，要分别处理

### 时钟回拨：同一个毫秒可能再次出现

假设节点 7 在 `T` 毫秒已经生成序列 `0`，随后时钟退回 `T - 1`。如果直接把序列清零，那么时钟再次走到 `T` 时就可能重用旧值。

常见处理方式各有代价：

| 策略 | 需要承担的代价 |
| --- | --- |
| 立即拒绝生成 | 一段时间内请求失败，需要明确错误和恢复路径 |
| 等待时钟追上 | 增加延迟，必须设等待上限与取消机制 |
| 继续使用逻辑时间 | ID 中的时间可能领先真实时间，需要管理逻辑时间和序列溢出 |

本文选择第一种。调用方应识别异常，触发监控并按服务策略处理；持续快速重试不会修好时钟。

### 序列耗尽：不能直接绕回零

用同一个假时钟连续调用 4096 次，可以得到 `0` 到 `4095`。第 4097 次必须等到新的毫秒、推进受控逻辑时间，或者拒绝生成。直接对序列取模后返回，会重复第一个 ID。

在示例基础上可以执行以下验证：

```python
from snowflake_demo import EPOCH_MS, SequenceExhausted, Snowflake

clock = [EPOCH_MS + 2000]
generator = Snowflake(9, lambda: clock[0])
values = [generator.next_id() for _ in range(4096)]
print(len(set(values)))  # 4096
try:
    generator.next_id()
except SequenceExhausted:
    print("full")
clock[0] += 1
print(generator.next_id() > values[-1])  # True
```

### 节点编号重复：进程内的锁帮不上忙

两份 `Snowflake(7)` 对象有各自的锁、时间和序列状态。同一毫秒第一次生成时，两者都会使用序列 `0`，得到相同的值。多进程服务中“一台机器一个编号”也可能不够，因为同一机器上有多个独立生成者。

节点编号可以来自静态配置、统一分配服务或带租约的注册机制。采用租约时，需要保证失去租约的旧进程停止发号，并考虑暂停后恢复的旧进程；只有注册成功时不重复，还不足以覆盖整个运行期。

### 重启：清空内存不等于清空历史

同一节点在同一毫秒重启，或者时钟回到进程之前用过的时间，新对象不知道旧对象已经发过哪些序列。示例的 `_last_ms` 只保存在内存中，因而**不提供跨重启的唯一性保证**。

生产系统需要补充持久化高水位、重启等待或安全的节点编号复用协议等机制，并把数据库故障切换、虚拟机快照恢复和进程分叉放进验证范围。

## 时间靠前，不代表业务严格有序

在一个没有回拨、状态持续保留的生成器里，成功生成的 ID 会递增。但多个节点的时钟可能有偏差，同一毫秒还会先比较节点编号，所以跨节点的大小关系不等于调用先后。

事务提交、消息送达和支付完成也可能晚于 ID 分配。需要按支付顺序处理订单时，应使用支付事件的时间与业务顺序机制；查询创建时间时保留 `created_at` 字段。

另一个常见边界是 JSON。Python 整数可以准确表示这些值，浏览器中的 JavaScript `Number` 却无法精确表示所有 64 位整数。接口可以统一输出十进制字符串，具体例子见[ID 场景选型](../choosing/)。

雪花适合愿意管理节点编号和时钟、同时需要紧凑整数 ID 的系统。如果希望由数据库先把不同数字范围分给各个实例，可以继续看[号段模式](../segments/)；希望各实例独立生成较长 ID，则可以对照 [UUID](../uuid/)。
