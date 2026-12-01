---
title: ZooKeeper：理解协调服务、节点与多数派
image: ./images/overview-cover.webp
published: 2026-12-01
description: 理解 znode、会话、临时节点与多数派，认识协调服务的能力和边界。
tags: [ZooKeeper, Hadoop]
category: ZooKeeper
slug: zookeeper/overview
series: ZooKeeper 原理与部署
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Zookeeper/Zookeeper%E6%A6%82%E8%BF%B0/
---

多个进程需要知道谁持有一个角色、哪些服务仍在线时，可以把少量协调状态交给 ZooKeeper。它保存的是协调元数据；会话、节点类型和多数派共同决定状态如何变化。

## znode 保存少量协调状态

本系列使用 ZooKeeper 3.8.4 做独立实验。它提供层级命名空间、版本化数据、会话和变化通知，适合服务成员、配置索引与协调状态，不是保存大文件的分布式文件系统。

![客户端通过协调服务共享状态](./images/overview-246098c65c.png)

“文件系统加通知”只能帮助理解路径和监听。znode 同时可以保存数据与子节点信息，但节点大小、事务和访问方式有自己的限制，不能照搬普通磁盘文件的用法。

## 多数派与角色

![Leader、Follower 与集群工作的关系](./images/overview-000f716df3.png)

典型三投票节点集群需要至少两个投票节点能彼此通信，才可维持多数派并推进更新。网络分区中“进程仍活着”不等于仍有服务所需多数派。奇数个投票节点通常能以较少节点获得对应容错能力；Observer 可以参与服务但不计入同样的投票多数派。

写事务经过有序提交，节点可能尚在追赶同步。不能把图中的一致性理解为“任意客户端在任意时刻从任意节点都立即读到完全相同版本”。同一客户端的顺序与不同客户端的同时观察是不同保证，需要更强读取协调时应理解 sync 等机制的边界。

## 节点类型、版本和会话

![层级路径与 znode 数据](./images/overview-4248990e96.png)

持久节点在客户端会话结束后保留；临时节点与会话关联，会话过期后删除。TCP 暂时断开与会话过期不同，不能一断线就认定临时节点必定消失。顺序节点会在名称后附加序号，可用于协调算法。

每次更新会改变相应版本。使用版本条件进行 set/delete 可避免覆盖自己未观察到的更新，但它不直接替用户实现任意跨外部系统事务。

## 监听通知需要重新读取

标准 watch 通常是一次性通知，触发后需要重新读取状态并重新登记，不能把它当作可靠传递每次中间变更的消息队列。ZooKeeper 3.6 起另有持久 watch；本篇示例的 `get -w` 仍是标准 watch，二者不能混用描述。

在[集群部署](../setup/)完成后，两个客户端可以做以下实验。客户端 A：

```text
create /tutorial ""
create /tutorial/config blue
get -w /tutorial/config
```

客户端 B 执行 `set /tutorial/config green`，A 收到变化通知后再 `get`，应读到 green。继续观察时重新登记标准 watch。

## 常见用途及其边界

![通过稳定路径查找服务信息](./images/overview-d937b42f41.png)

命名服务把逻辑名字映射到少量地址或标识，业务数据仍由业务服务提供。

![配置发生变化后通知客户端](./images/overview-f9b0e13891.png)

配置管理需要客户端处理重连、版本和重新读取，不只是在回调中相信缓存永远最新。

![用成员状态协助管理集群](./images/overview-9f54f71a17.png)

临时节点可以帮助观察会话成员，但不能把存活检查自动提升为所有外部资源的所有权保证。

![服务注册与上下线通知](./images/overview-8d8afab0d3.png)

下线通知与会话过期存在时间条件，应用要处理旧连接、重连与短暂视图差异。

![客户端读取候选服务并选择目标](./images/overview-57a49c2864.png)

客户端可根据候选列表自行选目标；ZooKeeper 不会自动成为所有业务流量的代理负载均衡器。锁与主节点选举还需要正确处理会话过期、竞争和 fencing，不能仅创建一个临时节点就认为所有并发问题都已解决。

一致性、会话与 watch 语义见 [ZooKeeper 3.8.4 Programmer's Guide](https://zookeeper.apache.org/doc/r3.8.4/zookeeperProgrammers.html)。
