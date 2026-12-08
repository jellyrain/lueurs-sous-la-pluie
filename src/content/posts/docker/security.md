---
title: Docker：用最小权限运行应用
image: ./images/security-cover.webp
published: 2026-12-08
description: 构建非 root 静态网站，逐步加入只读根文件系统、临时写目录和能力限制，并检查挂载、密钥与 Docker socket 的权限边界。
tags: [Docker, 安全]
category: Docker
slug: docker/security
series: Docker 从入门到部署
seriesOrder: 16
showLicense: false
---

应用只需要读网页和监听一个高位端口，却默认以 root 运行，还能写镜像目录、访问宿主工具目录。缩小这些权限，可以减少程序被错误操作或被利用后的影响范围。

[按问题查阅本系列](../../../docker/)

本文先建立一个可运行的本地网站，再逐项验证限制。需要 Linux 容器引擎与 Bash。安全参数必须和应用实际需要配合，不能靠堆叠开关代替验证。

## 构建一个普通用户运行的网站

创建独立目录，保存 `index.html`：

```html
<!doctype html>
<html lang="zh-CN">
  <meta charset="utf-8">
  <title>Safe site</title>
  <h1>Read-only notes site</h1>
</html>
```

保存 `Dockerfile`：

```dockerfile
FROM python:3.13-alpine
ENV PYTHONDONTWRITEBYTECODE=1
WORKDIR /app
COPY --chown=10001:10001 index.html /app/index.html
USER 10001:10001
EXPOSE 8080
CMD ["python", "-m", "http.server", "8080", "--bind", "0.0.0.0"]
```

这里使用 Python 自带 HTTP 服务帮助观察权限，只适合本机实验。它不是带认证、TLS 和访问治理的生产 Web 服务。

`USER` 改变容器内启动进程的身份；`COPY --chown` 明确文件归属。数字用户不要求镜像中一定有同名账户，但某些应用需要 home 目录或用户数据库条目，应按它们的需要创建真实用户。

## 加上只读根文件系统和临时目录

```bash
docker build -t safe-site:1.0 .
docker run -d --name safe-site --read-only --tmpfs /tmp:rw,noexec,nosuid,size=16m,uid=10001,gid=10001 --cap-drop ALL --security-opt no-new-privileges=true --pids-limit 64 --memory 128m --cpus 0.5 -p 127.0.0.1:8080:8080 safe-site:1.0
curl --fail http://127.0.0.1:8080
```

应返回包含 `Read-only notes site` 的页面。

| 设置 | 缩小哪一部分权限 |
| --- | --- |
| `USER 10001:10001` | 避免应用默认以容器内 root 身份运行 |
| `--read-only` | 根文件系统只读，限制写入容器可写层 |
| `--tmpfs /tmp:...` | 为确实需要的临时数据提供独立、有限的写空间 |
| `--cap-drop ALL` | 去掉不需要的 Linux capabilities |
| `no-new-privileges` | 限制通过执行程序获得额外权限 |
| 资源与进程数限制 | 控制异常负载对宿主的影响 |

这些选项各有边界：只读根文件系统不会自动让其他挂载只读；tmpfs 数据不能用于需要持久化的上传附件；`noexec` 也不是对所有解释器执行方式的完整防护。

## 验证身份与写入范围

```bash
docker exec safe-site id
docker exec safe-site sh -c 'printf test > /app/test.txt'
```

身份应包含 UID/GID `10001`，第二条应因只读文件系统失败。再验证允许的临时目录：

```bash
docker exec safe-site sh -c 'printf temporary > /tmp/test.txt && cat /tmp/test.txt'
docker inspect safe-site --format 'user={{.Config.User}} readonly={{.HostConfig.ReadonlyRootfs}} caps={{json .HostConfig.CapDrop}}'
```

临时目录可写，配置应显示普通用户、`readonly=true` 和被移除的能力。`/tmp` 中的内容在容器停止后不会持久保存。

真实应用可能需要 PID 文件、运行目录或缓存。根据错误日志逐个提供必要目录，而不是一遇到写入失败就退回 root 或关闭整个只读设置。

## 在 Compose 中表达相同限制

本例镜像已经构建后，可用以下服务配置：

```yaml
services:
  web:
    image: safe-site:1.0
    user: "10001:10001"
    read_only: true
    tmpfs:
      - /tmp:rw,noexec,nosuid,size=16m,uid=10001,gid=10001
    cap_drop:
      - ALL
    security_opt:
      - no-new-privileges:true
    pids_limit: 64
    mem_limit: 128m
    cpus: 0.5
    ports:
      - "127.0.0.1:8080:8080"
```

切换到 Compose 运行前先停止并移除前面的 `safe-site`，避免宿主端口冲突。对 Java 应用应用这些约束时，还要按线程数量、内存与临时目录需求调整，不能直接套用 Python 示例的容量。

## 挂载与 Docker socket 决定宿主风险

只挂载真正需要的目录，配置优先只读。把宿主根目录、用户 home 或 SSH 目录整个挂进容器，会扩大应用能触及的范围。

尤其不要为了让应用“方便调用 Docker”，直接挂入 `/var/run/docker.sock`。能控制 Docker API 的程序通常可以创建具有更大宿主权限的容器；把 socket 文件按只读方式挂载，也不能把 API 变成只读接口。

同样，`--privileged`、host 网络和额外 capabilities 都应基于明确需求评估。保持引擎默认的 seccomp 等保护，避免用关闭隔离的方式修复普通权限错误。

## 镜像与密钥也要有边界

基础镜像来自可信维护者，记录版本或摘要，定期重建、扫描并更新。摘要固定内容，不能让旧漏洞自动消失。

构建密钥使用 BuildKit secret，运行密钥使用授权文件或实际秘密管理服务；不要写进 Dockerfile、构建参数、镜像层或公开日志。普通用户仍可读取授予它的 secret，secret 挂载不是防止应用自身泄露凭据的机制。

容器内非 root 用户、Rootless 引擎和 user namespace 是不同层次的措施。需要进一步降低守护进程权限时，可以评估 [Rootless 模式](https://docs.docker.com/engine/security/rootless/)；相关边界见 [Docker 安全说明](https://docs.docker.com/engine/security/)与[守护进程 socket 保护](https://docs.docker.com/engine/security/protect-access/)。

本机实验结束后执行 `docker stop safe-site`、`docker rm safe-site`。需要回查命令或选择下一项实践，可以回到 [Docker 问题导航](../../../docker/)。
