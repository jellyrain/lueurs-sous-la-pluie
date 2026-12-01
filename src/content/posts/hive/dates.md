---
title: Hive：转换日期时间并计算时间区间
image: ./images/dates-cover.webp
published: 2026-12-01
description: 转换时间戳和日期，计算日期差、月份边界，并检查时区及格式模式。
tags: [Hive, Hadoop]
category: Hive
slug: hive/dates
series: Hive 函数与窗口分析
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DQL/%E5%87%BD%E6%95%B0/%E6%97%A5%E6%9C%9F%E5%87%BD%E6%95%B0/
---

同一个时间戳在不同时区可能落到不同日期。日期计算前先确定输入是秒、毫秒还是文本，再明确会话时区和格式模式，避免日报边界偏移。

## 时间戳先分清秒与毫秒

本篇固定 Hive 3.1.2。该版本下面两个 STRING 重载的实现显式使用 UTC，不能直接套用较新手册中的会话时区描述，也不能期待设置 hive.local.time.zone 就改变它们：

```sql
SELECT from_unixtime(1590000000,'yyyy-MM-dd HH:mm:ss') AS local_text,
       unix_timestamp('2020-05-20 18:40:00','yyyy-MM-dd HH:mm:ss') AS seconds;
```

结果为 `2020-05-20 18:40:00` 和 `1590000000`。epoch 秒表示从 UTC 起点算的同一个时间点，不因为时区而变成另一个计数。需要地区时间时应使用显式的 from_utc_timestamp/to_utc_timestamp，并按当前版本的输入类型核对，不能在文本上直接加减小时代替所有时区规则。

来自毫秒字段时，先明确需要如何处理小数部分，再转换成秒，不能把 13 位毫秒数直接传给期望秒的 from_unixtime。

## 字符串解析、格式化与当前时间

```sql
SELECT unix_timestamp('2020-05-20 18:40:00') AS default_parse,
       unix_timestamp('20200520 18:40:00','yyyyMMdd HH:mm:ss') AS explicit_parse,
       to_date('2020-05-21 02:40:00') AS day_only,
       date_format('2020-05-21','MM.dd') AS month_day;
```

前两项为同一秒值，后两项为 DATE `2020-05-21` 与字符串 `05.21`。格式中的 `MM` 是月，`mm` 是分钟；全部冒号、引号都使用半角字符。解析失败可能返回 NULL，不能把 NULL 当作 epoch=0。

```sql
SELECT current_date, current_timestamp, unix_timestamp();
```

结果随查询启动时间等条件变化。3.1.2 的无参 unix_timestamp 在初始化时取查询的当前时间，不能把它说成每行重新取系统时间；该无参重载已弃用，优先使用 current_timestamp，并在需要秒值时显式转换。

## 提取年月日与时间部分

| 表达式 | 结果 |
| --- | --- |
| `year('2020-05-21 02:40:00')` | 2020 |
| `month('2020-05-21 02:40:00')` | 5 |
| `day('2020-05-21 02:40:00')` | 21 |
| `hour('2020-05-21 02:40:00')` | 2 |
| `minute('2020-05-21 02:40:00')` | 40 |
| `second('2020-05-21 02:40:00')` | 0 |
| `weekofyear('2020-05-21')` | 21 |
| `dayofweek('2020-05-21')` | 5，周日=1、周六=7 |

weekofyear 是周序号，年初年末的归属规则要与报表定义一致，不能把它简单当作一年中的天数除以 7。

## 天与月份使用各自的函数

```sql
SELECT datediff('2020-05-21','2020-01-01') AS days,
       date_add('2020-05-21',10) AS later,
       date_sub('2020-05-21',10) AS earlier,
       add_months('2020-01-31',1) AS next_month,
       last_day('2020-02-10') AS month_end,
       next_day('2020-05-21','SU') AS next_sunday,
       months_between('2020-05-21','2020-04-21') AS months;
```

结果依次为 `141、2020-05-31、2020-05-11、2020-02-29、2020-02-29、2020-05-24、1.0`。

| 函数 | Hive 3.1.2 的主要返回类型与边界 |
| --- | --- |
| to_date / date_add / date_sub | DATE，不沿用更早版本的 STRING 描述 |
| datediff | INT，结束日期减开始日期的天数 |
| add_months | STRING，按输入日期增加月份并处理月末 |
| last_day | STRING，所在月最后一天 |
| next_day | STRING，严格在给定日期之后的下一个指定星期 |
| months_between | DOUBLE，非整月可能依据月末和 31 天规则给出分数 |
| date_format | STRING，格式化展示 |

月份不是固定 30 天，months_between 也不是所有情形都等于天数差除以 30。需要保留时间部分或时区时，先检查当前版本函数限制，再决定使用日期、timestamp 或数值运算。

函数语义见 [Hive UDF 日期函数](https://hive.apache.org/docs/latest/language/languagemanual-udf/)；本文时区与无参行为以 [UDFFromUnixTime 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/UDFFromUnixTime.java)、[GenericUDFToUnixTimeStamp 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDFToUnixTimeStamp.java)和 [GenericUDFUnixTimeStamp 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDFUnixTimeStamp.java)为准。
