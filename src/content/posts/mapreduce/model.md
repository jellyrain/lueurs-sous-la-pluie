---
title: MapReduce：把输入记录变成分组统计结果
image: ./images/model-cover.webp
published: 2026-12-01
description: 沿输入、Map、Shuffle 和 Reduce 理解作业执行，明确各接口和并行任务的职责。
tags: [MapReduce, Hadoop]
category: MapReduce
slug: mapreduce/model
series: MapReduce 编程与执行
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/MapReduce/MapReduce%E6%A6%82%E8%BF%B0/
---

一份日志需要按用户汇总时，可以让多个 Mapper 独立处理记录，再把相同键的数据交给同一个 Reducer。本文沿数据流说明每个接口做什么，以及并行度在哪里决定。

## 从键值对看到任务边界

Hadoop 3.1.3 的新 MapReduce API 使用 `org.apache.hadoop.mapreduce` 包。Mapper 接收一条输入记录并输出零到多个键值对，Reducer 接收同一分组的值并输出结果。Driver 负责配置和提交 Job；在 YARN 上，MRAppMaster 协调应用的任务与状态。

![Map 与 Reduce 的分工](./images/model-afb5518ad5.png)

以词频为例，`hello hadoop` 产生 `(hello,1)` 和 `(hadoop,1)`；相同键的值在 Shuffle 后汇合。一个作业也可以将 Reducer 数设为 0，直接输出 Map 结果，不要求所有程序都有两个阶段。

## 输入：切片不等于记录

InputFormat 规划逻辑 InputSplit，一个切片对应一个逻辑 MapTask。RecordReader 再把切片解释成输入记录。默认 TextInputFormat 通常按行产生 `LongWritable` 字节偏移与 `Text` 行内容。

![作业从输入到输出的整体关系](./images/model-ae18e8d7a0.png)

MapTask 数量与同时运行数量不同：前者来自切片，后者还受资源调度限制。任务失败可能产生多次 task attempt，不能把每次尝试当作新的逻辑输入切片。

## Shuffle：分区、排序与传输

![Map 侧缓存、溢写与合并](./images/model-49e629d628.png)

有 Reducer 的作业中，Map 输出按分区和键组织，先缓存，再按阈值溢写到本地磁盘，最后合并为可供各 Reducer 拉取的结果。默认 `mapreduce.task.io.sort.mb=100` MiB、`mapreduce.task.io.sort.factor=10`，增大缓存需要同时考虑任务堆内存与实际 IO 瓶颈。

![Reduce 侧拉取与分组处理](./images/model-5bbcacd487.png)

Reducer 拉取各 Mapper 属于自身分区的数据，并在内存或磁盘上合并。排序比较器决定次序，分组比较器决定哪些键进入同一次 `reduce` 调用，两者可以不同。普通 Reduce 输入组按键有序，不保证用户任意写出的 value 有序。

## MapTask 与 ReduceTask 的内部阶段

![MapTask 的读取、映射、收集和溢写](./images/model-f4a7a619ec.png)

在新 API 中，用户通过 `context.write` 写出，随后进入收集、分区与排序逻辑。溢写通常在缓存达到阈值时启动，而非必须等到全部填满。Combiner 可能在适当阶段执行，但允许执行零次或多次。

![ReduceTask 的复制、合并与归约](./images/model-656cd82a3c.png)

Reduce 侧的复制可以与其他 Mapper 运行重叠，不必等到全部 Map 完成才启动整个 Reduce 尝试。真正归约相应分组需要完整的该组输入。输出写到哪里由 OutputFormat 决定，默认常见实现是 TextOutputFormat，不限定一定为 HDFS。

## 接口与数据类型速查

| 环节 | 配置或接口 | 需要保证的条件 |
| --- | --- | --- |
| 输入 | InputFormat、RecordReader | 记录边界正确，切片不会重复丢失记录 |
| 映射 | Mapper 的 setup/map/cleanup | 输入与输出类型匹配 |
| 分区 | Partitioner | 同一分组进入同一 Reducer，分区号有效 |
| 排序 | WritableComparable / RawComparator | 比较满足一致性、传递性 |
| 局部合并 | Combiner | 执行次数变化不改变最终结果 |
| 归约 | Reducer 的 setup/reduce/cleanup | 不依赖可复用对象的旧引用 |
| 输出 | OutputFormat、RecordWriter | 正确提交、关闭和处理任务重试 |

常用类型包括 BooleanWritable、ByteWritable、IntWritable、LongWritable、FloatWritable、DoubleWritable、Text、MapWritable、ArrayWritable 与 NullWritable。自定义值实现 Writable；用作默认排序键时通常实现 WritableComparable，或者提供相应比较器与序列化支持。

## 并行度和输出文件数

```java
job.setNumReduceTasks(4);
```

Reducer 数量需要结合键分布、单任务工作量和可用资源决定。默认 HashPartitioner 的公式是 `(key.hashCode() & Integer.MAX_VALUE) % numReduceTasks`。当只配置一个 Reducer 时，框架可直接使用分区 0。

默认文件输出中，成功的各输出任务通常对应各自的 part 文件；自定义输出、多路输出、压缩和 LazyOutputFormat 会改变具体文件数量。多个 Reducer 的局部有序不等于全局有序；全局排序也可以通过范围分区等方式实现，不只限于一个 Reducer。

MapReduce 适合大规模离线批处理，任务启动和落盘使低延迟查询、持续流处理与多轮迭代成本不同。复杂工作可以组成多个作业的 DAG，但中间物化需要纳入成本。失败重试也有次数、故障范围和程序正确性的限制。

完整编程模型见 [MapReduce Tutorial 3.1.3](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/MapReduceTutorial.html)。
