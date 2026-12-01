---
title: HDFS：配置内存、数据目录与回收站
image: ./images/configuration-cover.webp
published: 2026-12-01
description: 结合实际文件数量和磁盘布局配置 NameNode、DataNode、数据目录与回收站。
tags: [HDFS, Hadoop]
category: HDFS
slug: hdfs/configuration
series: HDFS 生产运维与优化
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/%E7%94%9F%E4%BA%A7%E8%B0%83%E4%BC%98/HDFS%20%E6%A0%B8%E5%BF%83%E5%8F%82%E6%95%B0/
---

集群能启动，还不代表内存和磁盘布局适合当前数据。配置前先估算元数据规模、确认每块磁盘的挂载目录，再调整服务内存、RPC 并发和回收站；参数值要与观测结果一起检查。

## 根据元数据规模设置堆内存

本篇使用 Hadoop 3.1.3。NameNode 内存受文件、目录、块、副本位置及附加属性影响；“每对象固定多少字节”只适合粗估，不能直接推出所有集群的堆大小。

![文件与块数量影响 NameNode 内存的估算示意](./images/configuration-b978083733.png)

先统计对象数量，再结合 NameNode 指标、堆使用与 GC 情况评估。估算时应给增长、请求峰值和垃圾回收留下余量。

```bash
hdfs dfs -count /
jps -l
```

Java 8 可在获得权限后用 `jmap -heap 实际进程号` 检查堆。诊断工具本身可能影响服务，应选择合适时机。

![守护进程内存配置的示例](./images/configuration-324cc22a16.png)

图中的容量属于示例，不能据此把一台 4 GiB 机器的 3 GiB 固定分给 NameNode；系统、DataNode 和 NodeManager 也需要内存。在 `hadoop-env.sh` 为相应服务追加配置，例如：

```bash
export HDFS_NAMENODE_OPTS="${HDFS_NAMENODE_OPTS:-} -Xmx1024m"
export HDFS_DATANODE_OPTS="${HDFS_DATANODE_OPTS:-} -Xmx1024m"
```

这只是小型实验值。Hadoop 2 的启动脚本使用过 `HADOOP_NAMENODE_OPTS` 等变量，不应照搬到所有 Hadoop 3 配置；以当前版本脚本中的变量说明为准。

## RPC 线程数要和等待指标一起看

![NameNode 处理线程数量的经验估算](./images/configuration-e0505ef461.png)

经验公式只能作为初始假设。`dfs.namenode.handler.count` 影响客户端 RPC 处理线程；服务 RPC、心跳通道和请求队列还受其他配置影响，不能把它叫作唯一的“心跳并发数”。

在 `hdfs-site.xml` 中设置实验值，例如：

```xml
<property><name>dfs.namenode.handler.count</name><value>20</value></property>
```

调整前后比较 RPC 队列等待、处理时长、CPU 和 GC。线程越多并不必然越快。

## 将元数据与数据目录放到合适的磁盘

```xml
<property>
  <name>dfs.namenode.name.dir</name>
  <value>file:///data1/hadoop/nn,file:///data2/hadoop/nn</value>
</property>
<property>
  <name>dfs.datanode.data.dir</name>
  <value>file:///disk1/hadoop/dn,file:///disk2/hadoop/dn</value>
</property>
```

NameNode 的多个目录保存冗余的元数据文件；DataNode 的多个目录分散保存不同块。把两个目录放在同一物理盘上，不会获得跨磁盘故障隔离。节点的磁盘布局不同，可以使用不同的数据目录配置。

以上展示的是**新目录规划**。已有 NameNode 增加目录时必须保留一致元数据，并按维护流程停服、复制和检查，不能删除 data 目录后格式化。DataNode 的数据目录也不能随意清空。

## 区分节点内与节点间均衡

DiskBalancer 在单个 DataNode 的多个卷之间移动数据；集群 Balancer 在不同 DataNode 之间均衡。为前者先生成计划，审查路径与移动量，再执行：

```bash
hdfs diskbalancer -plan hadoop103
hdfs diskbalancer -execute /实际生成路径/hadoop103.plan.json
hdfs diskbalancer -query hadoop103
```

取消时使用 `hdfs diskbalancer -cancel /实际生成路径/hadoop103.plan.json`。计划文件位置以命令实际输出为准。相关配置与限制见 [DiskBalancer](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HDFSDiskbalancer.html)。

## 设置回收站并验证恢复

![回收站检查点与清理过程](./images/configuration-184c0103d6.png)

在 `core-site.xml` 中配置，两个参数的单位均为分钟：

```xml
<property><name>fs.trash.interval</name><value>1440</value></property>
<property><name>fs.trash.checkpoint.interval</name><value>60</value></property>
```

`fs.trash.interval=0` 表示禁用。checkpoint 间隔为 0 时使用 trash 间隔，通常应不大于保留间隔。HDFS 服务器的设置也会影响客户端实际使用的间隔。

用一个可丢弃文件验证 Shell 删除后能否在该用户 Trash 中找到。默认常见位置是 `/user/hadoop/.Trash`，实际位置可由文件系统和加密区改变。恢复时将目标文件移回原路径，并处理同名冲突。

`FileSystem.delete` 通常直接删除，程序需要显式使用 Trash API 才能实现回收站语义；网页删除是否经过 Trash 取决于具体客户端实现，不能一概而论。启用 Trash 也不替代备份。

参数定义见 [HDFS 默认配置](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/hdfs-default.xml)与 [Core 默认配置](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-common/core-default.xml)。
