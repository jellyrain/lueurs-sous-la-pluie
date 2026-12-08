---
title: Docker：运行和管理第一个容器
image: ./images/containers-cover.webp
published: 2026-12-08
description: 用 Nginx 网站练习创建、启动、停止与重建容器，分清端口映射、后台运行、exec 和自动重启。
tags: [Docker, Nginx]
category: Docker
slug: docker/containers
series: Docker 从入门到部署
seriesOrder: 3
showLicense: false
---

想临时启动一个网站，又不想在系统里安装 Nginx，可以把它放进容器。本文从浏览器打开欢迎页开始，观察容器怎样停止、重新启动，最后修改启动配置并重建。

[按问题查阅本系列](../../../docker/)

前提是本机 Docker 已能运行 Linux 容器，终端为 Bash。安装检查见[环境安装](../installation/)。

## 创建一个后台运行的网站

```bash
docker run -d --name demo-web -p 127.0.0.1:8080:80 nginx:1.28-alpine
```

命令会输出一串容器 ID。浏览器访问 `http://127.0.0.1:8080`，或在终端请求：

```bash
curl -I http://127.0.0.1:8080
```

响应头应包含 `200 OK`。日期、Server 版本等字段可能随镜像更新而变化。

| 参数 | 本例含义 |
| --- | --- |
| `-d` | 与容器终端分离，命令返回后进程继续运行 |
| `--name demo-web` | 给容器一个方便查找的名称 |
| `-p 127.0.0.1:8080:80` | 把宿主回环地址的 8080 映射到容器的 80 |
| `nginx:1.28-alpine` | 使用指定标签的镜像；本机没有时先拉取 |

这里显式绑定 `127.0.0.1`，适合本机练习。如果省略地址而写 `-p 8080:80`，通常会发布到宿主全部接口，其他机器能否访问还受网络与防火墙影响。

镜像的 `EXPOSE 80` 只是端口说明，不会替你创建上述映射。

## 查看状态、日志和进程

```bash
docker ps --filter name=demo-web
docker port demo-web
docker logs --tail 20 demo-web
docker top demo-web
```

`ps` 看状态，`port` 看映射，`logs` 读取容器标准输出与标准错误，`top` 查看进程。重新请求一次网页，再看日志，应能找到这次访问记录。

`docker ps` 默认只显示运行中的容器。查找已退出的容器需要：

```bash
docker ps -a --filter name=demo-web
```

## 停止与重新启动同一个容器

```bash
docker stop demo-web
docker ps -a --filter name=demo-web
docker start demo-web
curl -I http://127.0.0.1:8080
```

停止后名称、端口设置和可写层仍然存在。`start` 使用原配置启动，不会创建新容器。

`docker stop` 先请求主进程正常退出，再在超时后强制结束。可以用 `docker stop --time 20 demo-web` 调整等待时间。数据库和正在处理请求的服务需要给退出过程留出时间。

## 在容器里运行另一条命令

查看 Nginx 配置：

```bash
docker exec demo-web nginx -t
docker exec demo-web cat /etc/nginx/conf.d/default.conf
```

想交互查看文件时：

```bash
docker exec -it demo-web sh
```

输入 `exit` 离开 shell，Nginx 主进程仍然运行。Alpine 镜像通常提供 `sh`，不一定安装 `bash`。有些精简镜像连 shell 都没有，不能把 `exec ... bash` 当作通用命令。

`exec` 要求目标容器正在运行；`run` 则创建新容器。排查退出的容器，应先看日志和状态，而不是反复尝试进入。

## 修改端口为什么需要重建

现在想把网站改到 8081。再次执行同名 `docker run` 会报名称冲突；`restart` 也不会改变原端口映射。

先停止和删除本例容器，再按新配置创建：

```bash
docker stop demo-web
docker rm demo-web
docker run -d --name demo-web -p 127.0.0.1:8081:80 nginx:1.28-alpine
curl -I http://127.0.0.1:8081
```

删除会丢弃容器可写层。本例使用默认欢迎页，没有业务数据；真实应用应先把数据放进[卷或目录挂载](../storage/)。应用部署的常见流程也是改镜像或配置后重建，而不是进入旧容器手动安装软件。

## 后台运行与自动重启分别控制什么

`-d` 只决定 CLI 是否附着终端，不能让已经结束的程序一直运行。例如：

```bash
docker run --name demo-once alpine:3.22 echo finished
docker ps -a --filter name=demo-once
```

输出 `finished` 后主进程结束，容器变为 `Exited (0)`，这是一次成功的短任务。

长期服务可以在创建时配置 `--restart unless-stopped`，也可以更新已有容器：

```bash
docker update --restart unless-stopped demo-web
```

重启策略处理进程退出和引擎重启等情形，不负责修复应用，也不会只因健康检查变成 unhealthy 就自动重启容器。实验结束时主动停止它即可。

## 清理本篇创建的容器

```bash
docker stop demo-web
docker rm demo-web demo-once
```

镜像仍可供下次使用。`docker rm -f` 会强制结束进程，日常操作优先正常停止后再删除。

命令与运行选项可查阅 [docker run](https://docs.docker.com/reference/cli/docker/container/run/)、[docker exec](https://docs.docker.com/reference/cli/docker/container/exec/)和[重启策略](https://docs.docker.com/engine/containers/start-containers-automatically/)。
