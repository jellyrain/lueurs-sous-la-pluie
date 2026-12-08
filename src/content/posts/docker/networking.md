---
title: Docker：让容器访问彼此和外部网络
image: ./images/networking-cover.webp
published: 2026-12-08
description: 用两个容器验证自定义 bridge 网络的名称解析，分清容器端口、宿主发布端口、localhost 和宿主访问地址。
tags: [Docker, 网络]
category: Docker
slug: docker/networking
series: Docker 从入门到部署
seriesOrder: 6
showLicense: false
---

网站容器能打开，应用连接数据库时却一直拒绝连接。配置里的 `localhost:5432` 看上去没错，问题往往是这个 localhost 指向应用容器自身，而数据库运行在另一个容器。

[按问题查阅本系列](../../../docker/)

本文在本机 Linux 容器引擎上创建一个自定义 bridge 网络，用 Bash 命令逐条验证名称与端口。

## 先画清楚请求经过的地址

假设网站对宿主发布 `127.0.0.1:8080:80`，容器名为 `notes-web`：

| 请求来源 | 应使用的地址 |
| --- | --- |
| 宿主浏览器 | `http://127.0.0.1:8080` |
| 同一自定义网络的容器 | `http://notes-web:80` |
| 网站容器自身 | `http://127.0.0.1:80` |

容器之间使用服务监听的**容器端口**，不需要绕到宿主的 8080。发布端口负责把宿主请求转进来，不是同网络通信的前提。

## 创建网络并启动网站

```bash
docker network create notes-net
docker run -d --name notes-web --network notes-net -p 127.0.0.1:8080:80 nginx:1.28-alpine
```

从宿主测试：

```bash
curl -I http://127.0.0.1:8080
```

再启动一个加入相同网络的临时客户端：

```bash
docker run --rm --network notes-net alpine:3.22 wget -qO- http://notes-web:80
```

响应应包含 Nginx 欢迎页。自定义 bridge 网络提供容器名称解析，因此无需抄下一个可能变化的 `172.x.x.x` 地址。

## 验证 localhost 指向谁

在临时客户端里尝试：

```bash
docker run --rm --network notes-net alpine:3.22 wget -T 3 -qO- http://127.0.0.1:80
```

这次通常会连接失败，因为客户端容器自己没有监听 80 端口。即使两个容器在同一宿主，也各有自己的网络视图；共享 bridge 不表示共享回环接口。

把数据库连接地址写成 `db:5432` 也是同样的逻辑：`db` 必须是同一网络中的容器名、网络别名或 Compose 服务名，5432 是数据库在容器内监听的端口。

## 排查时依次检查网络、名称和监听地址

查看网络成员：

```bash
docker network inspect notes-net
docker inspect notes-web --format '{{json .NetworkSettings.Networks}}'
```

查看名字是否能解析，再测试 HTTP：

```bash
docker run --rm --network notes-net alpine:3.22 nslookup notes-web
docker run --rm --network notes-net alpine:3.22 wget -S -O /dev/null http://notes-web:80
```

若名称解析成功但连接被拒绝，检查目标进程是否启动、端口是否正确、是否只监听了目标容器内的 `127.0.0.1`。供其他容器访问的服务通常需要监听 `0.0.0.0` 或相应容器接口。

不要把容器当前 IP 写进长期配置。容器重建后 IP 可能变化，名称解析和客户端的重新连接机制才适合服务发现。

## 容器怎样访问宿主服务

Docker Desktop 通常提供 `host.docker.internal`。Linux Engine 可以在创建客户端容器时加入宿主网关映射，例如宿主有一个可从 Docker 网桥访问的 9000 端口服务时：

```bash
docker run --rm --add-host host.docker.internal:host-gateway alpine:3.22 wget -T 3 -qO- http://host.docker.internal:9000
```

这条命令只有在宿主确实运行该服务时才会成功。Linux 上服务若只绑定宿主回环地址，通常不能从网桥网关访问，需要调整监听地址和防火墙规则；不要因此直接把服务暴露给所有外部网络。

在远程 context 下，这里的宿主是引擎所在服务器。`host.docker.internal` 不是自动返回开发电脑地址的通用域名。具体平台行为见 [Desktop 网络说明](https://docs.docker.com/desktop/features/networking/)。

## 端口映射与隔离各负责什么

`-p 127.0.0.1:8080:80` 限制宿主发布地址；它不会阻止同网络其他容器直接访问 `notes-web:80`。控制谁能互相访问，还需要合理拆分网络、管理容器加入权限和配置应用认证。

数据库只供后端使用时，可以完全不发布数据库端口。前端、后端和数据库可以按需要加入不同网络，避免把内部服务全部暴露到宿主。

## 删除实验资源

```bash
docker stop notes-web
docker rm notes-web
docker network rm notes-net
```

只有网络中不再有容器占用，才能正常删除。桥接网络与端口发布的语义可查阅[自定义 bridge 网络](https://docs.docker.com/engine/network/drivers/bridge/)和[端口发布](https://docs.docker.com/engine/network/port-publishing/)。多服务配置见 [Compose 入门](../compose/)。
