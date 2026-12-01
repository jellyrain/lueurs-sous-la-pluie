---
title: Hadoop：把存储、计算与资源管理连起来
image: ./images/intro-cover.webp
published: 2026-12-01
description: 从一个离线统计任务出发，认识 HDFS、MapReduce、YARN 的分工与适用场景。
tags: [Hadoop]
category: Hadoop
slug: hadoop/intro
series: Hadoop 入门与集群搭建
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hadoop%E7%AE%80%E4%BB%8B/
---

一份日志超过一台机器的存储与处理能力时，可以把数据分散存放，再把计算安排到多台机器上。Hadoop 把这件事拆成存储、资源调度和批处理三个部分。先看清各部分的边界，再决定是否需要这样的集群。

## 从一份访问日志开始

假设每天生成一批访问日志，需要统计每个页面的访问次数。数据已经超过单机磁盘容量，而结果只需在第二天生成。这种大文件、顺序扫描、离线汇总的工作适合用来理解 Hadoop。

| 部分 | 在这个任务中的职责 | 主要角色 |
| --- | --- | --- |
| HDFS | 分块保存日志，并维护数据冗余 | NameNode、DataNode |
| YARN | 为应用分配内存和 CPU 等资源 | ResourceManager、NodeManager |
| MapReduce | 读取记录、按页面分组并汇总次数 | Mapper、Reducer、作业 ApplicationMaster |

Hadoop Common 提供配置、文件系统接口、序列化等公共组件。Hadoop 生态则是更宽泛的说法，还包含与这些组件配合的其他项目。

## 文件如何保存

NameNode 管理目录、权限、文件与块的对应关系；DataNode 保存块及校验信息。客户端先向 NameNode 查询位置，再与 DataNode 传输文件内容。

副本让单个磁盘或节点故障时仍有机会读取数据，但不能保证任何故障组合下都不丢失数据，也不能代替独立备份。纠删码是另一种数据冗余方式，适用条件见[存储策略与小文件](../../hdfs/storage/)。

SecondaryNameNode 定期合并 FsImage 与 Edits，生成检查点，帮助控制编辑日志增长。它不提供自动故障切换；HDFS HA 使用 Active/Standby NameNode 等组件。

## 任务如何获得资源

ResourceManager 接收应用申请并调度集群资源；NodeManager 管理本节点上的容器。每个应用的 ApplicationMaster 向 ResourceManager 申请容器，并协调自身的任务。

Container 是运行应用所需的一组资源及执行环境，不等同于 Docker 容器。输入切片属于具体计算框架的工作，也不是所有 ApplicationMaster 都负责切分文件。YARN 自 Hadoop 2 引入，在 Hadoop 3 中仍然使用。

## 计算如何并行

以页面计数为例，Mapper 把每条日志转换为 `(页面, 1)`。Shuffle 将相同页面的记录送到同一个 Reducer，Reducer 再求和。失败的任务可以重试，但并行执行仍受数据分布、网络、磁盘和调度开销限制。

低延迟单条查询、频繁随机更新、大量很小的文件，通常不能直接从这种批处理模型中获益。是否需要 Hadoop，应先比较数据规模、完成时限和运维成本。

## 生态项目各自解决什么问题

![Hadoop 生态项目与数据流](./images/intro-bb99f3d4f2.png)

图中从数据采集、存储到计算与查询排列项目。它适合作为角色索引，具体版本的组合需要另外核对。

| 项目 | 主要用途 |
| --- | --- |
| Sqoop | 关系数据库与 Hadoop 之间的批量数据传输 |
| Flume | 日志采集、聚合与传输 |
| Kafka | 事件流存储与发布订阅 |
| Spark | 分布式计算，可读取 HDFS 等存储中的数据 |
| Flink | 有状态的流处理，也支持有界数据 |
| Oozie | Hadoop 作业工作流编排 |
| HBase | 面向列族的分布式键值存储 |
| Hive | 通过表元数据和 SQL 组织离线分析 |
| ZooKeeper | 少量协调状态、会话和成员信息 |

这些名字不代表搭建集群时必须全部安装，也不构成当前产品推荐清单。Apache 原生发行包与商业发行版的配置、支持周期和管理工具存在差异。本系列使用 Apache 发行包，版本与路径见[准备环境](../environment/)。

组件边界见 [Apache Hadoop 项目说明](https://hadoop.apache.org/)与 [Hadoop 3.1.3 集群部署文档](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-common/ClusterSetup.html)。
