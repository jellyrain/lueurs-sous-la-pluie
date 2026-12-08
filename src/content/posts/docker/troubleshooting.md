---
title: Docker：从日志和容器状态定位故障
image: ./images/troubleshooting-cover.webp
published: 2026-12-08
description: 按创建、进程、监听、网络和依赖的顺序排查，结合日志、退出码与 OOM 状态定位容器退出和服务连接失败。
tags: [Docker, 故障排查]
category: Docker
slug: docker/troubleshooting
series: Docker 从入门到部署
seriesOrder: 13
showLicense: false
---

浏览器连接失败时，直接重启全部容器可能暂时改变现象，也可能丢掉最有价值的状态。先确定请求在哪一层失败，再改一个能验证原因的配置。

[按问题查阅本系列](../../../docker/)

本文使用 Bash 与 Linux 容器。先给一套可直接运行的退出实验，再把相同的检查方法用于网站和 Compose 项目。

## 容器不在 ps 里，不等于从未启动

创建一个故意失败的短任务：

```bash
docker run --name exit-demo alpine:3.22 sh -c 'echo configuration missing >&2; exit 7'
docker ps -a --filter name=exit-demo
docker logs exit-demo
docker inspect exit-demo --format 'status={{.State.Status}} exit={{.State.ExitCode}} oom={{.State.OOMKilled}} error={{.State.Error}}'
```

终端会看到 `configuration missing`，状态中应有退出码 `7`，`oom=false`。这不是 Docker 随机崩溃，而是应用主动报告配置缺失并返回了非零退出码。

排查阶段先保留这个容器；记录状态和日志之后，执行 `docker rm exit-demo` 清理。

## 从最短的检查链开始

以一个名为 `demo-web` 的网站容器为例，替换成自己的名称：

```bash
docker ps -a --filter name=demo-web
docker logs --since 10m --tail 100 demo-web
docker inspect demo-web --format '{{json .State}}'
docker port demo-web
```

| 观察 | 说明什么 | 下一步 |
| --- | --- | --- |
| 容器根本未创建 | `run` 在创建前失败 | 看原命令错误、镜像拉取与配置 |
| Created，未正常运行 | 启动准备或运行时失败 | 看 `State.Error`、挂载、端口与入口 |
| Exited，退出码 0 | 主进程完成 | 判断本来是短任务还是服务意外退出 |
| Exited，非零 | 程序或运行时报告失败 | 对照日志与程序退出语义 |
| Running，但访问失败 | 进程存在，服务未必就绪 | 检查监听、映射、依赖和健康状态 |

`docker logs` 主要读取标准输出与标准错误。如果应用只写容器内文件，日志可能为空；应该把服务日志输出到标准流，或明确安排日志采集。

## 退出码不是根因证明

| 结果 | 常见解释 | 还要核对 |
| --- | --- | --- |
| 126 | 命令找到但无法执行 | 文件权限、格式、挂载的执行限制 |
| 127 | 命令未找到 | 入口路径、镜像内容、PATH |
| 137 | 进程被 SIGKILL 等方式结束 | `OOMKilled`、人工强制结束、宿主事件 |
| 143 | 常见于收到 SIGTERM | 是否来自正常停止，以及程序如何处理信号 |

例如 137 不能单独证明内存不足。先看 `State.OOMKilled`，再看宿主内核与服务日志、容器内存限制和监控。退出码也可能由程序自行设置，必须结合上下文。

## 端口占用与监听错误怎样区分

可以先创建两个竞争同一宿主端口的容器：

```bash
docker run -d --name port-one -p 127.0.0.1:18080:80 nginx:1.28-alpine
docker run -d --name port-two -p 127.0.0.1:18080:80 nginx:1.28-alpine
```

第二条应报告端口无法分配。先检查 `docker ps` 与宿主的 `ss -ltn` 等端口工具，确认 18080 由谁占用，再选择停止旧服务或修改映射。不要随意结束不认识的进程。

如果容器成功运行，宿主访问却失败，检查：

1. `docker port` 是否发布了期望端口。
2. 容器里的服务是否监听正确端口与接口。
3. HTTP 与 HTTPS 协议是否匹配。
4. 请求是否打到引擎所在机器，以及防火墙是否放行。

只监听容器 `127.0.0.1` 的程序通常不能接收桥接接口来的流量。程序要对容器外提供服务时，通常监听 `0.0.0.0`，再由宿主映射控制暴露范围。

实验结束：

```bash
docker rm -f port-one
docker rm -f port-two
```

这里强制删除的是本篇专门创建的临时容器；处理真实数据库仍应优先正常停止。

## Compose 先看最终配置和依赖

在项目目录执行：

```bash
docker compose config --quiet
docker compose ps -a
docker compose logs --since 10m --tail 100 app db
```

`app`、`db` 是[Java 实战](../java-web/)的服务名。自己的项目应换成实际名称。需要核对变量时可以检查解析后的 `config`，但先确认其中是否包含凭据，再决定怎样保存或分享。

应用连不上数据库时，按“服务名能否解析 → 目标端口是否监听 → 数据库是否就绪 → 凭据与库名 → 表与权限”逐步检查。已经能连通后仍失败，不应继续改宿主端口映射。

健康状态可以这样查看：

```bash
docker inspect "$(docker compose ps -q db)" --format '{{json .State.Health}}'
```

健康检查本身也可能写错。精简镜像没有 `curl`，却把 `curl` 用作探针时，检查失败只说明探针命令无法执行，不足以证明应用服务坏了。

## 保存证据后再改配置

记录镜像标签与摘要、退出时间、原始错误、当前配置和最近变更。一次只修改一个假设相关的因素，随后用相同请求验证结果。

容器无法启动时不需要先进入它；`exec` 只适用于正在运行的容器。重启策略也不能替代根因修复。命令细节见 [inspect](https://docs.docker.com/reference/cli/docker/inspect/)、[logs](https://docs.docker.com/reference/cli/docker/container/logs/)和[内存约束](https://docs.docker.com/engine/containers/resource_constraints/)。
