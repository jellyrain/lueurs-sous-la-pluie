---
title: Hive：展开数组并关联原始记录
image: ./images/explode-cover.webp
published: 2026-12-01
description: 通过 explode、LATERAL VIEW 与 OUTER 展开集合，理解展开后行数的变化。
tags: [Hive, Hadoop]
category: Hive
slug: hive/explode
series: Hive 函数与窗口分析
seriesOrder: 5
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DQL/%E5%87%BD%E6%95%B0/%E7%82%B8%E8%A3%82%E5%87%BD%E6%95%B0/
---

一行订单包含多个标签时，需要把数组展开成多行才能按标签统计。展开会改变行数，空数组和多个集合一起展开时尤其要先检查语义。

## 将一行中的集合展开成多行

在 Hive 3.1.2 中，explode 是表生成函数，输出零到多行。用 LATERAL VIEW 将生成结果与原始行关联：

```sql
WITH source AS (
  SELECT 1 AS id, array('hadoop','hive') AS tags
  UNION ALL
  SELECT 2 AS id, split(cast(NULL AS string),',') AS tags
)
SELECT s.id, e.tag
FROM source s
LATERAL VIEW explode(s.tags) e AS tag;
```

普通展开只得到 `(1,hadoop)`、`(1,hive)`。id=2 的 NULL 数组不产生展开行。

## OUTER 保留没有展开结果的原始行

```sql
WITH source AS (
  SELECT 1 AS id, array('hadoop','hive') AS tags
  UNION ALL
  SELECT 2 AS id, split(cast(NULL AS string),',') AS tags
)
SELECT s.id, e.tag
FROM source s
LATERAL VIEW OUTER explode(s.tags) e AS tag;
```

这次增加 `(2,NULL)`。空数组与 NULL 集合都可能让普通 explode 不产生行；OUTER 用 NULL 补齐。它和“数组里有一个 NULL 元素”不是同一个输入状态。

## 数组位置与 map 键值

```sql
WITH source AS (SELECT array('tea','coffee') AS drinks)
SELECT position, drink
FROM source
LATERAL VIEW posexplode(drinks) e AS position, drink;
```

输出位置从 0 开始：`(0,tea)`、`(1,coffee)`。

```sql
WITH source AS (SELECT map('east',10,'west',20) AS totals)
SELECT area, amount
FROM source
LATERAL VIEW explode(totals) e AS area, amount;
```

map 展开为键和值两列，不保证键的输出顺序。需要稳定顺序时在外层明确 ORDER BY。

## 多次展开可能产生乘积

两个长度分别为 2 和 3 的数组在同一行连续独立 explode，会产生 6 行，而不是逐位置配成两行。若需要按位置配对，可以分别 posexplode，再按位置关联，并明确不同长度时保留哪一侧。

## 再把多行收集成一列

```sql
WITH source AS (
  SELECT stack(3,1,'hive',1,'hadoop',1,'hive') AS (id,tag)
)
SELECT id,
       concat_ws('|',sort_array(collect_set(tag))) AS unique_tags
FROM source GROUP BY id;
```

结果为 `1、hadoop|hive`。collect_set 去重，collect_list 保留重复；它们不能保证输入顺序，所以示例显式排序。拼接字符串之后分隔符可能与原数据冲突，不应把这种展示结果当作无损的数据交换协议。

语法见 [Hive Lateral View](https://hive.apache.org/docs/latest/language/languagemanual-lateralview/)和 [Hive UDF](https://hive.apache.org/docs/latest/language/languagemanual-udf/)。
