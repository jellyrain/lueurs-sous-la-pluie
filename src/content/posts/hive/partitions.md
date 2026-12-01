---
title: Hive：管理静态分区与动态分区
image: ./images/partitions-cover.webp
published: 2026-12-01
description: 创建单级和多级分区，修复目录与元数据关联，并正确配置动态分区写入。
tags: [Hive, Hadoop]
category: Hive
slug: hive/partitions
series: Hive 入门与数据管理
seriesOrder: 5
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DML/%E5%88%86%E5%8C%BA%E8%A1%A8/
---

按天查询日志时，如果表能按日期分区，就可以只扫描相关目录。目录存在和 Hive 已登记该分区是两件事；写入和修复时要同时检查文件路径与元数据。

## 分区列对应目录，数据列对应文件内容

在 Hive 3.1.2 的专用实验库中创建表：

```sql
CREATE DATABASE IF NOT EXISTS hive_lab;
USE hive_lab;
CREATE TABLE part_events (id INT, event STRING)
PARTITIONED BY (ds STRING)
ROW FORMAT DELIMITED FIELDS TERMINATED BY '\t'
STORED AS TEXTFILE
LOCATION '/user/hadoop/hive-partition-demo';

INSERT INTO part_events PARTITION (ds='2026-12-01')
VALUES (1,'open'), (2,'pay');

SELECT id, event, ds FROM part_events
WHERE ds='2026-12-01' ORDER BY id;
```

结果为两行，ds 都是 `2026-12-01`。文件内容只有 id 和 event；分区列由目录与元数据提供。查询时带分区过滤，优化器才有机会裁剪不相关目录。

## 查询、增加与删除分区

```sql
SHOW PARTITIONS part_events;
DESCRIBE FORMATTED part_events;
ALTER TABLE part_events ADD IF NOT EXISTS PARTITION (ds='2026-12-02');
DESCRIBE FORMATTED part_events PARTITION (ds='2026-12-02');
```

分区可以指定独立 LOCATION，不要求所有表都使用默认 warehouse 布局。`ALTER TABLE ... DROP PARTITION` 会移除分区元数据，并根据表类型等条件影响数据，不能把它当作只删除一个目录标签的操作。

## 两级分区

```sql
CREATE TABLE part_hourly (id INT, event STRING)
PARTITIONED BY (ds STRING, hr STRING)
STORED AS ORC;
INSERT INTO part_hourly PARTITION (ds='2026-12-01', hr='09')
VALUES (1,'open');
SELECT * FROM part_hourly WHERE ds='2026-12-01' AND hr='09';
```

两级分区描述层级目录，不等于为所有日期与小时自动生成空目录。分区过细会带来目录、元数据与小文件开销，不能只追求更精细的路径。

## 文件目录与 metastore 不一致时

直接把数据放进 `ds=2026-12-03` 目录，并不保证 metastore 已登记该分区。可按实际情况选择一种方式：

| 场景 | 处理 |
| --- | --- |
| 已有符合命名规则的目录，需要批量登记 | `MSCK REPAIR TABLE part_events` |
| 明确知道单个分区和位置 | `ALTER TABLE ... ADD PARTITION ... LOCATION ...` |
| 通过 Hive 正常装载到指定分区 | 创建或指定分区后 LOAD / INSERT |

例如已把有效的两列文本放到对应目录时：

```sql
ALTER TABLE part_events ADD IF NOT EXISTS PARTITION (ds='2026-12-03')
LOCATION '/user/hadoop/hive-partition-demo/ds=2026-12-03';
```

`MSCK REPAIR` 在本篇版本主要用于补充发现的分区，不能当成任意目录与元数据的双向同步和纠错工具。登记后再 SHOW PARTITIONS 和 SELECT 检查，不以命令未报错代替内容验证。

## 动态分区：分区值由查询结果提供

```sql
CREATE TEMPORARY TABLE part_source (id INT, event STRING, ds STRING) STORED AS ORC;
INSERT INTO part_source VALUES (3,'open','2026-12-04'), (4,'pay','2026-12-05');
SET hive.exec.dynamic.partition=true;
SET hive.exec.dynamic.partition.mode=nonstrict;

INSERT INTO part_events PARTITION (ds)
SELECT id, event, ds FROM part_source;
SHOW PARTITIONS part_events;
```

动态分区列放在 SELECT 末尾，并按 PARTITION 声明顺序排列。strict 模式通常要求至少一个静态分区；这里为演示全部动态列显式使用 nonstrict，并限制样本只有两个分区。

实际写入还受总分区数、单任务分区数、文件数等限制。INSERT OVERWRITE 与 INTO 的覆盖范围不同，尤其不能把覆盖写入当成无风险的重试。分区语法及动态写入限制见 [Hive DDL](https://hive.apache.org/docs/latest/language/languagemanual-ddl/)与 [Hive DML](https://hive.apache.org/docs/latest/language/languagemanual-dml/)。
