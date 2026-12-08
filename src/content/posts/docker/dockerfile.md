---
title: Dockerfile：把应用构建成镜像
image: ./images/dockerfile-cover.webp
published: 2026-12-08
description: 从静态网站构建完整镜像，理解 Dockerfile、构建上下文与启动命令，再用独立例子分清 RUN、CMD 和 ENTRYPOINT。
tags: [Docker, Dockerfile]
category: Docker
slug: docker/dockerfile
series: Docker 从入门到部署
seriesOrder: 7
showLicense: false
---

目录挂载适合边改边看，但把网站交给另一台服务器时，不想再逐个复制网页和说明目录位置。可以把文件放进镜像，让镜像同时携带网站内容和启动方式。

[按问题查阅本系列](../../../docker/)

本文需要支持 Linux 容器与 Buildx 的 Docker 环境，命令使用 Bash。先做一个完整静态网站，再用短例子观察启动参数怎样组合。

## 准备最小目录

创建 `docker-site` 目录，并在其中保存两个文件：

```text
docker-site/
├── Dockerfile
└── index.html
```

`index.html`：

```html
<!doctype html>
<html lang="zh-CN">
  <meta charset="utf-8">
  <title>Notes</title>
  <h1>Notes site 1.0</h1>
  <p>This page is included in the image.</p>
</html>
```

`Dockerfile`：

```dockerfile
# syntax=docker/dockerfile:1
FROM nginx:1.28-alpine
COPY index.html /usr/share/nginx/html/index.html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
```

`FROM` 选择基础镜像；`COPY` 把构建输入复制进镜像；`EXPOSE` 记录监听端口；`CMD` 给出默认启动命令。这里保留了基础镜像的入口脚本，并把命令交给它启动。

## 构建、运行并验证

在 `docker-site` 中执行：

```bash
docker build -t notes-site:1.0 .
docker run -d --name notes-site -p 127.0.0.1:8080:80 notes-site:1.0
curl http://127.0.0.1:8080
```

响应应包含 `Notes site 1.0`，即使运行时没有挂载当前目录，也能读到网页。这里的 `-t` 赋予镜像标签，末尾 `.` 指定当前目录为构建上下文。

构建需要访问基础镜像所在仓库。仓库连接失败、构建失败、容器启动失败属于不同阶段，先根据终端输出定位阶段。

## Dockerfile 位置不等于上下文

`COPY index.html ...` 的来源相对于**构建上下文**，不是随意从宿主绝对路径读取文件。默认不能用 `COPY ../secret.txt ...` 访问上下文之外的文件。

例如项目结构是 `site/Dockerfile` 与 `site/index.html`，在项目根目录可执行：

```bash
docker build -f site/Dockerfile -t notes-site:1.0 site
```

最后的 `site` 决定 `COPY index.html` 从哪里找文件。把 Dockerfile 放在别处并不会自动改变它。

## RUN、CMD 和 ENTRYPOINT 在什么时候执行

| 指令 | 执行时机 | 常见用途 |
| --- | --- | --- |
| `RUN` | 构建阶段 | 安装依赖、编译、生成文件 |
| `CMD` | 容器启动时 | 默认命令或默认参数 |
| `ENTRYPOINT` | 容器启动时 | 相对固定的可执行程序 |

在另一个目录保存下面的 `Dockerfile`：

```dockerfile
FROM alpine:3.22
RUN printf 'created during build\n' > /message.txt
ENTRYPOINT ["cat"]
CMD ["/message.txt"]
```

构建和运行：

```bash
docker build -t message:1.0 .
docker run --rm message:1.0
```

输出：

```text
created during build
```

`RUN` 在构建时写了文件；容器默认执行的是 `cat /message.txt`。再传入另一个参数：

```bash
docker run --rm message:1.0 /etc/os-release
```

此时默认 `CMD` 被替换，实际执行 `cat /etc/os-release`。想临时更换入口，可写：

```bash
docker run --rm --entrypoint sh message:1.0 -c 'echo temporary command'
```

JSON 数组形式不会自动进行 shell 的 `$VAR` 展开、管道和重定向。确实需要 shell 时应显式使用 `sh -c`，同时理解信号转发与主进程的关系。

## 为什么启动服务要留在前台

容器生命周期跟随主进程。若启动脚本把服务放到后台后直接退出，容器也会退出。Nginx 示例使用 `daemon off;` 让服务留在前台。

自行编写入口脚本时，最后可以用 `exec 程序 参数` 替换 shell，使应用成为接收停止信号的主进程。不要用无意义的无限循环维持一个已经失效的服务容器。

## 修改文件后发布新版本

把网页标题改为 `Notes site 1.1`，重新构建：

```bash
docker build -t notes-site:1.1 .
docker stop notes-site
docker rm notes-site
docker run -d --name notes-site -p 127.0.0.1:8080:80 notes-site:1.1
```

旧容器不会因为新镜像构建完成就自动更新。保留清晰的版本标签，才能确认运行内容并准备回滚。

下一步可学习[缓存与多阶段构建](../build-optimization/)。指令细节见 [Dockerfile 参考](https://docs.docker.com/reference/dockerfile/)，输入文件的范围见[构建上下文](https://docs.docker.com/build/concepts/context/)。
