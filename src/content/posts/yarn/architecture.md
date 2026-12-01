---
title: YARN：追踪应用从提交到容器运行
image: ./images/architecture-cover.webp
published: 2026-12-01
description: 理解 ResourceManager、NodeManager、ApplicationMaster 与 Container 的协作。
tags: [YARN, Hadoop]
category: YARN
slug: yarn/architecture
series: YARN 资源管理与调度
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Yarn/Yarn%E6%A6%82%E8%BF%B0/
---

一个 MapReduce 作业提交之后，YARN 负责分配执行所需的资源。ApplicationMaster 再协调具体任务；把这两个层次分开，才能看懂应用、尝试和容器之间的关系。

## 四个角色分别负责什么

![YARN 的主要角色](./images/architecture-2786a41b67.png)

以 Hadoop 3.1.3 为例，ResourceManager 管理集群资源与应用生命周期，NodeManager 管理本机容器，ApplicationMaster 协调一个应用自己的执行，Container 表示申请到的资源和运行环境。YARN 不限定应用必须采用 MapReduce。

容器至少涉及内存与虚拟核；vcore 是调度抽象，不自动等于物理核独占，也不意味着默认已经对磁盘和网络带宽实施同样的调度隔离。

## 从提交应用到启动任务

![客户端、ResourceManager、ApplicationMaster 与 NodeManager 的交互](./images/architecture-0cf1d062d5.png)

1. 客户端准备应用资源与提交上下文，向 ResourceManager 申请并提交应用。
2. ResourceManager 为 ApplicationMaster 分配容器，在选定 NodeManager 上启动它。
3. ApplicationMaster 向 ResourceManager 注册，按自身计算框架的需求请求后续容器。
4. ResourceManager 按队列、资源、优先级和本地性等条件授予资源。
5. ApplicationMaster 联系对应 NodeManager 启动任务，并跟踪进度与失败。
6. 应用结束后注销，释放相关资源，日志与历史信息由各自服务保留。

节点数和任务位置不是固定的，也不能把 ResourceManager 说成直接替所有应用切片并启动每一个业务任务的组件。

## HDFS、YARN 与 MapReduce 怎样配合

![存储、资源和计算三个层次](./images/architecture-264b484304.png)

HDFS 保存数据与作业提交资源，YARN 分配容器，MapReduce 提供计算模型。MRAppMaster 是 MapReduce 应用使用的 ApplicationMaster；逻辑 MapTask、ReduceTask 在容器中执行，失败后可能产生新的尝试。

![MapReduce 提交资源与执行的详细过程](./images/architecture-f50df68868.png)

图中可以沿 staging 资源找到 jar、切片和配置，再沿容器启动找到任务。Application ID、MR Job ID 与 staging 路径是相关但不同的标识，不能相互替换。

## Reduce 可以提前进入 Shuffle

Hadoop 3.1.3 的 `mapreduce.job.reduce.slowstart.completedmaps` 默认 0.05：完成一定比例的 Map 后，Reducer 就可能开始申请资源并拉取已经完成的 Map 输出。不能把示意图的阶段排列理解为“全部 Map 完成后才允许任何 Reduce 容器启动”。真正 reduce 用户函数还要等待相关完整输入。

客户端进度检查也有自己的时间间隔配置，不能从进度刷新频率推断任务的心跳或计算周期。

## 沿标识排查状态

```bash
yarn application -list -appStates ALL
yarn node -list
```

取得实际 `application_...` 标识后，用[命令与日志](../commands/)继续查 attempt 和 container。`ACCEPTED` 常意味着应用已被接收但尚未进入正常运行阶段，需要结合 AM 资源、队列上限和节点状态判断。

角色与交互见 [YARN Architecture](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/YARN.html)，MapReduce 参数见 [mapred-default.xml](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/mapred-default.xml)。
