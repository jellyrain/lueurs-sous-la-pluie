---
title: Hadoop：准备 Java 与安装目录
image: ./images/environment-cover.webp
published: 2026-12-01
description: 准备 Hadoop 3.1.3 的 Java 8 实验环境，设置目录、用户权限与环境变量。
tags: [Hadoop]
category: Hadoop
slug: hadoop/environment
series: Hadoop 入门与集群搭建
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hadoop%E6%90%AD%E5%BB%BA/
---

安装包已经下载，终端却找不到 hadoop 或 java，通常是环境变量和用户权限还没准备好。本文先在一台 Linux 实验机上把安装目录、Java 8 和 Hadoop 命令配置完整，后续集群机器沿用相同路径。

## 固定实验版本与路径

本系列的命令与参数以 **Hadoop 3.1.3、Java 8** 为基线，Hive 示例使用 **Hive 3.1.2**。这些是用于复现教程的历史版本；新部署应另行评估维护版本和兼容性，不能直接把版本号替换后认为所有配置仍然适用。

| 项目 | 本文约定 |
| --- | --- |
| 普通用户 | `hadoop`，在三台机器上使用相同用户名 |
| 软件包目录 | `/opt/software` |
| Java 安装目录 | `/opt/module/jdk8` |
| Hadoop 安装目录 | `/opt/module/hadoop-3.1.3` |
| 数据目录 | `/data/hadoop`，与安装目录分开 |
| 主机名 | `hadoop102`、`hadoop103`、`hadoop104` |

在隔离的实验网络中操作。后续示例使用简单身份认证，服务端口仅在实验网络开放。Hadoop 3.1.x 的 Java 运行要求见 [Hadoop Java Versions](https://cwiki.apache.org/confluence/display/HADOOP/Hadoop+Java+Versions)。

## 准备用户和目录

以下命令由具有 sudo 权限的账户执行，`hadoop` 用户与同名组应已存在：

```bash
sudo mkdir -p /opt/software /opt/module /data/hadoop
sudo chown hadoop:hadoop /opt/software /opt/module /data/hadoop
ls -ld /opt/software /opt/module /data/hadoop
```

后续以 `hadoop` 登录。机器需要 Bash、SSH 客户端与服务端、rsync、tar、gzip，以及可用的时间同步服务。检查基础工具：

```bash
command -v bash ssh rsync tar gzip
```

缺少工具时通过当前发行版的包管理器安装；不需要为了安装 Hadoop 添加第三方软件源，也不需要一次装入所有诊断工具。

## 安装 Java 8 和 Hadoop

从 JDK 发行方取得适合当前架构、仍维护的 Java 8 JDK 压缩包，放在 `/opt/software/jdk8.tar.gz`。以下写法假设包内最外层只有一个 JDK 目录：

```bash
mkdir -p /opt/module/jdk8
tar -xf /opt/software/jdk8.tar.gz \
  --strip-components=1 -C /opt/module/jdk8
```

Hadoop 3.1.3 的包和校验文件可从 [Apache 版本归档](https://archive.apache.org/dist/hadoop/common/hadoop-3.1.3/)取得。按归档提供的校验文件核验下载，再解压：

```bash
cd /opt/software
sha512sum hadoop-3.1.3.tar.gz
tar -xzf hadoop-3.1.3.tar.gz -C /opt/module
```

`sha512sum` 输出应与对应 `.sha512` 文件中的值一致。

## 设置环境变量

在 `~/.bashrc` 中加入：

```bash
export JAVA_HOME=/opt/module/jdk8
export HADOOP_HOME=/opt/module/hadoop-3.1.3
export HADOOP_CONF_DIR="$HADOOP_HOME/etc/hadoop"
export PATH="$JAVA_HOME/bin:$HADOOP_HOME/bin:$HADOOP_HOME/sbin:$HOME/bin:$PATH"
```

加载并检查：

```bash
source ~/.bashrc
java -version
hadoop version
```

预期 Java 版本以 `1.8.0` 开头，Hadoop 输出包含 `Hadoop 3.1.3`。补丁号与构建信息随安装包变化。

SSH 启动的服务不一定读取交互式 Shell 配置，因此还要在 `$HADOOP_CONF_DIR/hadoop-env.sh` 中明确设置：

```bash
export JAVA_HOME=/opt/module/jdk8
```

## 检查主机名与时钟

三台机器应通过 DNS 或 `/etc/hosts` 解析到各自地址。地址需要换成当前实验机的真实地址，不能给同一主机名配置多个互相冲突的记录。

```bash
getent hosts hadoop102 hadoop103 hadoop104
date -Is
```

让三台机器使用同一个可信的时间来源。若系统使用 chrony，可通过 `chronyc tracking`、`chronyc sources -v` 检查同步状态；使用 ntpd 的系统应按其服务配置检查。持续运行的同步服务比定时强制跳时更适合作业与日志排查。

完成这些检查后继续[搭建三节点集群](../cluster/)。安装要求与配置目录以 [Hadoop 3.1.3 单机部署文档](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-common/SingleCluster.html)为准。
