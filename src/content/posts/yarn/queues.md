---
title: YARN：配置多队列并提交任务
image: ./images/queues-cover.webp
published: 2026-12-01
description: 为 Capacity 和 Fair 调度器分别配置队列，提交作业并检查容量、优先级与资源分配。
tags: [YARN, Hadoop]
category: YARN
slug: yarn/queues
series: YARN 资源管理与调度
seriesOrder: 5
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Yarn/Yarn%E6%A1%88%E4%BE%8B%E5%AE%9E%E6%93%8D/
---

不同团队的作业需要各自的队列，并能在其他队列空闲时使用剩余资源。本篇分别给出两种调度器的实验配置，修改后通过刷新和实际提交核对队列行为。

## 将两种调度器作为独立实验

本文固定 Hadoop 3.1.3。先使用 CapacityScheduler 完成第一组实验；第二组改为 FairScheduler 时，需要保存原配置并在维护窗口重启 ResourceManager。刷新队列不能替代调度器类切换。

![多队列划分集群资源的示意](./images/queues-32e6a792eb.png)

![队列容量与上限的示例需求](./images/queues-b8e9887d92.png)

本例给 default 40%、hive 60% 的容量保证，上限分别 60%、80%。容量总和为 100%，上限可以大于保证份额，但仍受集群和其他队列竞争影响。

## Capacity：配置两条队列

在 `yarn-site.xml` 选择：

```xml
<property>
  <name>yarn.resourcemanager.scheduler.class</name>
  <value>org.apache.hadoop.yarn.server.resourcemanager.scheduler.capacity.CapacityScheduler</value>
</property>
```

在 `capacity-scheduler.xml` 的 `<configuration>` 中设置：

```xml
<property><name>yarn.scheduler.capacity.root.queues</name><value>default,hive</value></property>
<property><name>yarn.scheduler.capacity.root.default.capacity</name><value>40</value></property>
<property><name>yarn.scheduler.capacity.root.default.maximum-capacity</name><value>60</value></property>
<property><name>yarn.scheduler.capacity.root.hive.capacity</name><value>60</value></property>
<property><name>yarn.scheduler.capacity.root.hive.maximum-capacity</name><value>80</value></property>
<property><name>yarn.scheduler.capacity.root.hive.user-limit-factor</name><value>2</value></property>
<property><name>yarn.scheduler.capacity.root.hive.state</name><value>RUNNING</value></property>
<property><name>yarn.scheduler.capacity.root.hive.acl_submit_applications</name><value>hadoop</value></property>
<property><name>yarn.scheduler.capacity.root.hive.acl_administer_queue</name><value>hadoop</value></property>
<property><name>yarn.scheduler.capacity.root.hive.ordering-policy</name><value>fifo</value></property>
```

`user-limit-factor` 参与用户可用份额的计算；1 不是“可用整个集群”。本例设为 2，让单个实验用户有机会利用超出保证份额的空闲资源，但仍不能越过最大容量等限制。ACL 示例需要与实际认证用户一致。

将配置放到 RM 使用的位置后刷新已支持动态变更的队列：

```bash
yarn rmadmin -refreshQueues
yarn queue -status hive
```

## 提交、优先级与应用期限

先准备 [WordCount](../../mapreduce/wordcount/) 的 jar 与 HDFS 输入：

```bash
hadoop jar target/hadoop-examples-1.0.jar demo.WordCount \
  -Dmapreduce.job.queuename=hive \
  /user/hadoop/wordcount/input /user/hadoop/wordcount/queue-output-1
```

若需要实验优先级，在 `yarn-site.xml` 设置 `yarn.cluster.max-application-priority=5`，并确认队列使用支持该功能的 FIFO ordering policy、用户具有相应优先级权限。按生效范围重载或重启后再测试。提交时可加入 `-Dmapreduce.job.priority=5`，也可在权限允许时调整实际应用：

```bash
app_id=application_1700000000000_0001
yarn application -appId "$app_id" -updatePriority 5
```

提高优先级影响后续资源分配，不保证立即抢占已运行的容器。仅为观察调度，可使用有限的测试工作量，而不需要反复提交到压垮集群：

```bash
hadoop jar "$HADOOP_HOME/share/hadoop/mapreduce/hadoop-mapreduce-examples-3.1.3.jar" \
  pi -Dmapreduce.job.queuename=hive 2 100000
```

![通过采样估计圆周率的思路](./images/queues-92eb53567c.png)

两个参数分别是 Map 数量和每个 Map 的采样数量。这个内置示例使用采样估计 π，不提供确定的完成时长或相同精度保证。

`maximum-application-lifetime` 和 `default-application-lifetime` 是队列应用期限属性，单位为秒，-1 表示不设相应期限；它们与调度优先级是不同限制。

## Fair：显式队列与按主组放置

在第二组实验中，将 `yarn-site.xml` 改为：

```xml
<property><name>yarn.resourcemanager.scheduler.class</name><value>org.apache.hadoop.yarn.server.resourcemanager.scheduler.fair.FairScheduler</value></property>
<property><name>yarn.scheduler.fair.allocation.file</name><value>/opt/module/hadoop-3.1.3/etc/hadoop/fair-scheduler.xml</value></property>
<property><name>yarn.scheduler.fair.preemption</name><value>false</value></property>
```

创建完整 `fair-scheduler.xml`：

```xml
<allocations>
  <queueMaxAMShareDefault>0.5</queueMaxAMShareDefault>
  <queueMaxResourcesDefault>4096mb,4vcores</queueMaxResourcesDefault>
  <queue name="analytics">
    <minResources>2048mb,2vcores</minResources>
    <maxResources>4096mb,4vcores</maxResources>
    <maxRunningApps>4</maxRunningApps>
    <weight>1.0</weight>
    <schedulingPolicy>fair</schedulingPolicy>
  </queue>
  <queue name="hadoop" type="parent">
    <maxResources>4096mb,4vcores</maxResources>
    <weight>1.0</weight>
    <schedulingPolicy>fair</schedulingPolicy>
  </queue>
  <queuePlacementPolicy>
    <rule name="specified" create="false"/>
    <rule name="nestedUserQueue" create="true">
      <rule name="primaryGroup" create="false"/>
    </rule>
    <rule name="reject"/>
  </queuePlacementPolicy>
</allocations>
```

这里 `hadoop` 必须是提交用户的真实主组，且对应队列声明为 parent。用户 `hadoop` 未指定非默认队列时，可落入 `root.hadoop.hadoop`；显式提交 analytics 则进入 `root.analytics`。specified 的 create=false 遇到不存在的队列会继续下一条规则，因此该用户即使指定了未知队列，也可能回落到自己的主组子队列。只有所有前置规则都未匹配，最后的 reject 才会拒绝；不能把它理解为未知队列一律立即拒绝。

`maxRunningApps=4` 是示例上限，不是线程数。未指定时的原生默认不是 50。`maxAMShare`、最大资源和应用需求还会限制并发。

![提交后检查实际队列路径与使用量](./images/queues-74a00a6ca5.png)

切换调度器并重启 RM 后，分别提交指定 analytics 与未指定队列的测试，查看真实 Queue 字段。不要只凭配置文件存在就认为放置规则已经生效。

属性语义见 [CapacityScheduler](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/CapacityScheduler.html)与 [FairScheduler](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/FairScheduler.html)。
