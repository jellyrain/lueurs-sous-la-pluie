---
title: YARN：计算节点与任务的资源配置
image: ./images/resources-cover.webp
published: 2026-12-01
description: 根据节点容量和任务需求配置容器内存、虚拟核与 ApplicationMaster，检查资源等待。
tags: [YARN, Hadoop]
category: YARN
slug: yarn/resources
series: YARN 资源管理与调度
seriesOrder: 4
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Yarn/Yarn%E6%A1%88%E4%BE%8B%E5%AE%9E%E6%93%8D/
---

机器有多少内存，不等于容器就能全部使用。先扣除系统和服务开销，再确定节点可供调度的资源、单个容器范围以及 Map/Reduce 任务申请量，才能判断并发为何受限。

## 从节点预算算起

![节点与容器资源配置的关系](./images/resources-63dbc93b85.png)

本篇按 Hadoop 3.1.3 说明。节点物理内存先扣除系统、HDFS 守护进程和其他应用，再得到可以交给 YARN 容器的预算。vcore 是调度资源单位，不自动提供物理核独占；是否实际限制 CPU 还依赖执行器和隔离配置。

![实验机器上的资源预算示意](./images/resources-ee68de6d63.png)

假设一台实验机有 8 GiB 内存，预留其他用途后将 4096 MiB、4 vcore 交给 NodeManager。这是显式预算，不是所有机器的最优比例。

## 配置节点与容器边界

在 `yarn-site.xml` 中设置：

```xml
<property><name>yarn.nodemanager.resource.detect-hardware-capabilities</name><value>false</value></property>
<property><name>yarn.nodemanager.resource.memory-mb</name><value>4096</value></property>
<property><name>yarn.nodemanager.resource.cpu-vcores</name><value>4</value></property>
<property><name>yarn.scheduler.minimum-allocation-mb</name><value>1024</value></property>
<property><name>yarn.scheduler.maximum-allocation-mb</name><value>2048</value></property>
<property><name>yarn.scheduler.minimum-allocation-vcores</name><value>1</value></property>
<property><name>yarn.scheduler.maximum-allocation-vcores</name><value>2</value></property>
```

节点总资源与每个容器的最小、最大申请是不同层次。队列还可能设置更小的上限，申请超过有效上限时会被拒绝，不能靠设置较大的 Java 堆越过调度限制。

原生配置与实际回退值需要区分：

| Hadoop 3.1.3 属性 | 原始默认或条件 |
| --- | --- |
| `resource.memory-mb` | 默认 -1；不开硬件检测等情况下回退 8192 MiB |
| `resource.cpu-vcores` | 默认 -1；不开硬件检测等情况下回退 8 |
| `resource.detect-hardware-capabilities` | 默认 false |
| `resource.count-logical-processors-as-cores` | 默认 false，影响满足条件的自动检测 |
| `resource.pcores-vcores-multiplier` | 默认 1.0，参与自动推导 vcore |
| scheduler 最小内存 / 最大内存 | 默认 1024 / 8192 MiB |
| scheduler 最小 / 最大 vcore | 默认 1 / 4 |

表中缩写的属性均位于 `yarn.nodemanager.` 或 `yarn.scheduler.` 前缀下；应查询完整默认配置，不能把回退值称为 XML 中写死的硬件探测结果。

## 给任务和 AM 留出独立预算

以下为 `mapred-site.xml` 的实验示例：

```xml
<property><name>yarn.app.mapreduce.am.resource.mb</name><value>1024</value></property>
<property><name>yarn.app.mapreduce.am.command-opts</name><value>-Xmx768m</value></property>
<property><name>mapreduce.map.memory.mb</name><value>1024</value></property>
<property><name>mapreduce.map.java.opts</name><value>-Xmx768m</value></property>
<property><name>mapreduce.reduce.memory.mb</name><value>1536</value></property>
<property><name>mapreduce.reduce.java.opts</name><value>-Xmx1152m</value></property>
<property><name>mapreduce.map.cpu.vcores</name><value>1</value></property>
<property><name>mapreduce.reduce.cpu.vcores</name><value>1</value></property>
```

JVM 堆不能占满容器预算，还要容纳线程栈、元空间、原生内存和其他开销。该版 Map/Reduce memory.mb 原始默认 -1，可能从 Java opts 等条件推导；没有相应配置时再使用回退值，不应简单声称默认永远固定为 1024。

三节点总预算为 12288 MiB 时，扣掉一个 1024 MiB AM，内存上最多还容纳 11 个 1024 MiB 的任务容器；实际并发还受节点碎片、CPU、队列份额、AM 上限和其他应用影响。它是预算上界，不是保证。

## 资源不足时看什么

```bash
yarn node -list -all
yarn application -list -appStates ACCEPTED,RUNNING
yarn queue -status default
```

结合 RM 页面检查 AM 是否拿到容器、队列是否达到用户或应用限制、容器请求能否放入单节点。总空闲资源够大，也可能因为每台节点的空闲空间都小于一个请求而无法分配。

`yarn.resourcemanager.scheduler.client.thread-count` 默认 50，控制处理调度接口请求的 RPC 线程池，不是最多 50 个任务，也没有“不能超过集群 CPU 核数之和”的通用规则。

## 物理与虚拟内存检查分开诊断

![容器内存超限诊断的示例](./images/resources-e5179bb235.png)

进程虚拟地址空间与实际驻留物理内存不同。`yarn.nodemanager.vmem-check-enabled` 控制虚拟内存检查，`pmem-check-enabled` 控制物理内存检查；`vmem-pmem-ratio` 的默认比例为 2.1。先读日志确认触发了哪一种限制，再检查堆、原生库、进程树和系统执行器。

关闭检查不会增加机器物理内存，也不能概括成某个 Linux 版本和 Java 8 的“内存不共用”问题。修改后要按配置生效范围维护相关服务，并再次观察，而不是默认同时关闭两种检查。

原始默认值见 [YARN 3.1.3 默认配置](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-common/yarn-default.xml)和 [MapReduce 默认配置](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/mapred-default.xml)。
