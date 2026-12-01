---
title: HDFS：测量集群读写吞吐
image: ./images/benchmark-cover.webp
published: 2026-12-01
description: 运行 TestDFSIO 读写测试，理解吞吐、任务平均速率与测试条件对结果的影响。
tags: [HDFS, Hadoop]
category: HDFS
slug: hdfs/benchmark
series: HDFS 生产运维与优化
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/%E7%94%9F%E4%BA%A7%E8%B0%83%E4%BC%98/HDFS%20%E9%9B%86%E7%BE%A4%E6%B5%8B%E5%8E%8B/
---

复制一次小文件的耗时，很难代表整个集群的吞吐。TestDFSIO 会让多个任务读写一组测试文件；只有同时记录文件数量、大小、副本、并发和磁盘状态，结果才具有比较意义。

## 先确定测试范围和容量

本例使用 Hadoop 3.1.3 的 TestDFSIO。测试会产生真实数据和 MapReduce 负载，应在实验集群中进行。10 个 128 MiB 文件共 1280 MiB 逻辑数据，三副本还需要约三倍内容空间以及额外开销。

测试前记录可用节点、队列、内存预算、副本数、磁盘类型和当前负载。测试文件数量决定测试工作项，不存在“CPU 核数减一”或“内存数值减一”的通用取值规则。实际同时运行多少 MapTask 仍由调度资源决定。

## 写入，再读取相同测试数据

```bash
test_jar="$HADOOP_HOME/share/hadoop/mapreduce/hadoop-mapreduce-client-jobclient-3.1.3-tests.jar"
hadoop jar "$test_jar" TestDFSIO -write -nrFiles 10 -fileSize 128MB
hadoop jar "$test_jar" TestDFSIO -read -nrFiles 10 -fileSize 128MB
```

先确认测试使用的目录没有其他人的数据，具体路径和可选项用 `hadoop jar "$test_jar" TestDFSIO -help` 查询。读测试依赖前一步创建的数据。

![TestDFSIO 写测试的任务执行示例](./images/benchmark-3cbf4250f5.png)

图中可以观察任务数量和执行过程。不要把截图中的机器容量或完成时间作为当前集群的预期结果。

命令输出与命令本身分开保存。下面是一组用于解释字段的示例摘要：

```text
Number of files: 10
Total MBytes processed: 1280
Throughput mb/sec: 1.61
Average IO rate mb/sec: 1.9
IO rate std deviation: 0.76
Test exec time sec: 133.05
```

## 正确解释三个速率字段

设第 i 个任务处理的数据为 `bᵢ` MiB，IO 时间为 `tᵢ` 秒：

| 字段 | 含义 |
| --- | --- |
| Total MBytes processed | 所有测试文件处理量之和，不是单文件大小 |
| Throughput | `Σbᵢ / Σtᵢ`，按任务 IO 时间累计计算 |
| Average IO rate | 各任务速率 `bᵢ/tᵢ` 的算术平均 |
| IO rate std deviation | 任务速率的标准差，不是方差 |
| Test exec time | 整次测试的执行时长，含作业相关开销 |

这些指标都不能简单乘以文件数量就当成端到端集群吞吐。若要计算业务视角吞吐，应明确用逻辑数据量除以哪段实际墙钟时间。

![写入涉及磁盘与网络的示意](./images/benchmark-27e54a0602.png)

副本会放大网络和磁盘工作量，但不能仅用“测试速度 × 文件数 × 副本数”还原网卡吞吐。需要同时观察网卡计数、磁盘吞吐、CPU 和任务位置。

## 为什么读测试可能很快

读结果受操作系统缓存、数据本地性、文件大小和并发影响。任务运行在具有副本的节点上，可能减少跨机传输；但“本地”也不自动意味着启用了短路读取，更不能只凭结果断言完全没有网络流量。

比较测试时应记录缓存冷热状态、重复次数和数据量。小规模热缓存测试不能推导大规模冷数据性能。

若任务因内存超限退出，先看容器日志和真实资源预算，调整任务需求或队列配置。不要为了让测试通过就无条件关闭物理和虚拟内存检查。本文测试也不需要启动 Python HTTP 服务。

指标计算以 [TestDFSIO 3.1.3 源码](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-mapreduce-project/hadoop-mapreduce-client/hadoop-mapreduce-client-jobclient/src/test/java/org/apache/hadoop/fs/TestDFSIO.java)为准。
