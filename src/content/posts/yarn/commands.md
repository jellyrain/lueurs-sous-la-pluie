---
title: YARN：查询应用、容器与聚合日志
image: ./images/commands-cover.webp
published: 2026-12-01
description: 沿 application、attempt 与 container 标识定位任务，查询节点、队列与日志。
tags: [YARN, Hadoop]
category: YARN
slug: yarn/commands
series: YARN 资源管理与调度
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Yarn/Yarn%E5%B8%B8%E7%94%A8%E5%91%BD%E4%BB%A4/
---

网页上显示应用失败，还需要知道失败发生在哪一次尝试、哪个容器。本文从 Application ID 开始，逐层查看状态和日志，再检查节点与队列资源。

## 从应用标识开始

以下命令按 Hadoop 3.1.3 说明。先列出应用，取得实际的 Application ID：

```bash
yarn application -list
yarn application -list -appStates ALL
```

不指定状态时默认过滤 SUBMITTED、ACCEPTED、RUNNING；`ALL` 是筛选值，不是某个应用的状态。

将下例标识替换成查询结果中的真实值：

```bash
app_id=application_1700000000000_0001
yarn application -status "$app_id"
yarn applicationattempt -list "$app_id"
```

Application 是应用，application attempt 是 AM 的一次尝试；AM 失败重试可能产生新 attempt。一个 attempt 下又有多个 container。

## 继续找到 attempt 与 container

```bash
attempt_id=appattempt_1700000000000_0001_000001
yarn applicationattempt -status "$attempt_id"
yarn container -list "$attempt_id"
```

取得容器标识后：

```bash
container_id=container_1700000000000_0001_01_000001
yarn container -status "$container_id"
```

容器列表范围是指定 attempt，并非整个集群。应用结束后能查到多少信息，取决于 AM、ResourceManager 和历史服务保留状态，不能把查询失败直接当作任务未曾运行。

## 获取应用和容器日志

```bash
yarn logs -applicationId "$app_id"
yarn logs -applicationId "$app_id" -log_files stderr
```

需要特定容器时，先从容器状态取得真实 NodeManager 地址，再运行：

```bash
node_address=hadoop102:8041
yarn logs -applicationId "$app_id" -containerId "$container_id" \
  -nodeAddress "$node_address" -log_files stderr
```

示例端口应以容器报告为准。聚合日志需要相应功能、目录权限与保留策略；运行中日志和应用结束后聚合日志的可用时间也不同。若提示没有日志，检查应用状态和 NodeManager 日志聚合诊断，而不是直接重跑所有任务。

## 查询节点与队列

```bash
yarn node -list -all
yarn node -status hadoop102:8041
yarn queue -status default
```

Node ID 使用当前报告里的主机与端口。队列名应与实际调度器配置一致，Capacity 与 Fair 的队列路径显示方式可能不同。

管理员修改已支持动态刷新的队列配置后，可以执行：

```bash
yarn rmadmin -refreshQueues
```

这不意味着更换调度器类也能通过刷新完成。切换调度器的维护步骤见[多队列实验](../queues/)。

## 停止或移动应用前确认对象

下列操作会改变应用状态，应先用 `-status` 核对归属和用途：

```bash
yarn application -kill "$app_id"
# 或在具备权限、调度器支持且目标队列存在时：
yarn application -movetoqueue "$app_id" -queue hive
```

需要的具体选项可用 `yarn application -help`、`yarn logs -help` 查询。完整命令见 [YARN Commands 3.1.3](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/YarnCommands.html)。
