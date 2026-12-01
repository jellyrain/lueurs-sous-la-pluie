---
title: Hive：用执行计划定位扫描与连接开销
image: ./images/optimization-cover.webp
published: 2026-12-01
description: 先读 EXPLAIN 与任务指标，再选择分区裁剪、连接策略、并发和 MapReduce 参数。
tags: [Hive, Hadoop]
category: Hive
slug: hive/optimization
series: Hive 查询优化与存储
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/%E4%BC%98%E5%8C%96/%E6%89%A7%E8%A1%8C%E8%AE%A1%E5%88%92%EF%BC%88Explain%EF%BC%89/
---

查询慢时先找出扫描了多少文件、在哪个阶段传输了数据、哪个任务拖尾，再调整对应策略。本文按观察、验证、改动的顺序组织优化，所有依赖执行引擎的参数都明确适用范围。

## 先保留可重复的查询和指标

本篇以 Hive 3.1.2 为准。准备最小输入，再观察计划，而不是先复制一组“加速参数”：

```sql
CREATE TEMPORARY TABLE opt_events (id INT, area STRING, amount INT) STORED AS ORC;
INSERT INTO opt_events VALUES (1,'east',10),(2,'east',20),(3,'west',5),(4,'west',30);
EXPLAIN SELECT area,sum(amount) FROM opt_events WHERE id>1 GROUP BY area;
EXPLAIN EXTENDED SELECT area,sum(amount) FROM opt_events WHERE id>1 GROUP BY area;
```

先看扫描列、过滤条件、分区、连接方式、Shuffle 与聚合位置，再结合实际读取字节、任务数、时长分布和容器日志。计划预计成本与实际运行指标都应保留，改动后使用同样输入对比结果和资源。

## Fetch 与本地模式解决不同开销

`hive.fetch.task.conversion` 的 none、minimal、more 控制符合条件的查询是否转换为 FetchTask，另有大小阈值等条件。none 不是“所有 SQL 都强制变成 MapReduce”：实际执行还取决于引擎、常量查询和其他优化。

```sql
SET hive.fetch.task.conversion=more;
EXPLAIN SELECT id FROM opt_events WHERE id<3 LIMIT 10;
```

本地 MR 模式则仍执行计算，只是在满足条件时使用本地方式。它与 Fetch 不是同一个开关，以下仅用于小型隔离实验：

```sql
SET hive.execution.engine=mr;
SET hive.exec.mode.local.auto=true;
SET hive.exec.mode.local.auto.inputbytes.max=50000000;
SET hive.exec.mode.local.auto.input.files.max=10;
```

满足字节、文件数也不表示所有查询都能使用本地模式，还要满足任务等约束。真实共享集群应考虑执行节点的资源，而不是默认把查询都搬到 HiveServer2 本机。

## 连接优化先保证结果不变

![小维表分发后在 Map 端完成连接](./images/optimization-bcbdfba883.png)

自动 Map Join 由 `hive.auto.convert.join` 等配置、统计与计划决定。`hive.mapjoin.smalltable.filesize=25000000` 是字节阈值示例，不是“25 MiB 内任何表都一定安全”的保证；反序列化后的 hash 表可能明显大于压缩文件。表放在左边还是右边也不能代替检查实际计划。

普通等值 inner join 的 NULL 键本来不匹配，在满足语义时可以提前过滤；外连接保留侧则不能随意丢弃 NULL 行。将 NULL 随机改成其他值也必须证明不会与有效键碰撞或改变结果，不能作为通用开关。

热点键造成倾斜时，先看各任务输入量，再选择预聚合、热点拆分或合适的连接策略。SMB Join 需要兼容的分桶与排序布局等条件，不是建表写了 BUCKETS 就自动获得。

## 聚合、去重和谓词下推

```sql
SET hive.map.aggr=true;
SET hive.groupby.mapaggr.checkinterval=100000;
```

Map 端聚合可能减少中间数据，但收益受键基数与内存影响。`hive.groupby.skewindata` 可使适用的分组计划增加分散与再次聚合阶段，具体任务结构以执行引擎和 EXPLAIN 为准，不能承诺固定两个 MR Job。

COUNT DISTINCT 不总是一个 Reducer。改写成先分组再计数时，需保持 NULL 和重复规则，例如原表达式不计 NULL，子查询也应排除它。是否更快必须比较计划和实际结果，不作绝对保证。

![连接前后过滤与列选择的关系](./images/optimization-6a2b9d8187.png)

谓词下推与列裁剪是不同优化。只选所需列、在适当位置加分区过滤，有助于减少读取；ON 与 WHERE 对外连接保留行的影响不同，不能为了提速随意交换。确定性表达式、存储格式与优化器规则会影响是否下推；手写一层子查询也不必然更快。

## 输入切片和结果小文件分别处理

在 mr 引擎、受支持输入格式下，可按观察到的单任务工作量调整切片，而不是把最大切片设为 100 字节这类极端值：

```sql
SET hive.input.format=org.apache.hadoop.hive.ql.io.CombineHiveInputFormat;
SET mapreduce.input.fileinputformat.split.maxsize=67108864;
```

Combine 输入主要减少逻辑 MapTask，不会合并存储上的原文件。输出小文件合并另有配置：

```sql
SET hive.merge.mapfiles=true;
SET hive.merge.mapredfiles=true;
SET hive.merge.size.per.task=256000000;
SET hive.merge.smallfiles.avgsize=16000000;
```

后两个是 Hive 3.1.2 的原始字节默认值，不是 256/16 MiB 的二进制数。是否触发合并、采用何种任务还依赖输出格式与引擎；合并也增加额外工作。

## Reducer、并发和严格检查

`hive.exec.reducers.bytes.per.reducer` 与 `hive.exec.reducers.max` 影响适用计划的自动估算；原生常见默认分别为 256000000 字节和 1009。`mapreduce.job.reduces` 可指定 MR Reducer 数，但不能把总输入大小简单相除当成所有查询的精确任务数。

```sql
SET hive.exec.parallel=true;
SET hive.exec.parallel.thread.number=8;
```

这里允许独立阶段并发，不会把互相依赖的阶段变成可并行，也不保证一个 SQL 的所有算子都按八路执行。资源不足时增加并发可能加重竞争。

`hive.strict.checks.no.partition.filter`、`hive.strict.checks.orderby.no.limit`、`hive.strict.checks.cartesian.product` 等限制帮助拦住高开销查询。它们与 `hive.mapred.mode` 的组合按版本核对；正确做法是补充合理过滤和限制，而不是统一关闭所有检查。笛卡尔积会放大行数，也不能简单断言任何计划都只能用一个 Reducer。

依据见 [Hive Explain](https://hive.apache.org/docs/latest/language/languagemanual-explain/)、[Hive Joins](https://hive.apache.org/docs/latest/language/languagemanual-joins/)和 [HiveConf 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/common/src/java/org/apache/hadoop/hive/conf/HiveConf.java)。
