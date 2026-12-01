---
title: Hive：选择列、筛选行与限制结果
image: ./images/queries-cover.webp
published: 2026-12-01
description: 用一组订单数据练习 SELECT、WHERE、别名、去重与 LIMIT，正确处理 NULL。
tags: [Hive, Hadoop]
category: Hive
slug: hive/queries
series: Hive 查询与分析
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DQL/select/
---

一张表里有很多行列，查询通常先确定数据来源，再选择列和筛选条件。本文使用同一组订单数据，让每条 SQL 都有明确输入和结果，并说明 NULL、模式匹配和结果顺序的边界。

## 准备五行可核对的数据

本篇使用 Hive 3.1.2。临时表只在当前会话可见，示例结果均根据下面五行推导：

```sql
CREATE TEMPORARY TABLE query_orders (
  id INT, region STRING, amount INT, status STRING
) STORED AS ORC;
INSERT INTO query_orders VALUES
  (1,'east',10,'paid'),
  (2,'east',20,'paid'),
  (3,'west',NULL,'new'),
  (4,'west',5,'cancelled'),
  (5,NULL,30,'paid');
```

## 从来源表选择列

```sql
SELECT o.id AS order_id, o.amount * 2 AS doubled
FROM query_orders o
WHERE o.status='paid' AND o.amount BETWEEN 10 AND 20
ORDER BY order_id
LIMIT 10;
```

输出为 `(1,20)`、`(2,40)`。FROM 给出数据来源，WHERE 选择行，SELECT 计算要展示的列；这是理解查询的逻辑顺序，实际优化器可以重排等价操作。表别名用来消除多表同名列歧义，列别名用来命名输出，不应假定 WHERE 能引用当前 SELECT 刚定义的别名。

```sql
SELECT DISTINCT region FROM query_orders;
```

结果集合是 east、west 和 NULL；没有 ORDER BY，不承诺显示顺序。DISTINCT 去重整个选择列组合，不是只去掉某一列的重复并随意保留其他列。

## 比较、范围和模式匹配

| 表达式 | 解释 |
| --- | --- |
| `amount >= 10` | 数值比较 |
| `amount BETWEEN 10 AND 20` | 包含两端 |
| `region IN ('east','west')` | 枚举匹配 |
| `region LIKE 'e%'` | `%` 匹配任意长度，`_` 匹配一个字符 |
| `region RLIKE '^e[a-z]+$'` | Java 正则匹配，必要时显式锚定 |
| `NOT (status='cancelled')` | 逻辑否定，NULL 仍须单独考虑 |

AND 比 OR 优先，混用时加括号明确意图。例如 `(region='east' OR region='west') AND amount>=10` 与省略括号的表达式可能返回不同数据。

Hive 3.1.2 不能把 `x > ANY(子查询)`、`x > ALL(子查询)` 当作通用受支持语法；它们与该版本可用的 LIKE ANY/ALL 不是同一类表达式。需要量化比较时，可按目标语义改写为 EXISTS 或经过 NULL 边界分析的聚合。

## NULL 使用三值逻辑

```sql
SELECT id FROM query_orders WHERE region IS NULL;
SELECT id FROM query_orders WHERE amount IS NOT NULL ORDER BY id;
SELECT id FROM query_orders WHERE region <=> NULL;
```

第一、第三条返回 id=5；第二条返回 1、2、4、5。`=`、`<>` 与 NULL 比较通常得到 unknown，WHERE 只保留 true。`<=>` 是 NULL 安全相等，两个 NULL 比较为 true。

`NOT IN` 的集合包含 NULL 时尤其容易出错：没有匹配值也可能因为 unknown 而被过滤。不要把 NULL 当成空串、零或任意一个普通值，必要时使用明确的 EXISTS/NOT EXISTS 规则。

## 限制数量还要确定顺序

```sql
SELECT id, amount FROM query_orders
WHERE amount IS NOT NULL
ORDER BY amount DESC, id ASC
LIMIT 2;
```

输出是 `(5,30)`、`(2,20)`。LIMIT 只限制数量，单独使用不会保证拿到“最新”“最大”或同一批行；排序键重复时加稳定的次级键。

语法见 [Hive Select](https://hive.apache.org/docs/latest/language/languagemanual-select/)和 [Hive Operators](https://hive.apache.org/docs/latest/language/languagemanual-operators/)。版本差异以 [Hive 3.1.2 解析器源码](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/parse/HiveParser.g)为准。
