---
title: Hive：分组统计并筛选汇总结果
image: ./images/aggregation-cover.webp
published: 2026-12-01
description: 结合 GROUP BY、HAVING 与聚合函数统计订单，区分行过滤和分组过滤。
tags: [Hive, Hadoop]
category: Hive
slug: hive/aggregation
series: Hive 查询与分析
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DQL/%E5%88%86%E7%BB%84/
---

统计每个地区的订单数量时，一行明细会变成一个分组中的成员。WHERE 在分组前筛选行，HAVING 在分组后筛选结果；COUNT 对 NULL 的处理也会改变统计值。

## 先过滤行，再按键分组

以下 Hive 3.1.2 查询自带输入，不依赖已有表：

```sql
WITH orders AS (
  SELECT stack(4,
    1,'east',10,
    2,'east',20,
    3,'west',cast(NULL AS int),
    4,'west',5
  ) AS (id, region, amount)
)
SELECT region,
       count(*) AS row_count,
       count(amount) AS amount_count,
       sum(amount) AS total,
       avg(amount) AS average,
       min(amount) AS smallest,
       max(amount) AS largest
FROM orders
GROUP BY region
ORDER BY region;
```

| region | row_count | amount_count | total | average | smallest | largest |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| east | 2 | 2 | 30 | 15 | 10 | 20 |
| west | 2 | 1 | 5 | 5 | 5 | 5 |

COUNT(*) 计行，COUNT(表达式) 跳过 NULL。SUM、AVG、MIN、MAX 忽略 NULL；一个组中全为 NULL 时，它们的结果与计数函数不同。返回类型与输入类型有关，不能把这些函数统一声明为 DOUBLE。

## WHERE 和 HAVING 分别筛选什么

```sql
WITH orders AS (
  SELECT stack(4,1,'east',10,2,'east',20,3,'west',cast(NULL AS int),4,'west',5)
  AS (id, region, amount)
)
SELECT region, sum(amount) AS total
FROM orders
WHERE amount IS NOT NULL
GROUP BY region
HAVING sum(amount)>=10
ORDER BY region;
```

WHERE 先去掉缺少金额的明细，HAVING 再筛选汇总后的组。最后只留下 east、30。HAVING 中写出聚合表达式比依赖某个位置是否支持列别名更清楚。

SELECT 中非聚合列必须与分组规则一致，不能选一个未分组的 id 并期待系统自动挑出“这一组任意一行”。

## DISTINCT 和集合聚合

```sql
WITH names AS (
  SELECT stack(4,'tea','tea','coffee',cast(NULL AS string)) AS item
)
SELECT count(DISTINCT item) AS kinds,
       collect_set(item) AS unique_items,
       collect_list(item) AS all_items
FROM names;
```

kinds 为 2。collect_set 去重，collect_list 保留重复；两者结果元素次序不保证，应在需要时对适用类型使用 sort_array。不能把集合聚合产生的顺序当作输入文件顺序。Hive 3.1.2 的 collect_set 支持若干复杂类型，具体类型兼容性查函数实现，不能一律说只支持标量。

## 控制分组规模

键分布不均时，少数分组可能很大。COUNT DISTINCT、聚合、Map 端部分聚合是否触发以及 Reducer 数量，需要结合执行引擎与 EXPLAIN 判断，不是看到 DISTINCT 就能断言必定只有一个 Reducer。

若要保留每条明细并显示组汇总，使用[窗口函数](../windows/)。聚合规则见 [Hive Group By](https://hive.apache.org/docs/latest/language/languagemanual-groupby/)与 [Hive UDF](https://hive.apache.org/docs/latest/language/languagemanual-udf/)。
