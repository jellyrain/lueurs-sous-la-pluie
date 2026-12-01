---
title: HDFS：理解文件块、副本与节点分工
image: ./images/architecture-cover.webp
published: 2026-12-01
description: 理解 HDFS 的文件块、数据副本、元数据与适用场景，判断文件怎样分布在节点上。
tags: [HDFS, Hadoop]
category: HDFS
slug: hdfs/architecture
series: HDFS 原理与文件操作
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/HDFS/HDFS%E6%A6%82%E8%BF%B0/
---

把一个大文件上传到 HDFS 后，文件并不是完整地落在某一台服务器上。客户端看到的是目录和文件，底层保存的是分散的数据块及其副本。理解这两层视角，才能读懂上传、读取和故障恢复时的行为。

## 文件、块和副本分别是什么

HDFS 是通过目录树访问文件的分布式文件系统。文件内容按块保存在 DataNode 的磁盘上，目录和文件属性由 NameNode 管理。

在 Hadoop 3.1.3 中，`dfs.blocksize` 的默认值是 134217728 字节，即 128 MiB。它是块容量上限，不是每个文件至少消耗的磁盘空间：1 KiB 文件不会因为块大小是 128 MiB 就填满 128 MiB。Hadoop 1.x 的常见默认值为 64 MiB，查询当前配置比凭版本记忆更可靠。

一个 300 MiB 文件按 128 MiB 切分时，有两个完整块和一个 44 MiB 的尾块。若每块保存 3 份副本，文件内容的原始存储量约为 900 MiB，另外还有校验和、元数据等开销。

```bash
hdfs getconf -confKey dfs.blocksize
hdfs getconf -confKey dfs.replication
hdfs fsck /user/hadoop/demo/input -files -blocks -locations
```

`fsck` 可以对照文件看到实际块和副本位置；块大小和副本数还可能由文件创建时的选项指定。

## 谁管理什么

| 角色 | 职责 |
| --- | --- |
| NameNode | 命名空间、权限、文件到块的映射、块放置与副本管理 |
| DataNode | 数据块读写、校验、心跳和块报告 |
| 客户端 | 查询元数据，与 DataNode 传输内容 |
| SecondaryNameNode | 定期生成元数据检查点 |

NameNode 不承载文件正文传输。SecondaryNameNode 也不是自动接替 NameNode 的备用节点；高可用与检查点见[元数据和心跳](../metadata/)。

## 为什么偏向大文件和顺序读写

较大的块减少块管理开销，也有助于以流式方式处理数据。大量小文件会增加 NameNode 中目录、文件和块的元数据，并增加文件打开、任务启动等成本。

块过小会增加元数据与任务管理开销；块过大则可能减少可用的输入并行度、增加负载不均。不能把“大块读取更久”直接推导为“顺序吞吐更慢”，应结合读取方式和计算切片衡量。

HDFS 支持创建、追加以及受约束的截断等操作，但不提供一般文件系统式的任意位置原地覆盖。一个文件同一时刻由一个写入者持有写租约；这不等于应用里的所有线程都不能协调使用同一写入流。

副本和任务重试提高可用性，但容错能力受副本分布、故障范围和剩余容量限制。HDFS 适合大文件的高吞吐访问，不以毫秒级随机访问或大量交互式小文件操作为主要目标。

设计原则见 [HDFS Architecture](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsDesign.html)，参数见 [HDFS 3.1.3 默认配置](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/hdfs-default.xml)。
