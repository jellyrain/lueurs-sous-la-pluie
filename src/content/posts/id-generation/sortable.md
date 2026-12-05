---
title: ULID 与 KSUID：让字符串 ID 按时间排序
image: ./images/sortable-cover.webp
published: 2026-12-04
description: 用 Python 生成并解析 ULID 和 KSUID，理解时间前缀、固定宽度编码、同一时刻的排序限制与溢出检查。
tags: [ID 生成, ULID, KSUID, Python]
category: 系统设计
slug: id-generation/sortable
series: 唯一 ID 的生成与选择
seriesOrder: 4
---

给日志文件、上传任务或公开链接分配 ID 时，字符串往往比长整数更方便传输。若 ID 前面带着时间，文件列表也容易把时间相近的条目排在一起。

ULID 与 KSUID 都采用“时间在前、随机数据在后”的思路，再把二进制值编码成固定长度字符串。它们值得一起看，因为**时间精度、随机空间和字符顺序**都会影响最终行为。

本文使用 **Python 3.12 及以上版本**，通过标准库实现可运行的编码与解析示例，不依赖某个第三方包的默认选项。

## 先把结构放在一起比较

| 项目 | ULID | KSUID |
| --- | --- | --- |
| 二进制长度 | 128 位，16 字节 | 160 位，20 字节 |
| 时间部分 | 48 位 Unix 毫秒时间 | 32 位相对时间，精度为秒 |
| 随机部分 | 80 位 | 128 位 |
| 文本编码 | Crockford Base32 | Base62 |
| 文本长度 | 26 字符 | 27 字符 |

ULID 的结构、编码和排序条件见[规范](https://github.com/ulid/spec#specification)。KSUID 的字段和字符串长度可对照[官方实现](https://github.com/segmentio/ksuid/blob/master/ksuid.go)：它的时间基准为 Unix 秒数 `1400000000`，也就是 `2014-05-13T16:53:20Z`，不是 Unix 纪元本身。

ULID 的 Base32 字母表去掉了容易混淆的字母；KSUID 的 Base62 同时包含大小写。两个格式都需要保留规定的字符顺序，特别是 KSUID，随手转成小写就改变了原值。

## 时间相近，如何变成排序相近

假设一个简化 ID 由两位时间和两位后缀组成：

```text
时间 12，后缀 99 → 1299
时间 13，后缀 00 → 1300
```

高位时间不同，后缀再大也无法越过下一个时间桶。但如果两次都在时间 `12`，生成的后缀依次是 `99` 和 `01`，第二个 ID 就会排在第一个前面。

因此，普通 ULID 在**同一毫秒内**的随机后缀不保证生成顺序，普通 KSUID 的这个时间窗口是**同一秒内**。跨机器的时钟偏差也会影响时间前缀。按 ID 排序能聚集相近时间的值，不会自动获得跨节点的精确事件顺序。

固定宽度同样重要。十进制字符串 `"10"` 在字典序中排在 `"2"` 前面；补成同宽的 `"10"`、`"02"` 后，比较才能对应数值顺序。本例编码函数会在左侧补零，直到满足规定长度。

## 完整例子：生成、排序与解析

保存为 `sortable_demo.py`，或下载[完整源码](/lueurs-sous-la-pluie/examples/id-generation/sortable_demo.py)。这是采用随机后缀的教学实现，没有实现单调工厂；示例中的固定后缀用于精确展示排序差异。

```python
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
```

运行：

```shell
python sortable_demo.py
```

输出：

```text
ULID length: 26
KSUID length: 27
different milliseconds ordered: True
same millisecond generation order preserved: False
ULID timestamp: 1704067200000
KSUID timestamp: 1400000001
```

`first` 和 `second` 的时间相同，后缀分别为 `9` 和 `1`，因此第二个值更小。`later` 的时间增加了 1 毫秒，即使后缀变成零，也比 `first` 大。

自己按当前时间试一次时，省略 `entropy`，让函数使用随机源：

```python
import time
from sortable_demo import ksuid_at, ulid_at

print(ulid_at(time.time_ns() // 1_000_000))
print(ksuid_at(time.time_ns() // 1_000_000_000))
```

这两行每次输出不同。固定后缀只适用于测试，不能留在正式发号路径里。

## 解析器为什么要检查位数

26 个 Base32 字符有能力表达 130 位信息，而 ULID 的值只有 128 位。检查长度和字符表仍然不够：`8` 开头的某些 26 字符串，在字符上完全合法，却已经超出 ULID 的值域。

示例解析器会在解码后检查 `value < 2^128`，而不是静默截掉高位。ULID 的最大规范值是 `7ZZZZZZZZZZZZZZZZZZZZZZZZZ`；规范明确要求拒绝溢出的值。见 [ULID 溢出检查](https://github.com/ulid/spec#overflow-errors-when-parsing-base32-strings)。

本例 ULID 解析器只接受大写规范形式，KSUID 严格区分大小写。实际接口如果允许 ULID 小写输入，应先根据约定规范化，再解析和保存，避免同一个值在缓存键或 URL 中出现多份文本写法。

KSUID 也有同类边界：27 个 Base62 字符能表达的范围比 160 位更大，仍然需要检查上界；时间部分还必须落在其纪元之后的 32 位秒数范围内。Python 整数不会自动溢出，字段约束需要由代码主动执行。

## 单调工厂能改善哪一段顺序

ULID 的单调生成方式会在同一毫秒内递增后缀，从而维持一个生成器中的顺序。实现需要保留上次时间和后缀，并处理后缀溢出、并发调用与时钟回拨。本文的随机实现没有这些状态。

两个进程各自创建一个单调工厂，它们仍然没有共同的计数器，也没有共同确认的先后关系。“单调”必须说明作用域：一个对象、一个进程，还是一个经过协调的服务。

随机碰撞的估算也应按时间桶进行：普通 ULID 在同一毫秒内比较 80 位随机空间，普通 KSUID 在同一秒内比较 128 位随机空间。不能把完整 ID 的位数直接当成全部随机位数。

## 存储时保留比较语义

使用字符串存储时，应确认数据库排序规则按规定的字符顺序比较。ULID 的规范大写形式可以按 ASCII 字典序排列；KSUID 的大小写都参与编码，忽略大小写的排序规则和唯一约束可能改变语义。

使用二进制存储时，按规定的大端字段顺序保存：时间在前，随机部分在后。这样能避免为文本额外保存字符，但接口仍需要编码和解析。

时间型 ID 中的时间可被解析，公开展示前应评估是否接受这一信息；业务创建时间仍应有独立字段。如果你已经使用原生 UUID 字段，又希望获得时间局部性，可以先比较 [UUIDv7](../uuid/)；ULID 和 KSUID 的价值还包括它们各自的文本格式及已有生态。

如何把这些条件落到订单、用户和公开链接上，见[下一篇场景选型](../choosing/)。
