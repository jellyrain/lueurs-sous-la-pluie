---
title: Hive：计算数值并处理条件与空值
image: ./images/numbers-conditions-cover.webp
published: 2026-12-01
description: 使用数值函数、CASE、IF 与 COALESCE，明确取整、精度和 NULL 的影响。
tags: [Hive, Hadoop]
category: Hive
slug: hive/numbers-conditions
series: Hive 函数与窗口分析
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DQL/%E5%87%BD%E6%95%B0/%E6%95%B0%E5%80%BC%E8%AE%A1%E7%AE%97/
---

金额计算和状态分类经常出现在同一条查询中。数值类型、舍入方式和 NULL 会一起影响结果，所以先确认字段类型，再编写计算和条件表达式。

## 先确认数值类型

本篇按 Hive 3.1.2。SQL 的整数字面量、DECIMAL 与 DOUBLE 可能选择不同函数重载；表里的结果描述数值含义，不承诺所有客户端输出完全相同的小数格式。

```sql
SELECT round(cast(3.1415926 AS double)) AS nearest,
       round(cast(3.1415926 AS double),4) AS four_places,
       floor(-1.2) AS lower,
       ceil(-1.2) AS upper,
       ceiling(3.1) AS upper_alias;
```

结果数值为 `3、3.1416、-2、-1、4`。floor、ceil、ceiling 在此使用单参数，不能把 round 的第二个精度参数照搬给它们。DOUBLE 的 round 重载返回 DOUBLE，DECIMAL 的重载另有精度规则；floor/ceil 也要按具体输入类型核对返回类型。

金额优先使用有明确精度的 DECIMAL，而不是依赖二进制浮点数每次都得到期望的十进制边界。

## 数值函数速查

下列表达式可放在 `SELECT 表达式;` 中分别运行。

| 表达式 | 结果或含义 |
| --- | --- |
| `rand()` / `rand(100)` | `[0,1)` 的 DOUBLE 随机数 |
| `exp(2)` | e 的二次方，约 7.389 |
| `log10(100)` | 2 |
| `log2(8)` | 3 |
| `log(2,1024)` | 10，先底数后真数 |
| `pow(2,5)` | 32 |
| `power(2,10)` | 1024，与 pow 同类 |
| `sqrt(100)` | 10 |
| `abs(-1)` | 1 |
| `pmod(9,4)` | 1 |
| `pmod(-9,4)` | 3，正除数下的正模 |
| `positive(-1)` | -1，返回原数 |
| `negative(-1)` | 1，取相反数 |
| `sin(0.8)` | 约 0.7173560909 |
| `asin(0.7173560908995228)` | 约 0.8 |
| `cos(0.8)` | 约 0.6967067093 |
| `acos(0.6967067093471654)` | 约 0.8 |

三角函数使用弧度。对数、平方根和反三角函数有输入范围要求，应检查无效值的实际结果；不要把反正弦示例误写成再次调用 sin。

固定种子适合复现一定执行条件下的随机序列，但分布式任务划分和行顺序变化后，不能保证每条业务记录仍取得同一随机值。

## 进制与字节转换

```sql
SELECT bin(7) AS binary_text,
       hex(17) AS integer_hex,
       hex('abc') AS string_hex,
       cast(unhex('616263') AS string) AS restored,
       conv('17',10,2) AS base2,
       conv('17',10,16) AS base16;
```

结果为 `111、11、616263、abc、10001、11`。bin/hex/conv 返回文本，unhex 返回 BINARY，不是“反转字符串”；示例显式转换回来才显示 abc。hex 处理整数与处理字符串的语义不同。

## 条件与空值

```sql
SELECT if(1=2,100,200) AS choice,
       coalesce(cast(NULL AS int),100,50) AS first_value,
       CASE 100 WHEN 50 THEN 'tom' WHEN 100 THEN 'jack' ELSE 'mary' END AS simple_case,
       CASE WHEN 1=2 THEN 'tom' WHEN 2=2 THEN 'jack' ELSE 'mary' END AS searched_case;
```

结果为 `200、100、jack、jack`。IF 的条件为 true 时取第二参数，否则取第三参数；COALESCE 取第一个非 NULL 值，所有参数都为 NULL 时返回 NULL。

各分支需要可兼容的类型，混合字符串和数字可能触发不期望的隐式转换。简单 CASE 用相等比较，不能用 `WHEN NULL` 判断空值；应写 `CASE WHEN x IS NULL THEN ...`。没有 ELSE 且未命中时结果为 NULL。

函数签名见 [Hive UDF](https://hive.apache.org/docs/latest/language/languagemanual-udf/)和 [Hive 3.1.2 函数源码](https://github.com/apache/hive/tree/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf)。
