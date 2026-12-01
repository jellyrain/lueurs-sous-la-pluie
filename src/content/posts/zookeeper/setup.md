---
title: ZooKeeper：部署三节点集群并检查状态
image: ./images/setup-cover.webp
published: 2026-12-01
description: 配置 server 列表、myid 与数据目录，启动三节点集群并检查角色和四字命令白名单。
tags: [ZooKeeper, Hadoop]
category: ZooKeeper
slug: zookeeper/setup
series: ZooKeeper 原理与部署
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Zookeeper/Zookeeper%E5%AE%89%E8%A3%85/
---

三台服务进程只有使用一致的成员列表和不同的 myid，才能组成预期的集群。下面先准备独立的数据目录，再启动并逐节点检查状态，最后通过客户端写入与读取验证服务。

## 使用独立的三节点实验

本文使用 ZooKeeper 3.8.4、Java 8，三台主机为 hadoop102、hadoop103、hadoop104。它是独立协调服务练习，不表示已经把 Hadoop 集群改造成 HA。

从 [ZooKeeper 3.8.4 归档](https://archive.apache.org/dist/zookeeper/zookeeper-3.8.4/)取得二进制包和校验文件，核验后在各机安装：

```bash
tar -xzf /opt/software/apache-zookeeper-3.8.4-bin.tar.gz -C /opt/module
mkdir -p /data/zookeeper/data /data/zookeeper/txnlogs
export ZOOKEEPER_HOME=/opt/module/apache-zookeeper-3.8.4-bin
```

目录必须由实际服务用户拥有。各机需要相互解析主机名，并在实验网络中允许客户端 2181、节点同步 2888、选举 3888 等所用端口。

## 三台使用相同成员列表

创建 `$ZOOKEEPER_HOME/conf/zoo.cfg`：

```properties
tickTime=2000
initLimit=10
syncLimit=5
dataDir=/data/zookeeper/data
dataLogDir=/data/zookeeper/txnlogs
clientPort=2181
server.1=hadoop102:2888:3888
server.2=hadoop103:2888:3888
server.3=hadoop104:2888:3888
4lw.commands.whitelist=srvr,ruok,mntr
autopurge.snapRetainCount=3
autopurge.purgeInterval=1
```

| 参数 | 含义 |
| --- | --- |
| tickTime | 基本时间单位，毫秒，用于若干超时计算 |
| initLimit | 节点初始连接与同步允许的 tick 数 |
| syncLimit | 同步通信允许的 tick 数 |
| dataDir / dataLogDir | 快照等数据与事务日志目录 |
| server.N | 成员编号、主机、同步端口、选举端口 |
| autopurge.purgeInterval | 清理检查间隔，小时，0 表示不启用 |

syncLimit 超时不等于从静态配置中永久删除节点。tickTime 也不等于所有客户端都严格每 tick 发送一次心跳；会话超时另有协商和边界。

## 每台机器写不同的 myid

在 hadoop102：

```bash
printf '1\n' > /data/zookeeper/data/myid
```

在 hadoop103 写 `2`，hadoop104 写 `3`。文件只保存该机在 server.N 中的编号。软件配置可分发，但 myid 必须分别设置，不能把同一个数据目录连同 myid 复制给所有机器。

## 启动并检查角色

在三台机器分别执行：

```bash
"$ZOOKEEPER_HOME/bin/zkServer.sh" start
"$ZOOKEEPER_HOME/bin/zkServer.sh" status
```

稳定后通常为一个 leader、两个 follower。若出现 `Mode: standalone`，说明不是预期的三节点 quorum；若角色检查失败，先读日志，检查 myid、成员列表、端口、权限和时钟，而不是删除数据后重来。

需要观察启动过程可用 `zkServer.sh start-foreground`；停止用 `zkServer.sh stop`，不要同时用后台与前台方式启动同一数据目录。

## 从一台写入，另一台读取

```bash
"$ZOOKEEPER_HOME/bin/zkCli.sh" -server hadoop102:2181
```

客户端中执行：

```text
create /cluster-demo ready
get /cluster-demo
set /cluster-demo running
```

另一个客户端连接 hadoop103 后，读取 `/cluster-demo`，应观察到已提交的 running 状态。状态有传播边界，不由一次进程检查代替读写验证。完成后 `quit` 退出；重新运行时要处理节点已存在的情况。

## 四字命令只开放需要的项目

```bash
printf 'srvr' | nc hadoop102 2181
printf 'ruok' | nc hadoop102 2181
printf 'mntr' | nc hadoop102 2181
```

3.8.4 默认四字命令白名单主要只放行 srvr，本文显式加入三个检查项，不使用 `*`。ruok 返回 imok 只表明进程可以应答，不能证明已经加入健康多数派；结合 srvr/mntr、服务日志和读写测试判断。nc 命令需由当前发行版安装对应客户端。

本例未配置生产认证与 ACL，限隔离实验使用。部署与参数依据 [ZooKeeper 3.8.4 Administrator's Guide](https://zookeeper.apache.org/doc/r3.8.4/zookeeperAdmin.html)。
