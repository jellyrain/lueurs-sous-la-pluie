---
title: HDFS：沿着一次文件读写追踪数据
image: ./images/read-write-cover.webp
published: 2026-12-01
description: 追踪客户端、NameNode 与 DataNode 之间的请求，理解写入管线、确认与副本选择。
tags: [HDFS, Hadoop]
category: HDFS
slug: hdfs/read-write
series: HDFS 原理与文件操作
seriesOrder: 4
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/HDFS/HDFS%E8%AF%BB%E5%86%99%E6%B5%81%E7%A8%8B/
---

上传时为什么先联系 NameNode，却由 DataNode 传输正文？读取时为什么同一文件可能从不同机器取数据？沿着一次完整的请求走一遍，就能把元数据查询、数据传输和失败重试分开。

## 写入：先申请文件，再建立数据管线

以 Hadoop 3.1.3、三个副本为例，客户端首先调用 NameNode 创建文件。NameNode 检查权限、路径与文件是否可创建，并授予写租约；它不会接收文件正文。

![HDFS 文件写入的请求与数据管线](./images/read-write-3e7e85ab7e.png)

沿图中的箭头区分两种交互：客户端向 NameNode 申请块位置，文件内容则沿 DataNode 管线发送。

1. 客户端为第一个块申请目标节点，NameNode 按副本放置策略返回节点列表。
2. 客户端连接第一个 DataNode，后者连接下一节点，形成复制管线。
3. 客户端将内容拆成带校验信息的数据包，发送到第一个节点，节点继续向下游转发。
4. 确认沿反方向返回。未确认的数据保留在客户端确认队列中，以便发生失败时处理。
5. 当前块完成后申请下一块；关闭文件时完成剩余发送与文件完成协议。

不是每个文件都会恰好涉及三个可用节点；实际管线与副本恢复受集群状态和配置约束。管线中节点故障时，客户端会按协议恢复并重建管线，而不是让用户手动重传每个数据包。

## 拓扑距离与副本放置

网络拓扑把节点组织成机架等层级。两个节点的距离可理解为沿树到共同祖先再到目标节点所经过的边数。

![节点在拓扑树中的距离](./images/read-write-37d08782a7.png)

距离反映配置给 Hadoop 的拓扑关系，不是实时测出的网络延迟。如果没有配置真实机架，不能假设系统已经识别了机房的物理布局。

![三副本的典型放置示意](./images/read-write-a70067d9ce.png)

默认三副本策略通常优先使用写入者所在的合适 DataNode，再把其他副本分布到远端机架及其中不同节点。客户端位置、可用节点、存储类型与放置策略会改变具体选择。不能概括为简单的“永远挑最近三台”。

## 读取：查询块位置，再从副本取内容

![HDFS 文件读取流程](./images/read-write-434ce73139.png)

客户端取得块位置后，优先向合适且较近的副本读取，按偏移拼成连续文件。读取时会验证校验和；发现副本异常时，可以尝试其他副本并报告损坏信息。

NameNode 不参与每个数据包的转发。应用既可以把读取结果写到本地文件，也可以直接流式处理，是否落到本地磁盘由应用决定。

## 用命令观察对应关系

```bash
hdfs dfs -put /tmp/notes.txt /user/hadoop/files-demo/notes-2.txt
hdfs fsck /user/hadoop/files-demo/notes-2.txt -files -blocks -locations
hdfs dfs -get /user/hadoop/files-demo/notes-2.txt /tmp/notes-2-downloaded.txt
cmp /tmp/notes.txt /tmp/notes-2-downloaded.txt
```

源文件需要事先存在，两个目标文件应尚不存在。`fsck` 展示块与节点的对应关系，`cmp` 验证应用收到的最终内容。

写入管线、拓扑和读取选择见 [HDFS Architecture](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsDesign.html)。
