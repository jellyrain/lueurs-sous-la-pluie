---
title: Hive：连接多张表并比较查询结果集
image: ./images/joins-cover.webp
published: 2026-12-01
description: 通过小数据集比较内外连接、UNION 与集合差异，并说明 Hive 版本支持范围。
tags: [Hive, Hadoop]
category: Hive
slug: hive/joins
series: Hive 查询与分析
seriesOrder: 4
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DQL/%E8%81%94%E5%90%88%E6%9F%A5%E8%AF%A2/join%E8%BF%9E%E6%8E%A5%E7%B1%BB%E5%9E%8B/
---

连接把匹配的列放到同一行，集合运算把兼容的查询结果组合起来。两者对重复行和 NULL 的处理不同，先用小数据集看清结果，再把规则用于实际报表。

## 先用小表区分连接结果

本篇固定 Hive 3.1.2。准备客户与订单，刻意保留未匹配项和 NULL：

```sql
CREATE TEMPORARY TABLE join_customers (id INT, name STRING) STORED AS ORC;
CREATE TEMPORARY TABLE join_orders (order_id INT, customer_id INT, amount INT) STORED AS ORC;
INSERT INTO join_customers VALUES (1,'a'), (2,'b'), (3,'c');
INSERT INTO join_orders VALUES (101,1,10), (102,1,20), (103,4,30), (104,NULL,40);

SELECT c.id, c.name, o.order_id
FROM join_customers c
LEFT OUTER JOIN join_orders o ON c.id=o.customer_id
ORDER BY c.id, o.order_id;
```

结果是客户 1 的两张订单，以及客户 2、3 各一行没有订单的记录。一个连接键存在多行时会产生相应组合，不会自动替用户去重。

| 连接 | 此输入下的行数 | 保留范围 |
| --- | ---: | --- |
| INNER JOIN | 2 | 两侧匹配项 |
| LEFT OUTER JOIN | 4 | 保留全部左侧客户 |
| RIGHT OUTER JOIN | 4 | 保留全部右侧订单 |
| FULL OUTER JOIN | 6 | 保留两侧未匹配行 |
| CROSS JOIN | 12 | 笛卡尔积，3×4 |
| LEFT SEMI JOIN | 1 | 左侧存在匹配的客户，不展开右侧列 |

普通 `=` 不会让两个 NULL 自动匹配。需要 NULL 安全相等时使用明确的 `<=>` 并评估业务含义。

Hive 3.1.2 不把 NATURAL JOIN 作为本篇受支持语法，使用显式 ON 条件能避免自动按同名列连接带来的歧义。

## ON 和 WHERE 的位置会改变外连接

```sql
SELECT c.id, o.order_id
FROM join_customers c
LEFT JOIN join_orders o
  ON c.id=o.customer_id AND o.amount>=15
ORDER BY c.id;
```

返回客户 1 的订单 102，以及客户 2、3 的 NULL 补齐行。若把 `o.amount>=15` 放到 WHERE，补齐行会因为条件不是 true 而消失。不能为优化随意把保留侧的 NULL 键过滤掉，否则会改变外连接结果。

## 集合运算处理的是查询结果行

```sql
CREATE TEMPORARY TABLE set_left (v INT) STORED AS ORC;
CREATE TEMPORARY TABLE set_right (v INT) STORED AS ORC;
INSERT INTO set_left VALUES (1),(1),(2),(NULL);
INSERT INTO set_right VALUES (1),(3),(NULL);

SELECT v FROM set_left UNION ALL SELECT v FROM set_right;
SELECT v FROM set_left UNION SELECT v FROM set_right;
SELECT v FROM set_left INTERSECT SELECT v FROM set_right;
SELECT v FROM set_left EXCEPT SELECT v FROM set_right;
SELECT v FROM set_left MINUS SELECT v FROM set_right;
```

| 表达式 | 结果，忽略顺序 |
| --- | --- |
| UNION ALL | 全部 7 行，保留重复 |
| UNION / UNION DISTINCT | `1、2、3、NULL` |
| INTERSECT / INTERSECT DISTINCT | `1、NULL` |
| EXCEPT / MINUS | `2` |
| EXCEPT ALL | `1、2`，按重复次数相减 |

Hive 2.2.0 起加入相关交集、差集支持，3.1.2 支持这些语法，MINUS 对应 EXCEPT；不能把“别的数据库使用 MINUS”推导成该版本 Hive 一定不支持。默认 DISTINCT 和 ALL 的重复次数语义应分别说明。

两侧列数与对应类型需要兼容，必要时显式 CAST；连接按键扩展列，集合运算按兼容列组合行，它们不能互换。集合去重中的 NULL 与普通 `=` 连接的 NULL 规则也不能混为一谈。

需要排序或限制最终合并结果时，用明确的子查询包住集合表达式后 ORDER BY/LIMIT，并用括号说明混合运算顺序。

连接依据 [Hive Joins](https://hive.apache.org/docs/latest/language/languagemanual-joins/)，集合运算的版本支持见 [HIVE-12765](https://issues.apache.org/jira/browse/HIVE-12765)和 [HiveParser 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/parse/HiveParser.g)。
