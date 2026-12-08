---
title: Docker：查看资源占用并清理空间
image: ./images/resources-cover.webp
published: 2026-12-08
description: 查看容器与镜像占用，设置 CPU、内存和进程数上限，控制日志增长，并在清理前辨认容器、镜像、缓存和卷。
tags: [Docker, 运维]
category: Docker
slug: docker/resources
series: Docker 从入门到部署
seriesOrder: 15
showLicense: false
---

网站没有增加多少文件，宿主磁盘却快满了。原因可能是镜像与构建缓存，也可能是容器日志或数据库数据。清理前先找出空间属于哪一类对象，避免删掉唯一的数据副本。

[按问题查阅本系列](../../../docker/)

本文使用 Bash 与 Linux 容器引擎。Desktop 的容器资源还受 Linux 虚拟机整体配置影响，容器限制不能超越这层总容量。

## 先看正在使用什么

```bash
docker stats --no-stream
docker system df
docker system df -v
docker ps -a --size
```

| 命令 | 重点 |
| --- | --- |
| `stats` | 容器 CPU、内存、网络、块设备等运行指标 |
| `system df` | 镜像、容器、卷和构建缓存的空间概览 |
| `system df -v` | 更详细的对象与共享空间信息 |
| `ps --size` | 容器可写层等大小线索，不包含所有外部数据 |

不要把每行镜像大小直接相加当成实际磁盘占用，共享层会被多次显示。`ps --size` 也不能代替卷和日志的检查。

在 Linux 宿主还需要看 `df -h`，确认满的是哪个文件系统。Desktop 的数据位于虚拟磁盘中，删除 Docker 对象后，宿主磁盘文件未必立即缩小到对应数值。

## 创建一个带资源上限的容器

```bash
docker run -d --name limited-demo --memory 128m --cpus 0.5 --pids-limit 64 alpine:3.22 sleep 3600
docker stats --no-stream limited-demo
docker inspect limited-demo --format 'memory={{.HostConfig.Memory}} nanoCPUs={{.HostConfig.NanoCpus}} pids={{.HostConfig.PidsLimit}}'
```

内存配置应显示 `134217728` 字节，CPU 配额显示相应的 NanoCPUs。`sleep` 本身几乎不耗 CPU，所以指标不会因为配置了 0.5 就持续显示 50%。

`--cpus 0.5` 控制可用 CPU 时间配额，不表示独占半颗核心，也不是线程数量。`--memory` 控制容器内存上限，超限时可能触发 OOM；进程数限制帮助防止无界创建进程或线程。

内存与 swap 的组合受宿主能力和 `--memory-swap` 配置影响。不要以为只写 `--memory` 就完整定义了所有交换策略，也不要随意禁用 OOM 处理让宿主承担无限压力。详见[资源约束](https://docs.docker.com/engine/containers/resource_constraints/)。

## 在普通 Compose 中声明限制

已有服务可以加入以下片段：

```yaml
services:
  app:
    image: notes-web:1.0
    mem_limit: 512m
    cpus: 1.0
    pids_limit: 128
```

这里假设 `notes-web:1.0` 已按[Java 实战](../java-web/)构建。具体限制要结合实际工作负载、并发、依赖与宿主容量设置，不能把示例数字直接当成生产容量规划。

Java 堆并不是整个 Java 进程。线程栈、直接内存、元空间和本地库也占内存；即使 `-Xmx` 小于容器上限，仍可能 OOM。需要依据监控给堆外空间留出余量。

修改 Compose 后执行 `docker compose up -d app`，再通过 `inspect` 核对实际运行配置，不要只看文件里有没有写参数。

## 在日志长大之前配置轮转

标准输出日志如果没有上限，长期运行可能占满磁盘。可以在创建容器时配置 `json-file`：

```bash
docker run -d --name log-demo --log-driver json-file --log-opt max-size=10m --log-opt max-file=3 alpine:3.22 sh -c 'while true; do date; sleep 5; done'
docker logs --tail 5 log-demo
```

Compose 对应片段：

```yaml
services:
  app:
    logging:
      driver: json-file
      options:
        max-size: "10m"
        max-file: "3"
```

选项值使用字符串。该限制针对 Docker 管理的标准流日志，不会限制应用自行写入数据卷的日志文件。

修改守护进程默认日志配置，一般只影响之后创建的容器。已有容器需要按配置重建；不要直接编辑或截断 Docker 内部日志文件。行为见 [json-file 驱动](https://docs.docker.com/engine/logging/drivers/json-file/)。

## 清理前先确定删除范围

先列对象，再决定动作：

```bash
docker ps -a
docker image ls
docker volume ls
docker buildx du
```

| 清理命令 | 主要范围 | 需要先确认 |
| --- | --- | --- |
| `docker container prune` | 已停止容器 | 可写层中的文件是否还需要 |
| `docker image prune` | 悬空镜像 | 是否需要保留构建结果作定位 |
| `docker image prune -a` | 没有被容器引用的镜像 | 旧版本回滚镜像可能被删 |
| `docker builder prune` | 构建缓存 | 后续构建会重新下载或执行步骤 |
| `docker volume rm 卷名` | 指定卷，要求没有容器引用 | 数据是否确实不需要且已有可恢复备份 |

“未使用”通常表示没有相应 Docker 引用，不表示业务不需要。例如一个被 `compose down` 暂时卸下的数据库卷，仍可能是下一次部署要用的数据。

先按名称删除本篇创建的临时对象：

```bash
docker stop limited-demo log-demo
docker rm limited-demo log-demo
```

大范围 `system prune` 会同时清理多类对象，不适合作为排错时随手执行的第一步。尤其涉及卷的选项，应在当前版本查看 `--help` 并确认实际范围，不能凭“都是缓存”就删除。完整范围见[对象清理](https://docs.docker.com/engine/manage-resources/pruning/)。
