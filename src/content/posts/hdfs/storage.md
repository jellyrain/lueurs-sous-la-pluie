---
title: HDFS：选择存储策略并处理小文件
image: ./images/storage-cover.webp
published: 2026-12-01
description: 比较副本与纠删码、冷热存储、HAR 与输入合并，分别解决容量和小文件开销。
tags: [HDFS, Hadoop]
category: HDFS
slug: hdfs/storage
series: HDFS 生产运维与优化
seriesOrder: 5
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/%E7%94%9F%E4%BA%A7%E8%B0%83%E4%BC%98/HDFS%20%E5%AD%98%E5%82%A8%E4%BC%98%E5%8C%96/
---

磁盘容量不足和文件数量太多是两类问题。纠删码与存储策略改变数据如何落盘；归档、上游合并和输入切片影响文件数量或计算任务数量。先识别瓶颈，再选择对应办法。

## 先分清要减少哪种开销

| 问题 | 可考虑的方向 | 不会自动解决的部分 |
| --- | --- | --- |
| 冗余数据占空间 | 纠删码 | 小文件数量、元数据数量 |
| 冷热数据成本不同 | 存储类型与策略 | 自动识别业务冷热程度 |
| 原生小文件太多 | 上游合并、HAR | 原文件自动删除 |
| MapTask 太多 | CombineTextInputFormat | HDFS 文件数量 |
| 很小作业启动开销大 | uber task | 所有任务通用的 JVM 复用 |

本文参数以 Hadoop 3.1.3 为准。

## 纠删码的空间与节点条件

RS-6-3 使用 6 个数据单元和 3 个校验单元，完整条带的理论冗余比例约为 1.5 倍，而三副本约为 3 倍。实际空间还受文件大小、尾条带和实现开销影响，不能承诺所有文件都节省一半空间。

`1024k` 表示 cell size，不是整个文件或整个条带组的长度。RS-3-2 需要 3 个数据单元加 2 个校验单元；RS-10-4 为 10 加 4；XOR-2-1 为 2 加 1；LEGACY 标识使用另一种编码实现。可用策略及启用状态通过命令检查：

```bash
hdfs ec -listPolicies
```

RS-3-2 至少需要满足对应单元数的可用节点，并考虑机架与放置条件。它不适用于本系列仅三节点的默认实验拓扑。准备足够节点的独立测试集群后，管理员可执行：

```bash
hdfs ec -enablePolicy -policy RS-3-2-1024k
hdfs dfs -mkdir -p /user/hadoop/ec-demo
hdfs ec -setPolicy -path /user/hadoop/ec-demo -policy RS-3-2-1024k
hdfs ec -getPolicy -path /user/hadoop/ec-demo
```

目录策略影响此后创建并继承策略的文件，不会自动重编码已有文件。纠删码改变恢复、网络和 CPU 成本，支持的操作也与普通副本文件不同，详见 [HDFS Erasure Coding](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HDFSErasureCoding.html)。

## 存储策略需要真实的存储类型

![SSD、DISK 与 ARCHIVE 等存储类型的策略组合](./images/storage-6f90cac525.png)

先在 DataNode 数据目录中按实际设备配置类型，例如 `[SSD]file:///ssd/hadoop/dn`、`[DISK]file:///disk/hadoop/dn`。标签不会把普通硬盘变成 SSD，也不会自行测量业务热度。

```bash
hdfs storagepolicies -listPolicies
hdfs storagepolicies -setStoragePolicy -path /user/hadoop/cold -policy COLD
hdfs storagepolicies -getStoragePolicy -path /user/hadoop/cold
hdfs fsck /user/hadoop/cold -files -blocks -locations
hdfs dfsadmin -report
```

`/user/hadoop/cold` 需事先创建。变更策略后，已有副本并不保证立即搬迁；可按版本支持使用 Mover 等工具满足策略，并检查实际存储类型。`-unsetStoragePolicy` 恢复继承语义。详见 [Archival Storage](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/ArchivalStorage.html)。

## 将小文件打成 HAR

小文件占用自己的实际字节数，不会每个都填满一个 128 MiB 块；主要额外成本是元数据和文件操作。每个对象固定 150 字节的说法不足以估算真实集群。

准备一个只含可归档文件的 HDFS 目录 `/user/hadoop/small-input`，在尚无同名归档的目标中运行：

```bash
hdfs dfs -mkdir -p /user/hadoop/archives
hadoop archive -archiveName input.har -p /user/hadoop/small-input \
  /user/hadoop/archives
hdfs dfs -ls /user/hadoop/archives/input.har
hdfs dfs -ls har:///user/hadoop/archives/input.har
```

普通 `hdfs://` 视角看到索引与 part 文件，`har://` 视角看到归档内部的原始路径。验证内容后可按计划处理源文件；创建归档不会自动删除它们，所以源文件仍在时不会立即释放那部分 NameNode 元数据。

需要取回文件时复制到新目录，不覆盖根目录：

```bash
hdfs dfs -mkdir -p /user/hadoop/restored
hdfs dfs -cp 'har:///user/hadoop/archives/input.har/*' /user/hadoop/restored/
```

HAR 本身不等于压缩，也不支持像普通目录一样随意改写内部条目。见 [Hadoop Archives](https://hadoop.apache.org/docs/r3.1.3/hadoop-archives/HadoopArchives.html)。

## 小作业的计算侧优化

CombineTextInputFormat 在提交作业时把多个输入片段组合成逻辑切片，减少 Mapper 数量；文件仍然是原来的文件。配置示例见[输入切片](../../mapreduce/input/)。

uber 模式让满足限制的小作业任务在 ApplicationMaster 内执行，和一般的跨任务 JVM 复用不是同一个机制。可在提交时单独开启：

```bash
hadoop jar demo.jar demo.WordCount \
  -Dmapreduce.job.ubertask.enable=true input output-uber-1
```

Hadoop 3.1.3 的默认限制包括最多 9 个 MapTask、1 个 ReduceTask，以及输入大小和内存等条件。`mapreduce.job.ubertask.maxbytes` 的默认计算可参照块大小，不应写一个空 XML 值。开启也不保证该作业一定采用 uber，需检查作业日志。参数见 [MapReduce 默认配置](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/mapred-default.xml)。
