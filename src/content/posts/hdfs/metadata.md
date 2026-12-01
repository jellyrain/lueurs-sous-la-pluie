---
title: HDFS：理解元数据检查点与数据节点心跳
image: ./images/metadata-cover.webp
published: 2026-12-01
description: 理解 FsImage、Edits、检查点和块报告，区分 SecondaryNameNode 与高可用备用节点。
tags: [HDFS, Hadoop]
category: HDFS
slug: hdfs/metadata
series: HDFS 原理与文件操作
seriesOrder: 5
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/HDFS/NameNode%E5%92%8CSecondaryNameNode/
---

目录树由 NameNode 管理，数据块由 DataNode 保存。两者使用检查点、编辑日志、心跳和块报告维持不同层面的状态。本篇把这些状态的来龙去脉讲清楚，也说明 SecondaryNameNode 能做什么。

## 内存状态如何变成可恢复的元数据

NameNode 运行时在内存中维护命名空间。磁盘上的 **FsImage** 保存某个事务点的命名空间镜像，**Edits** 记录后续变更。重启时通过镜像和其后的完整事务日志重建状态，实际块位置则由 DataNode 报告补充。

客户端的元数据修改按持久化协议写入编辑日志，不能把 FsImage 当作每次请求都会更新的文件。镜像本身也不包含可用于直接恢复最新块位置的实时 DataNode 列表。

## SecondaryNameNode 生成检查点

![NameNode 与 SecondaryNameNode 的检查点过程](./images/metadata-636fb92888.png)

SecondaryNameNode 周期性检查是否达到时间或事务阈值，请求 NameNode 滚动编辑日志，取得相应镜像与日志，合并后上传新的检查点。它需要容纳命名空间的内存，并不是一个轻量的“备份小服务”。

| Hadoop 3.1.3 参数 | 默认值 | 单位与用途 |
| --- | --- | --- |
| `dfs.namenode.checkpoint.period` | 3600 | 秒，检查点时间间隔 |
| `dfs.namenode.checkpoint.txns` | 1000000 | 事务数阈值 |
| `dfs.namenode.checkpoint.check.period` | 60 | 秒，检查事务阈值的周期 |

调整时写入 `hdfs-site.xml`，不要直接修改发行包中的 `hdfs-default.xml`。满足时间或事务条件都可能触发检查点。

SecondaryNameNode 不持续接收最新事务，也不自动接管客户端连接。要提供 HA，需要 Active/Standby NameNode、共享编辑日志和相应故障切换机制。只剩旧检查点时，恢复后可能缺少其后事务，必须先评估恢复点。

## 离线检查 FsImage 与 Edits

![NameNode 元数据目录中的文件](./images/metadata-0578a9e4b7.png)

图中是文件类型示意，实际目录由 `dfs.namenode.name.dir` 决定，本系列为 `/data/hadoop/nn/current`。事务编号随集群而变。`seen_txid` 参与事务连续性检查，不能把它理解为单独决定日志重放范围的开关。

在保留一致副本后，用真实文件名替换下例编号，在复制出的文件上运行查看器：

```bash
hdfs oiv -p XML -i /tmp/metadata-copy/fsimage_0000000000000000025 \
  -o /tmp/fsimage.xml
hdfs oev -p XML -i /tmp/metadata-copy/edits_0000000000000000012-0000000000000000013 \
  -o /tmp/edits.xml
```

OIV/OEV 是离线检查工具，不会替你修复元数据；不要把转换出的 XML 覆盖回运行目录。

## DataNode 的心跳与块报告

![DataNode 注册、报告与数据块管理](./images/metadata-5a6674c3c7.png)

DataNode 启动时注册，随后发送心跳、完整块报告和增量块报告。心跳报告健康与资源状态，响应中可以带复制、删除等指令；块报告说明当前保存哪些块。磁盘目录扫描则检查磁盘与 DataNode 内存记录的差异，它不是向 NameNode 发送完整报告的同一个动作。

| Hadoop 3.1.3 参数 | 默认值 | 单位 |
| --- | --- | --- |
| `dfs.heartbeat.interval` | 3 | 秒 |
| `dfs.namenode.heartbeat.recheck-interval` | 300000 | 毫秒 |
| `dfs.blockreport.intervalMsec` | 21600000 | 毫秒，6 小时 |
| `dfs.datanode.directoryscan.interval` | 21600 | 秒，6 小时 |

![DataNode 掉线检测参数之间的关系](./images/metadata-3fe8c6d4a1.png)

该版本的心跳过期计算包含两倍 recheck 间隔与十倍心跳间隔，按默认值为 `2 × 300000 + 10 × 3 × 1000 = 630000` 毫秒，即 10 分 30 秒。检测还受周期检查等因素影响，不是承诺在某一毫秒精确判定；stale 节点与 dead 节点也不是同一状态。

## 校验数据完整性

![块校验信息的检查示意](./images/metadata-5dab019015.png)

块数据与校验信息配合用于发现损坏。客户端读取时验证，DataNode 还会进行后台扫描。某个副本有问题时，其他健康副本可能继续提供数据并用于重新复制。

算法必须看配置，不能一律称为 CRC32：Hadoop 3.1.3 的 `dfs.checksum.type` 默认是 **CRC32C**。CRC32、CRC32C 和密码学散列不是同一个概念，完整性校验也不等于对恶意修改提供认证。

依据见 [HDFS 默认参数](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/hdfs-default.xml)、[HDFS 用户指南](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsUserGuide.html)和 [HDFS HA](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HDFSHighAvailabilityWithQJM.html)。
