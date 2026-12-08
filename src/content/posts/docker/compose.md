---
title: Docker Compose：一次启动多个服务
image: ./images/compose-cover.webp
published: 2026-12-08
description: 用 Nginx、Redis 和独立客户端建立可重复的多服务实验，理解 services、网络、命名卷、项目名与 up、down 的区别。
tags: [Docker, Docker Compose]
category: Docker
slug: docker/compose
series: Docker 从入门到部署
seriesOrder: 10
showLicense: false
---

项目需要网站、缓存和一个临时客户端，每次都手写网络、卷和 `docker run` 参数，很容易漏掉某个选项。Compose 把这些服务声明在同一份 YAML 中，让创建、查看和停止可以按项目操作。

[按问题查阅本系列](../../../docker/)

本文使用 **Docker Compose 插件命令 `docker compose`**，需要本机 Linux 容器引擎和 Bash。示例先验证服务编排，真实应用与数据库的连接见[Java 部署实战](../java-web/)。

## 保存完整配置

创建独立目录 `compose-demo`，在其中保存 `compose.yaml`：

```yaml
name: compose-demo

services:
  web:
    image: nginx:1.28-alpine
    ports:
      - "127.0.0.1:8080:80"

  cache:
    image: redis:7.4-alpine
    command: ["redis-server", "--appendonly", "yes"]
    volumes:
      - cache-data:/data

  client:
    image: redis:7.4-alpine
    profiles: ["tools"]
    entrypoint: ["redis-cli", "-h", "cache"]

volumes:
  cache-data:
```

这里 Nginx 只是独立欢迎页，没有假装接入 Redis。Redis 与临时客户端用于验证服务名、项目网络和数据卷；后续应用可以按相同方式连接服务。

顶层 `services` 中的 `web`、`cache`、`client` 是服务名；`volumes` 声明命名卷。Compose 会创建默认网络，使同项目的服务能通过服务名通信。现代 Compose 配置不需要靠顶层 `version: "3"` 选择格式。

## 先检查配置，再启动

在配置目录执行：

```bash
docker compose config --quiet
docker compose up -d
docker compose ps
curl -I http://127.0.0.1:8080
```

配置检查通过时第一条没有错误输出。`up -d` 创建并启动常规服务，浏览器请求应得到网站响应。

`client` 属于 `tools` profile，不会跟随普通 `up` 长期启动。它是需要时执行一次的工具容器。

## 通过服务名访问 Redis

```bash
docker compose run --rm client SET greeting hello
docker compose run --rm client GET greeting
```

预期分别得到：

```text
OK
hello
```

`client` 的入口命令已经指定 `redis-cli -h cache`，所以后面的 `GET greeting` 成为它的参数。显式指定工具服务执行 `run` 时，Compose 可以运行这个 profile 中的服务。

Redis 没有发布到宿主端口，客户端仍然能通过 `cache:6379` 访问它。服务发现使用服务名，不需要 `container_name`，也不依赖随机分配的容器 IP。

## 区分 up、start、restart 与 down

| 命令 | 做什么 |
| --- | --- |
| `docker compose up -d` | 按当前配置创建、启动，必要时重建服务 |
| `docker compose stop` | 停止容器，保留容器和配置 |
| `docker compose start` | 启动已经存在的容器 |
| `docker compose restart` | 重启现有容器，不把所有配置修改自动应用进去 |
| `docker compose down` | 停止并删除项目容器与默认网络，通常保留命名卷 |

修改镜像、挂载或环境配置后，通常使用 `up -d` 让 Compose 重新协调服务，而不是把 `restart` 当成配置发布。

镜像来自远程仓库时，先 `docker compose pull` 检查并下载所选版本。需要本地重新构建的服务可用 `docker compose up -d --build`。

## 验证删除容器后数据仍在

```bash
docker compose down
docker compose up -d
docker compose run --rm client GET greeting
```

Redis 初始化完成后仍应返回 `hello`。启用 AOF 后，数据放在命名卷 `cache-data` 中，普通 `down` 不删除这个卷。

首次启动过程中连接可能短暂被拒绝，可以先看 `docker compose logs cache`，等待服务就绪再执行客户端。下一篇用健康检查把这种等待变成明确配置。

`docker compose down -v` 会删除配置声明的非 external 命名卷及相关匿名卷，意味着本例缓存数据被清除。只有明确要重置实验数据时才执行。

## 项目名决定资源属于谁

配置中的 `name: compose-demo` 给项目一个稳定名称。默认生成的网络、卷和容器会带项目标识。

同时运行两份实例时，可以显式指定不同项目名，例如 `docker compose -p compose-demo-two up -d`，但还要修改占用相同宿主端口的配置。只改项目名不能让两个服务同时占用 `127.0.0.1:8080`。

日常查看日志用 `docker compose logs --tail 50 web cache`；执行已有容器中的命令用 `docker compose exec cache redis-cli PING`，预期为 `PONG`。

Compose 的基础概念见[官方概览](https://docs.docker.com/compose/intro/compose-application-model/)，工具服务见 [profiles](https://docs.docker.com/compose/how-tos/profiles/)，卷删除范围见 [down](https://docs.docker.com/reference/cli/docker/compose/down/)。
