---
title: Hive：导入、写入与导出表数据
image: ./images/data-transfer-cover.webp
published: 2026-12-01
description: 比较 LOAD、INSERT、LOCATION、IMPORT 与 EXPORT，区分移动文件和执行查询写入。
tags: [Hive, Hadoop]
category: Hive
slug: hive/data-transfer
series: Hive 入门与数据管理
seriesOrder: 4
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DML/%E6%95%B0%E6%8D%AE%E5%AF%BC%E5%85%A5/
---

将文件关联到 Hive 表，有时只需移动文件，有时必须执行查询并转换数据。不同操作还会决定是否覆盖原有内容。本文用一张小表说明各条路径及其检查方法。

## LOAD、INSERT 和 LOCATION 的区别

本例为 Hive 3.1.2 非事务 TextFile 表。先在 Linux 客户端创建数据：

```bash
printf '1\ttea\n2\tcoffee\n' > /tmp/hive-transfer.tsv
```

再在 Beeline 中创建专用示例表：

```sql
CREATE DATABASE IF NOT EXISTS hive_lab;
USE hive_lab;
CREATE TABLE transfer_items (id INT, name STRING)
ROW FORMAT DELIMITED FIELDS TERMINATED BY '\t'
STORED AS TEXTFILE;
LOAD DATA LOCAL INPATH '/tmp/hive-transfer.tsv' INTO TABLE transfer_items;
SELECT * FROM transfer_items ORDER BY id;
```

输出为 `1 tea`、`2 coffee`。LOCAL 路径是执行相应加载代码的客户端或服务端可见路径；使用远程 HiveServer2 时，不能认为它自动读取 Beeline 所在电脑的任意文件。此例将文件放在 HiveServer2 所在 Linux 主机。

| 方法 | 主要语义 |
| --- | --- |
| LOAD DATA LOCAL | 从本地可见路径复制数据到表位置 |
| LOAD DATA（无 LOCAL） | 常见简单场景移动文件到表位置，源文件会受影响 |
| INSERT INTO | 执行查询并追加结果 |
| INSERT OVERWRITE | 替换指定表或分区中的数据 |
| LOCATION | 关联存储路径，不自动搬运或转换文件 |
| IMPORT / EXPORT | 配套传递表元数据描述与数据，受对象类型限制 |

Hive 3.0 起，部分 LOAD 条件会重写为 INSERT AS SELECT 作业，例如涉及特定分区或分桶情况；不能断言所有 LOAD 永远只是一次文件移动。

## 用查询转换后写入

```sql
CREATE TABLE transfer_upper (id INT, name STRING) STORED AS ORC;
INSERT INTO TABLE transfer_upper
SELECT id, upper(name) FROM transfer_items;

CREATE TABLE transfer_copy AS
SELECT id, name FROM transfer_items;
```

INSERT INTO 再运行一次会追加重复记录。改用 OVERWRITE 前必须确认目标可替换，特别是分区范围。CTAS 的目标表需要尚不存在。

已存在的文件要以外部表读取时，可先将文件放到独立 HDFS 目录，再用完整路径建表：

```sql
CREATE EXTERNAL TABLE transfer_external (id INT, name STRING)
ROW FORMAT DELIMITED FIELDS TERMINATED BY '\t'
STORED AS TEXTFILE
LOCATION '/user/hadoop/hive-transfer-source';
```

目录和文件需要实际存在并可读；引号必须成对。表定义不会校验或修复每一行数据。

## 导出查询结果与复制原始表文件

```sql
INSERT OVERWRITE LOCAL DIRECTORY '/tmp/hive-transfer-result'
ROW FORMAT DELIMITED FIELDS TERMINATED BY '\t'
SELECT id, name FROM transfer_items;
```

这会执行查询并替换指定本地输出目录内容，路径在服务实际执行的环境中解释。HDFS 目录输出去掉 LOCAL；`hdfs dfs -get` 则只是复制文件，不会把 ORC 等格式转换成人类可读文本。

使用 Beeline 重定向时，设置输出格式并了解客户端是否仍输出表头或其他消息；终端重定向不是 Hive 的表导出协议。

## EXPORT 与 IMPORT 配套使用

```sql
EXPORT TABLE transfer_items TO '/user/hadoop/hive-export/items-1';
IMPORT TABLE transfer_imported FROM '/user/hadoop/hive-export/items-1';
SELECT * FROM transfer_imported ORDER BY id;
```

导出目录应是未被其他用途占用的新路径，目标表与导出描述需要满足 IMPORT 的兼容条件。本例输出仍为两行。不要把 EXPORT 视为对任意存储处理器和事务表都通用的在线备份方案。

TRUNCATE 清空的是受支持表的数据，不是导出操作；对管理表执行前确认结果可丢弃。细节见 [Hive DML](https://hive.apache.org/docs/latest/language/languagemanual-dml/)和 [Import/Export](https://hive.apache.org/docs/latest/language/languagemanual-importexport/)。
