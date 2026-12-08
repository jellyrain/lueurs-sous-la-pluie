---
title: Docker：理解镜像、容器与仓库
image: ./images/concepts-cover.webp
published: 2026-12-08
description: 从同一个应用在两台机器上运行的差异出发，分清镜像、容器、仓库，以及容器与虚拟机的边界。
tags: [Docker, 容器]
category: Docker
slug: docker/concepts
series: Docker 从入门到部署
seriesOrder: 1
showLicense: false
---

一个 Java 网站在你的电脑上能启动，放到服务器却报找不到运行时；另一个项目还要求不同版本的 JDK。逐台安装和记录依赖，容易把机器配置变成应用的一部分。

[按问题查阅本系列](../../../docker/)

Docker 让我们先准备一份包含应用、用户空间依赖和启动方式的镜像，再从它启动容器。理解这两步，就能解释为什么“下载了镜像”不等于“网站已经运行”，以及为什么删除容器可能丢数据。

## 先把三个名字放在一起

假设要运行一个 Nginx 网站：

| 名称 | 本例中的对象 | 它负责什么 |
| --- | --- | --- |
| 镜像 Image | `nginx:1.28-alpine` | 提供 Nginx 程序、必要文件和默认启动配置 |
| 容器 Container | 名为 `demo-web` 的运行实例 | 根据镜像启动进程，并拥有自己的运行状态和可写层 |
| 镜像仓库 Repository | Docker Hub 上的 `library/nginx` | 保存同一项目的镜像版本 |
| 仓库服务 Registry | `docker.io` | 提供存储、检索、拉取和推送镜像的服务 |

日常口语常把 registry 和 repository 都叫“仓库”。完整地址 `docker.io/library/nginx:1.28-alpine` 可以拆成：

```text
docker.io / library/nginx : 1.28-alpine
仓库服务    仓库名称         标签
```

标签是一个名称，可以被重新指向其他镜像；需要锁定内容时，要记录镜像摘要。版本管理的具体操作见[镜像管理](../images/)。

## 拉取、创建和运行是三个动作

已经安装 Docker 时，可以在终端执行：

```bash
docker pull nginx:1.28-alpine
docker run -d --name demo-web -p 127.0.0.1:8080:80 nginx:1.28-alpine
docker ps --filter name=demo-web
```

`pull` 把镜像下载到当前引擎；`run` 根据镜像创建新容器并启动；`ps` 查看正在运行的容器。浏览器访问 `http://127.0.0.1:8080` 会看到欢迎页。完整安装步骤见[环境安装](../installation/)。

同一镜像可以启动多个容器，各自有名称、进程和网络配置。停止 `demo-web` 不会删除镜像；删掉镜像的标签也不会自动销毁已经存在的容器。

体验结束后，用下面两步移除本例容器：

```bash
docker stop demo-web
docker rm demo-web
```

## 镜像不变，容器仍然可以写文件

镜像由可共享的只读层组成。启动容器时，引擎在上面增加属于该容器的可写层。程序创建的临时文件、你在容器里修改的配置，默认写到这里。

| 操作 | 容器可写层 | 镜像 |
| --- | --- | --- |
| 停止后重新启动同一个容器 | 保留 | 不变 |
| 删除容器，再从同一镜像创建 | 原来的可写层消失 | 仍是原内容 |
| 修改 Dockerfile 后重新构建 | 旧容器不会自动改变 | 得到新的镜像内容 |

因此，数据库文件和上传附件需要放进数据卷或绑定挂载。把应用升级成新容器时，再挂回原来的数据。不要把“容器能重启”误当成“数据已经备份”。

## 容器与虚拟机的边界

虚拟机通常启动自己的操作系统内核；Linux 容器中的进程共享运行它们的 Linux 内核，由命名空间等机制提供独立视图，再通过 cgroup 等机制控制资源。

这让容器启动和分发应用比较方便，也意味着它不是一台完全独立的电脑。镜像里可以带某个发行版的用户空间文件，但不能靠换一个基础镜像就更换宿主内核。

Windows、macOS 上的 Docker Desktop 通常通过 Linux 虚拟机运行 Linux 容器。容器与宿主之间的文件挂载、网络和资源上限，会经过这一层环境。Linux 镜像也不能直接当作 Windows 容器启动。

容器没有自动解决所有兼容性问题：CPU 架构要匹配，外部服务仍要可达，内核特性仍有要求。镜像能够固定大部分用户空间依赖，应用使用的数据库和文件权限仍需要明确配置。

## 命令究竟运行在哪台机器

Docker CLI 是客户端，Docker Engine 接收请求并管理镜像、容器、网络和卷。它们可以在同一台机器，也可以通过 context 指向远程引擎。

```bash
docker context show
docker version
```

先看当前 context，再确认 `docker version` 同时显示 Client 和 Server。使用远程引擎时，端口映射和绑定挂载针对的是远程宿主；你电脑上的 `127.0.0.1` 和目录路径不能直接替代它。

本文示例默认连接本机 Linux 容器引擎。后续可以从[运行和管理容器](../containers/)继续操作，或回到 [Docker 问题导航](../../../docker/)选择主题。

概念边界可对照 Docker 的[容器介绍](https://docs.docker.com/learn/content/what-is-a-container/)与[镜像介绍](https://docs.docker.com/get-started/docker-concepts/the-basics/what-is-an-image/)。
