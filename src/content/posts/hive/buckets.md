---
title: Hive：理解分桶、写入与抽样查询
image: ./images/buckets-cover.webp
published: 2026-12-01
description: 理解分桶列、桶数和写入约束，使用 TABLESAMPLE 检查分桶数据。
tags: [Hive, Hadoop]
category: Hive
slug: hive/buckets
series: Hive 入门与数据管理
seriesOrder: 6
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DML/%E5%88%86%E6%A1%B6%E8%A1%A8/
---

分区按目录缩小扫描范围，分桶则按列值的哈希规则组织数据文件。只有写入过程遵守分桶规则，桶信息才有意义；建表声明本身不会把已有文件重新整理。

## 分桶和分区解决不同问题

分区通常以目录组织指定列值，分桶按指定列的哈希规则组织表数据文件。本篇使用 Hive 3.1.2，演示普通非事务 ORC 表；分桶声明与写入过程必须一致。

```sql
CREATE DATABASE IF NOT EXISTS hive_lab;
USE hive_lab;
CREATE TABLE bucket_users (id INT, name STRING)
CLUSTERED BY (id) INTO 4 BUCKETS
STORED AS ORC
TBLPROPERTIES ('bucketing_version'='2');

INSERT INTO bucket_users VALUES
  (1,'a'), (2,'b'), (3,'c'), (4,'d'),
  (5,'e'), (6,'f'), (7,'g'), (8,'h');

DESCRIBE FORMATTED bucket_users;
SELECT id, name, INPUT__FILE__NAME FROM bucket_users ORDER BY id;
```

查看表结构中的桶列、桶数与 bucketing_version，再结合输出文件检查。不要把任意外部文件复制进表目录后，就认为它们已经满足分桶规则。

## 哈希规则依赖类型和版本

桶号来自分桶列的哈希与桶数。不能把所有类型和版本都简化为 `id % 4`；字符串、多列键与不同 bucketing_version 有不同细节。只有写入、读取与连接优化采用一致规则，桶布局才可信。

`hive.enforce.bucketing` 是历史配置，Hive 2.0 起相关强制逻辑发生变化，不能作为 Hive 3.1.2 的万能开关。通过 INSERT SELECT 或 VALUES 让引擎执行分桶写入，并检查计划；LOAD 在某些 3.x 情况也可能重写成作业。

一个桶也不保证在任何状态下只对应一个物理文件。多次插入、事务与具体文件组织方式会影响文件数量，不能用“恰好四个文件”作为唯一验证。

## TABLESAMPLE 的抽样含义

```sql
SELECT id, name
FROM bucket_users TABLESAMPLE(BUCKET 1 OUT OF 4 ON id)
ORDER BY id;
```

这里选择的是按表达式映射的样本桶，编号从 1 开始，不是取前四分之一行，也不保证刚好两行。抽样表达式和物理分桶相匹配时可能利用桶裁剪；改用其他表达式或 `rand()` 时，扫描和随机性会不同。

`TABLESAMPLE(BUCKET 1 OUT OF 2 ON id)` 使用另一种抽样比例，实际能否裁剪以及读取哪些物理桶，还取决于样本桶数与表桶数的关系。样本量和均匀性应通过数据分布检查，而不是由语法数字直接保证。

分桶可帮助某些连接和抽样，但不是为所有查询自动提速。规则见 [Hive DDL：Bucketed Tables](https://hive.apache.org/docs/latest/language/languagemanual-ddl/)和 [Hive Sampling](https://hive.apache.org/docs/latest/language/languagemanual-sampling/)。
