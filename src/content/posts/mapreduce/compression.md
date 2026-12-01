---
title: Hadoop：为输入、中间结果与输出选择压缩
image: ./images/compression-cover.webp
published: 2026-12-01
description: 比较压缩率、CPU 开销与可切分性，分别配置 Map 输出和最终结果压缩。
tags: [MapReduce, Hadoop]
category: MapReduce
slug: mapreduce/compression
series: MapReduce 数据处理
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/MapReduce/Hadoop%E6%95%B0%E6%8D%AE%E5%8E%8B%E7%BC%A9/
---

压缩减少磁盘和网络字节，却需要额外 CPU。输入文件、Map 输出和最终输出处于不同阶段，对可切分性和后续读取的要求也不同，不能用一个配置代替所有阶段的选择。

## 分别看输入、中间数据和最终输出

![MapReduce 三个压缩位置](./images/compression-5d5bfdaec7.png)

输入压缩影响 RecordReader 能否识别和切分；Map 输出压缩作用于 Shuffle 中间数据；最终输出压缩由 OutputFormat 决定。最终输出也可能来自 map-only 作业，不能一律叫“Reducer 压缩”。

压缩收益取决于数据可压缩性、CPU、磁盘和网络瓶颈。应在同一数据与硬件条件下比较压缩后大小和墙钟时间，不能用无测量条件的固定速度表选型。

## 普通压缩文本的切分能力

| 格式 | Hadoop 3.1.3 codec | 普通文本文件的常见切分情况 |
| --- | --- | --- |
| DEFLATE | `DefaultCodec` | 不可任意起点切分 |
| gzip | `GzipCodec` | 普通 `.gz` 文本不可切分 |
| bzip2 | `BZip2Codec` | 支持相应可切分读取 |
| Snappy | `SnappyCodec` | 普通 codec 流不提供同样的任意切分能力 |
| LZO | 需要额外组件 | 依赖对应实现、索引和 InputFormat |

codec 类位于 `org.apache.hadoop.io.compress`。LZO 常见第三方类为 `com.hadoop.compression.lzo.LzopCodec`，不属于本例自带依赖。SequenceFile、ORC、Parquet 的容器分块规则与 codec 流不同，不能把上表直接套到这些格式。

Snappy 等 codec 的类存在，不代表所有节点都有可加载的本地实现。检查实际环境：

```bash
hadoop checknative -a
```

需要根据所选 codec 判断相关库是否可用，不要求业务未使用的所有可选库都存在。`io.compression.codecs` 用于配置可发现的 codec 类，和本地库加载是两层问题，不应把 checknative 输出当作这个属性的默认值。

## 在 WordCount 上启用两类压缩

先编译 [WordCount](../wordcount/) 的完整项目，准备本地 `input/words.txt`。它使用 ToolRunner，因此可以直接传配置，不必再复制一份 Driver。

```bash
hadoop jar target/hadoop-examples-1.0.jar demo.WordCount \
  -Dmapreduce.framework.name=local -Dfs.defaultFS=file:/// \
  -Dmapreduce.map.output.compress=true \
  -Dmapreduce.map.output.compress.codec=org.apache.hadoop.io.compress.DefaultCodec \
  -Dmapreduce.output.fileoutputformat.compress=true \
  -Dmapreduce.output.fileoutputformat.compress.codec=org.apache.hadoop.io.compress.BZip2Codec \
  input compressed-output-1
bzip2 -dc compressed-output-1/part-r-*.bz2
```

解压后词频与未压缩作业一致。中间压缩不会把输入改成压缩文件，也不会决定最终文件扩展名。

在 Java 中配置时，以下代码放在创建 Job 的配置与输出格式设置处，分别控制中间和最终输出：

```java
conf.setBoolean("mapreduce.map.output.compress", true);
conf.setClass("mapreduce.map.output.compress.codec",
    org.apache.hadoop.io.compress.DefaultCodec.class,
    org.apache.hadoop.io.compress.CompressionCodec.class);
// 用这个 conf 创建 Job 后：
FileOutputFormat.setCompressOutput(job, true);
FileOutputFormat.setOutputCompressorClass(job,
    org.apache.hadoop.io.compress.BZip2Codec.class);
```

## 选择与验证

gzip 具有常见工具兼容性，但一个很大的普通 gzip 文本不能直接拆成许多 Mapper 并行读取。bzip2 的切分能力需要与 CPU 开销一起考虑。Snappy、LZO 常用于重视压缩解压速度的场景，但真实收益和依赖需要测量。

最终数据还要供其他工具使用时，优先验证下游格式支持。对 Hive 表文件的选择见 [Hive 存储格式](../../hive/storage/)。

配置见 [MapReduce 默认参数](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/mapred-default.xml)，运行依赖见 [Native Libraries Guide](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-common/NativeLibraries.html)。
