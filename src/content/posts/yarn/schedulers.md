---
title: YARN：比较队列调度与资源公平
image: ./images/schedulers-cover.webp
published: 2026-12-01
description: 比较 FIFO、Capacity 与 Fair 调度器，理解容量保证、共享资源和 DRF。
tags: [YARN, Hadoop]
category: YARN
slug: yarn/schedulers
series: YARN 资源管理与调度
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Yarn/Yarn%E8%B0%83%E5%BA%A6%E5%99%A8%E5%92%8C%E8%B0%83%E5%BA%A6%E7%AE%97%E6%B3%95/
---

多个团队共用一套集群时，调度器需要决定谁先得到资源、谁至少应得到多少，以及空闲资源能否借用。队列策略决定的是资源分配，具体任务如何推进仍由各应用管理。

## 调度器解决资源分配问题

| 调度器 | 组织方式 | 需要关注的行为 |
| --- | --- | --- |
| FIFO | 按队列顺序满足应用需求 | 大作业可能让后来的小作业等待 |
| Capacity | 层级队列与容量保证 | 容量、最大容量、用户限制、队列内排序 |
| Fair | 层级队列、权重与公平份额 | min/max、权重、应用与队列内策略 |

Hadoop 3.1.3 的 Apache 原生配置默认使用 CapacityScheduler。调度决定谁获得资源，不意味着高优先应用一定立即终止并夺走已有容器；抢占有独立配置和条件。

## FIFO 与容量队列

![FIFO 顺序分配的示意](./images/schedulers-306df9e2fe.png)

FIFO 易于理解，但当排头应用持续有很大需求时，后续应用可能等待。单纯按提交顺序不能为多个团队表达独立的容量保证。

![容量队列共享集群的示意](./images/schedulers-a0b4bb1001.png)

Capacity 的容量是在竞争存在时的保证基础，空闲资源可以在允许的上限内借用，不等于把磁盘上的机器永久切成几个固定池。

![容量调度选择队列与应用的过程](./images/schedulers-0bf5af829d.png)

队列和应用的选择还受到层级、已用资源、用户限制、资源请求、本地性及排序策略影响。不能仅凭一张流程图推导所有作业的精确完成次序。

## Fair 的份额与饥饿

![FairScheduler 的资源共享示意](./images/schedulers-9981858da3.png)

![当前使用量与目标份额的差距](./images/schedulers-6b26ea02fe.png)

比较份额时要说明应用的实际需求、权重、最小资源和容器大小。一个没有待运行任务的应用不会因为“公平”而被强行分配无用资源。

![按公平策略比较应用需求](./images/schedulers-ac365b602d.png)

Fair 队列可以选择 fair、fifo、drf 等内部策略。把某个 Fair 队列设置为 fifo，不会使整个调度器变成 CapacityScheduler。

![公平调度中的队列和应用选择](./images/schedulers-2ddfe1488d.png)

图中的排序过程只是理解当前需求与份额差距的辅助；实际行为应结合当前配置、请求大小和调度指标检查。

## DRF 为什么同时看内存与 CPU

![多资源条件下的主导份额比较](./images/schedulers-4ae8a5486e.png)

假设总资源为 100 GiB 内存、100 vcore。应用 A 已用 20 GiB、10 vcore，主导份额是 `max(20%,10%)=20%`；B 已用 10 GiB、30 vcore，主导份额是 30%。DRF 以主导份额为比较基础，还要考虑权重和需求。

Capacity 的默认资源计算器主要按内存比较；需要以 DRF 同时考虑内存和 CPU 时，应显式配置相应资源计算器。不能因为定义了 vcore，就认为所有调度器默认按同一多资源规则比较，也不把网络带宽视为本例已配置的调度资源。

配置实验见[多队列提交](../queues/)，正式语义见 [CapacityScheduler](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/CapacityScheduler.html)和 [FairScheduler](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/FairScheduler.html)。
