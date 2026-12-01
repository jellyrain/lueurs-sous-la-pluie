---
title: Hive：区分全局排序、局部排序与分发
image: ./images/sorting-cover.webp
published: 2026-12-01
description: 比较 ORDER BY、SORT BY、DISTRIBUTE BY 与 CLUSTER BY 的排序范围和分发规则。
tags: [Hive, Hadoop]
category: Hive
slug: hive/sorting
series: Hive 查询与分析
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DQL/%E6%8E%92%E5%BA%8F/
---

输出文件内部有序，并不意味着所有文件合起来也有序。Hive 的几组排序和分发语句解决不同问题：是否全局有序、哪些行进入同一 Reducer，以及每个 Reducer 内部的顺序。

## 先明确排序范围

本文为 Hive 3.1.2。准备临时表：

```sql
CREATE TEMPORARY TABLE sort_orders (id INT, region STRING, amount INT) STORED AS ORC;
INSERT INTO sort_orders VALUES
  (1,'east',20), (2,'west',5), (3,'east',10), (4,'west',30);
```

| 子句 | 决定的行为 |
| --- | --- |
| ORDER BY | 查询结果的全局顺序 |
| SORT BY | 每个执行分区内部的顺序 |
| DISTRIBUTE BY | 按表达式分发到执行分区 |
| CLUSTER BY | 对同一组表达式同时分发并升序排序 |

这里的执行分区不是表的 PARTITIONED BY 目录。限制多个 Reducer 或执行任务时，只看某个输出文件有序，不能推出整体有序。

## ORDER BY 得到确定的 Top N

```sql
SELECT id, region, amount FROM sort_orders
ORDER BY amount DESC, id ASC
LIMIT 3;
```

输出依次为 id=4、1、3。ASC 升序，DESC 降序；相同金额用 id 打破并列。如果严格模式禁止没有 LIMIT 的 ORDER BY，不应为绕过检查就全局关闭所有限制。

## SORT BY 与 DISTRIBUTE BY 配合

```sql
SELECT id, region, amount FROM sort_orders
DISTRIBUTE BY region
SORT BY region ASC, amount DESC;
```

相同 region 按分发规则进入同一执行分区，分区内先地区后金额降序。不同 region 可能因哈希映射进入同一分区，不保证一个地区恰好一个文件；所有文件拼接也不保证地区全局有序。

设置 MapReduce Reducer 数时需要在 mr 引擎的适用范围内理解；其他引擎、优化和采样策略可能改变任务规划。不要把一个配置数字当成任何查询最终文件数的绝对保证。

## CLUSTER BY 的简写边界

```sql
SELECT id, region, amount FROM sort_orders
CLUSTER BY region;
```

它相当于按同一表达式 DISTRIBUTE BY 与 SORT BY 升序组织，而不是按 amount 排序。需要分发键与排序键不同或降序排序时，使用前面的显式组合。

检查顺序时运行完整查询并结合 EXPLAIN、输出文件和任务数。语义见 [Hive Sort By / Cluster By / Distribute By](https://hive.apache.org/docs/latest/language/languagemanual-sortby/)。
