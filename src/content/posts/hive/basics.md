---
title: Hive：从表结构理解离线数据查询
image: ./images/basics-cover.webp
published: 2026-12-01
description: 理解 Hive 表、元数据与执行引擎，认识基本类型、集合类型和类型转换。
tags: [Hive, Hadoop]
category: Hive
slug: hive/basics
series: Hive 入门与数据管理
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/Hive%E6%A6%82%E8%BF%B0/
---

文件已经放在 HDFS 上，怎样用 SQL 查询其中的数据？Hive 用元数据描述文件和列，再把查询交给执行引擎处理。表结构决定数据如何被解释，也决定后续查询能使用哪些表达式。

## 表把文件解释为列

本文按 Hive 3.1.2 说明。Hive 的元数据描述数据库、表、列、分区、存储位置和序列化格式；文件本身则保存在配置的文件系统中。

![SQL、表元数据与文件之间的关系](./images/basics-803e01da91.png)

运行 SQL 时，Hive 解析并优化查询，选择相应执行路径。3.1.2 可配置 mr、tez、spark 等执行引擎；部分简单查询还可以通过 Fetch 完成。因此不能把每条 Hive SQL 都等同于一个 MapReduce 作业。

![Hive 的客户端、元数据与执行组件](./images/basics-68b19eee78.png)

![查询计划交给执行层的过程](./images/basics-db45c24a59.png)

本系列以 Hadoop 3.1.3、Java 8、Hive 3.1.2 的非事务实验表为主，涉及 MapReduce 参数时明确使用 mr 引擎。生产中的引擎和事务表限制应分别核对，不能把默认安装环境概括为所有 Hive。

## 为什么适合离线分析

Hive 便于对大量文件进行扫描、连接与聚合，但交互延迟受文件布局、计划与执行引擎影响。它和关系数据库都使用表和 SQL，不能用“数据库只能处理小数据”来区分二者。

分区裁剪、列裁剪、ORC 统计和索引结构可减少扫描，不是所有查询都必然扫描完整文件。支持的 UPDATE、DELETE、MERGE 等还取决于 ACID 与表配置；本系列非事务 TextFile 示例不承诺任意行更新。

## 常用类型

| 类型 | 例子与注意点 |
| --- | --- |
| TINYINT / SMALLINT / INT / BIGINT | 不同范围的整数，转换需考虑溢出 |
| FLOAT / DOUBLE | 浮点近似值，不适合直接代表精确金额 |
| DECIMAL(p,s) | 指定精度和小数位的十进制数 |
| BOOLEAN | true、false、NULL |
| STRING / VARCHAR(n) / CHAR(n) | 变长或定长文本，限制与编码及实现相关 |
| BINARY | 字节序列 |
| DATE / TIMESTAMP | 日期与日期时间，注意转换和时区 |
| ARRAY<T> | 同类型元素序列，索引从 0 开始 |
| MAP<K,V> | 根据键取值，不具有“最后元素”的顺序语义 |
| STRUCT<字段:类型,...> | 有名字的字段集合 |

使用半角拼写 `SMALLINT`。STRING 的实现大小限制不能简单换算成同样数量的字符。

## 一个可以直接运行的集合示例

```sql
WITH sample AS (
  SELECT array('tea', 'coffee') AS drinks,
         map('first', 10, 'last', 20) AS scores,
         named_struct('name', 'rain', 'age', 18) AS person
)
SELECT drinks[0], scores['last'], person.name FROM sample;
```

结果为 `tea、20、rain`。`scores['last']` 是查找字符串键 last，不是取 map 的最后一项。

## 显式转换并检查结果

```sql
SELECT cast('12.50' AS decimal(10,2)) AS amount,
       cast('bad' AS int) AS invalid_number,
       cast('2026-12-01' AS date) AS report_day;
```

结果分别为 `12.50、NULL、2026-12-01`。隐式转换有兼容规则，但不应依靠它悄悄修正任意输入；无效数据先统计再处理。更多类型与转换规则见 [Hive Data Types](https://hive.apache.org/docs/latest/language/languagemanual-types/)；执行引擎的版本定义见 [HiveConf 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/common/src/java/org/apache/hadoop/hive/conf/HiveConf.java)。
