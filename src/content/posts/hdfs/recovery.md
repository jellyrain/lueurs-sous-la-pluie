---
title: HDFS：检查安全模式并处理节点故障
image: ./images/recovery-cover.webp
published: 2026-12-01
description: 从日志、块状态与安全模式定位问题，区分检查点恢复和高可用切换。
tags: [HDFS, Hadoop]
category: HDFS
slug: hdfs/recovery
series: HDFS 生产运维与优化
seriesOrder: 4
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/%E7%94%9F%E4%BA%A7%E8%B0%83%E4%BC%98/HDFS%20%E6%95%85%E9%9A%9C%E6%8E%92%E9%99%A4/
---

客户端无法写入时，先查看集群处于什么状态，再决定是否需要恢复操作。安全模式、缺失块、NameNode 元数据损坏和慢磁盘有不同的证据，处理顺序也不同。

## 先保存证据，再判断故障层次

本篇面向 Hadoop 3.1.3。先保留 NameNode、DataNode 日志和元数据目录的一致副本，再查看集群状态：

```bash
hdfs dfsadmin -safemode get
hdfs dfsadmin -report
hdfs fsck /user/hadoop -files -blocks -locations
```

`fsck` 检查结果中的损坏、缺失和低副本是不同问题。检查应先使用只读选项，不加 `-delete` 或 `-move`。同时核对磁盘是否挂载、目录权限、剩余空间、主机解析和日志时间线。

## 理解启动安全模式

NameNode 启动后先接收块报告，达到条件后才开放相应写操作。Hadoop 3.1.3 相关默认值如下：

| 参数 | 默认值 | 作用 |
| --- | --- | --- |
| `dfs.namenode.safemode.threshold-pct` | 0.999 | 达到安全副本条件的块比例 |
| `dfs.namenode.safemode.min.datanodes` | 0 | 最少活跃 DataNode 数量门槛 |
| `dfs.namenode.safemode.extension` | 30000 | 达到条件后继续等待的毫秒数 |

0.999 表示比例，不能解释成“只允许少一个块”。1000 个块与一百万个块的数量差异很大；安全模式最小副本门槛也不等于文件的目标副本数。

```bash
hdfs dfsadmin -safemode wait
```

若一直无法退出，检查未上报节点和缺失块原因。`-safemode enter` 用于手动进入，`-safemode leave` 用于手动退出；手动退出不会创造缺失数据，不能当作所有写入失败的解决办法。

## NameNode 元数据损坏时怎么决定恢复路径

先检查配置的其他 NameNode 元数据目录、独立备份、完整的 FsImage 与 Edits。若使用 HA，按 HA 流程处理 Active/Standby 状态，不能套用非 HA 的检查点复制步骤。

SecondaryNameNode 可能保有可用检查点，但它的检查点不一定包含最新事务。将其目录直接覆盖回原目录并启动，可能丢失检查点之后的命名空间变更；更不能在报错后重新格式化。

只有在停止服务、保留原始副本、确认镜像与事务链的一致性和可接受恢复点后，才按当前版本的 checkpoint import 等官方流程恢复。需要恢复哪些编辑日志、丢弃哪些事务，取决于实际损坏范围，本篇不提供对未知状态通用的覆盖命令。

## 识别慢磁盘与心跳延迟

一次心跳间隔超过 3 秒，可能来自 JVM 暂停、网络、CPU 饱和或磁盘问题，不能仅凭这一点判定慢盘。结合 DataNode 卷错误、IO 延迟、吞吐、队列长度与 GC 日志定位。

`iostat` 等工具可帮助观察设备；fio 是有实际 IO 负载的基准工具，应使用明确的测试文件与合适窗口，不能直接对存有块数据的裸设备执行写测试。

## 小文件归档属于容量治理

![HAR 将小文件数据与索引组织到少量文件中的示意](./images/recovery-7f7417676a.png)

HAR 不是修复损坏文件的工具。它在归档文件中保存原路径的逻辑索引，以减少原生文件数，但源文件默认仍存在。完整归档、验证和读取示例见[存储策略与小文件](../storage/)。

恢复与安全模式依据 [HDFS User Guide](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsUserGuide.html)、[HDFS Commands](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HDFSCommands.html)与 [HDFS 默认参数](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/hdfs-default.xml)。
