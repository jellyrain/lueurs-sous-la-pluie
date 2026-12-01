---
title: Hive：选择 TextFile、ORC、Parquet 与压缩
image: ./images/storage-cover.webp
published: 2026-12-01
description: 比较行列存储，创建 ORC 与 Parquet 表，并按执行引擎配置中间与最终数据压缩。
tags: [Hive, Hadoop]
category: Hive
slug: hive/storage
series: Hive 查询优化与存储
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/%E5%8E%8B%E7%BC%A9/%E6%96%87%E4%BB%B6%E5%AD%98%E5%82%A8%E6%A0%BC%E5%BC%8F/
---

格式决定数据如何组织，压缩决定这些字节如何编码。分析查询通常只读取部分列，选择格式时还要考虑谓词下推、列裁剪以及后续工具是否兼容。

## 存储格式与压缩 codec 分开选择

本篇使用 Hive 3.1.2。TextFile 以文本记录为主，SequenceFile 是键值容器，ORC 与 Parquet 提供列式组织。它们不是简单的“压缩”和“未压缩”二选一。

![行式与列式组织相同逻辑数据](./images/storage-432f34e909.png)

只读取少数列时，列裁剪可以减少 IO；相同列的数据还常有利于编码和压缩。但查询完整行时也不能无条件保证行存储一定更快，实际结果受批处理、缓存、谓词、编码和文件大小影响。

## 创建三种格式的表

```sql
CREATE DATABASE IF NOT EXISTS hive_lab;
USE hive_lab;
CREATE TABLE format_text (id INT, name STRING)
ROW FORMAT DELIMITED FIELDS TERMINATED BY '\t'
STORED AS TEXTFILE;
INSERT INTO format_text VALUES (1,'tea'),(2,'coffee');

CREATE TABLE format_orc STORED AS ORC
TBLPROPERTIES ('orc.compress'='SNAPPY')
AS SELECT id,name FROM format_text;

CREATE TABLE format_parquet STORED AS PARQUET
TBLPROPERTIES ('parquet.compression'='SNAPPY')
AS SELECT id,name FROM format_text;

SELECT id,name FROM format_orc ORDER BY id;
SELECT id,name FROM format_parquet ORDER BY id;
```

两份结果都应为两行。目标格式转换通过查询写入完成，不是仅修改 STORED AS 就把原文件重编码。所选 codec 还要在实际执行环境中可用。

## ORC 的 stripe 与尾部元信息

![ORC 文件中的 stripe、索引和尾部结构](./images/storage-3aa76b0aaa.png)

ORC 文件包含多个 stripe，每个 stripe 组织列数据流、索引与 stripe footer；文件尾部还包含文件级元信息和 postscript。索引与统计可帮助跳过不相关范围，stripe 大小不必须等于 HDFS 块大小。

postscript 描述压缩及相关尾部长度；file footer 保存 schema、stripe 位置等信息。读取器常先从尾部取得定位信息，再读取所需 stripe 和列，这不等于把整个文件从后向前扫描。索引也不只是一个简单的行号偏移表。

## Parquet 的 row group、column chunk 与 page

![Parquet 的行组、列块、页与文件元数据](./images/storage-01b0152a7e.png)

一个 row group 对应一组行，各列分别形成 column chunk，内部再由 page 组织编码数据。尾部元数据描述 schema、行组与列块位置。行组大小与 HDFS Block 是不同层次，InputFormat 决定任务如何读取，不能保证“一行组恰好一个 Mapper”。

Parquet 规范已经包含页索引等结构，不能一概称“Parquet 不支持索引”；具体 Hive 3.1.2 依赖的读写器支持哪些功能，仍需按实现核对。依据见 [ORC Specification](https://orc.apache.org/specification/ORCv1/)和 [Parquet File Format](https://parquet.apache.org/docs/file-format/)。

## MR 中间压缩与最终输出

下列参数作用于本篇选择的 mr 引擎，不应直接当成 Tez/Spark 的通用参数：

```sql
SET hive.execution.engine=mr;
SET hive.exec.compress.intermediate=true;
SET mapreduce.map.output.compress=true;
SET mapreduce.map.output.compress.codec=org.apache.hadoop.io.compress.DefaultCodec;
```

`hive.exec.compress.intermediate` 控制 Hive 中间阶段文件，Map 输出压缩控制 Shuffle，两个层次并不完全相同。最终文本目录输出可以单独配置：

```sql
SET hive.exec.compress.output=true;
SET mapreduce.output.fileoutputformat.compress=true;
SET mapreduce.output.fileoutputformat.compress.codec=org.apache.hadoop.io.compress.GzipCodec;
INSERT OVERWRITE LOCAL DIRECTORY '/tmp/hive-format-output-1'
ROW FORMAT DELIMITED FIELDS TERMINATED BY '\t'
SELECT id,name FROM format_text;
```

目录由实际执行服务访问，OVERWRITE 会替换它的内容。确认文件扩展名并解压，核对仍为原两行。

`mapreduce.output.fileoutputformat.compress.type=BLOCK` 主要针对 SequenceFile 一类支持该概念的输出，不能把它套到 gzip 文本或当作 ORC/Parquet 的压缩开关。ORC 的 `orc.compress`、Parquet 的格式属性应分别使用；普通 gzip 文本不可切分，也不代表 gzip codec 放在列式容器中后整个容器都只能单任务读取。

性能比较应使用具有代表性的数据量、列选择和过滤条件，记录文件大小、扫描字节与耗时。通用 codec 选择见 [Hadoop 压缩](../../mapreduce/compression/)，Hive 属性以 [HiveConf 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/common/src/java/org/apache/hadoop/hive/conf/HiveConf.java)为准。
