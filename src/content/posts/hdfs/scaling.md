---
title: HDFS：增加节点、退役节点与均衡数据
image: ./images/scaling-cover.webp
published: 2026-12-01
description: 配置节点准入和退役流程，在确认副本完整后调整容量并运行数据均衡。
tags: [HDFS, Hadoop]
category: HDFS
slug: hdfs/scaling
series: HDFS 生产运维与优化
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/%E7%94%9F%E4%BA%A7%E8%B0%83%E4%BC%98/HDFS%20%E9%9B%86%E7%BE%A4%E6%89%A9%E5%AE%B9%E5%8F%8A%E7%BC%A9%E5%AE%B9/
---

加入一台新服务器后，旧数据不会立刻平均搬过去；准备移除服务器时，也不能直接关机。扩容关注节点准入和数据均衡，缩容则先迁移副本并确认退役完成。

## 为新节点准备一致配置

以下以 Hadoop 3.1.3、新节点 `hadoop105` 为例。准备 Java、Hadoop、主机名解析、时间同步和独立的 DataNode 数据目录，复制配置后核对 `fs.defaultFS` 指向已有 NameNode。**不要在新节点格式化 NameNode，也不要复制其他 DataNode 的数据目录或身份文件。**

`workers` 影响批量启停脚本，不是服务端唯一准入规则。DataNode 的 include/exclude 文件是管理节点成员的手段，也不能代替身份认证和网络访问控制。

## 配置 include 与 exclude

在 NameNode 的 `hdfs-site.xml` 中指定本地文件路径：

```xml
<property><name>dfs.hosts</name><value>/opt/module/hadoop-3.1.3/etc/hadoop/include</value></property>
<property><name>dfs.hosts.exclude</name><value>/opt/module/hadoop-3.1.3/etc/hadoop/exclude</value></property>
```

首次启用 include 时，应列出所有计划保留的节点，而不是只写新增节点。例如：

```text
hadoop102
hadoop103
hadoop104
hadoop105
```

exclude 初始为空。文件存在并可由 NameNode 读取后，按配置项的生效方式安排加载；配置文件路径首次改变时应遵循维护流程，不能概括为所有变更都必须重启整集群。以后修改已配置路径下的名单，可执行：

```bash
hdfs dfsadmin -refreshNodes
```

在 hadoop105 启动 DataNode 后核对：

```bash
hdfs --daemon start datanode
hdfs dfsadmin -report
```

NodeManager 属于另一套资源管理服务。若也增加计算资源，需要配置并启动 `yarn --daemon start nodemanager`，以及按 YARN 的准入规则核对节点状态。

## 让已有数据逐步分布到新节点

新节点加入不意味着旧块立即搬迁。选择业务低峰在适合的管理客户端运行：

```bash
hdfs balancer -threshold 10
```

也可以使用 `$HADOOP_HOME/sbin/start-balancer.sh -threshold 10` 后台启动，通过 `stop-balancer.sh` 停止。Balancer 是客户端工具进程，不需要另部署一个“Rebalance Server”。它会产生搬迁流量，应观察运行日志与业务负载。

threshold 是与集群平均利用率比较的容忍阈值，单位为百分点，不等于保证任意两台机器利用率之差不超过 10%。单节点内部多磁盘间的均衡使用 [DiskBalancer](../configuration/)。

## 退役之前先搬走副本

将 `hadoop105` 写入已配置的 exclude 文件，刷新并观察状态：

```bash
hdfs dfsadmin -refreshNodes
hdfs dfsadmin -report
```

![DataNode 正在退役的界面状态](./images/scaling-cb05dadd03.png)

`Decommission In Progress` 表示还在等待满足块放置与复制条件。此时不要直接停机。检查剩余节点数量、空间、不可用卷、低副本块与搬迁进度。

![DataNode 退役完成的界面状态](./images/scaling-47a5c30b3c.png)

只有确认所需块在其他节点上达到退役完成条件、状态为 `Decommissioned` 后，才停止该 DataNode。YARN 的任务排空与 NodeManager 停止需要另行处理。若剩余容量或节点数不足，应补足资源；降低副本数是可用性策略变更，不能当作强行完成退役的默认操作。

配置与流程见 [HDFS User Guide](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsUserGuide.html)和 [HDFS Commands](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HDFSCommands.html)。
