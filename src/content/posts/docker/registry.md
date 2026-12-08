---
title: Docker：把镜像推送到仓库
image: ./images/registry-cover.webp
published: 2026-12-08
description: 给本地镜像添加远程仓库标签，完成登录、推送与拉取，并用仅绑定回环地址的仓库验证完整流程。
tags: [Docker, 镜像仓库]
category: Docker
slug: docker/registry
series: Docker 从入门到部署
seriesOrder: 9
showLicense: false
---

镜像已经在开发机上构建成功，服务器却提示找不到 `notes-site:1.0`。这个名字可能只存在于开发机本地；给另一台机器使用，需要把镜像推送到双方都能访问的仓库服务。

[按问题查阅本系列](../../../docker/)

本文在 Bash 中操作。先用 Nginx 镜像作为练习内容，之后换成自己的应用镜像时，标签和推送流程相同。

## 推送地址包含哪几部分

Docker Hub 上的应用镜像可以命名为：

```text
docker.io/你的命名空间/notes-site:1.0.0
```

公司仓库可能是：

```text
registry.example.com/team/notes-site:1.0.0
```

`registry.example.com` 是示意域名，实际操作要换成你有权限的服务。镜像标签必须包含正确仓库前缀，`docker login` 不会替你把一个本地短名称自动改成公司的地址。

## 先在本机验证推送链路

下面只用于**单机练习**：仓库端口绑定宿主回环地址，不提供公网认证服务。

```bash
docker volume create registry-data
docker run -d --name demo-registry -p 127.0.0.1:5000:5000 --mount type=volume,src=registry-data,dst=/var/lib/registry registry:2
curl http://127.0.0.1:5000/v2/
```

正常响应为 `{}`。Docker 引擎通常对 localhost 仓库提供本机开发例外；如当前引擎策略要求 HTTPS，应按仓库与引擎文档配置可信证书，不要把整个网络加入不安全仓库列表。

拉取并打上带仓库前缀的标签：

```bash
docker pull nginx:1.28-alpine
docker tag nginx:1.28-alpine localhost:5000/notes-site:1.0.0
docker push localhost:5000/notes-site:1.0.0
```

最后一步输出上传层与摘要。已经存在的共享层可能显示跳过上传，这不代表推送失败。

再从仓库拉取，并验证内容：

```bash
docker pull localhost:5000/notes-site:1.0.0
docker run --rm localhost:5000/notes-site:1.0.0 nginx -v
```

这次镜像标签指向本机 registry。本例推送的是 Nginx，`notes-site` 只是练习的仓库名，并没有改变镜像内部程序。

## 使用远程仓库时先登录

以自己的 Docker Hub 账户为例，先创建或确认有权推送的仓库，再执行：

```bash
docker login --username YOUR_DOCKERHUB_USER
docker tag nginx:1.28-alpine YOUR_DOCKERHUB_USER/notes-site:1.0.0
docker push YOUR_DOCKERHUB_USER/notes-site:1.0.0
```

把 `YOUR_DOCKERHUB_USER` 替换为真实命名空间，按提示使用适当凭据。CI 中适合用专用短权限令牌，并通过 `--password-stdin` 从秘密管理环境传入，而不是把令牌直接写在命令参数、脚本或仓库文件中。

私有 registry 则使用 `docker login 实际仓库域名`，不要在登录地址后附仓库路径。认证成功也不代表对每个 repository 都有写权限。

Docker 的凭据存储行为与系统的 credential helper 配置有关；不要把整个 Docker 配置目录复制给别人。命令语义见 [login](https://docs.docker.com/reference/cli/docker/login/)与 [push](https://docs.docker.com/reference/cli/docker/image/push/)。

## 给发布版本保留稳定的名字

| 标签 | 建议用途 |
| --- | --- |
| `1.0.0` | 一次明确发布，发布后尽量不覆盖 |
| `git-a1b2c3d` | 关联到源码提交，便于定位构建来源 |
| `stable` | 可移动的渠道名，方便人选择，但不能单独保证回滚内容 |

标签是否允许覆盖由仓库策略决定。严谨部署可以记录完整仓库摘要，并使用 `仓库@sha256:完整摘要` 拉取。摘要能固定内容，但不能证明发布者身份或内容安全，仍需要信任与更新机制。

## 发布前核对平台

开发机为 ARM、服务器为 amd64 时，单平台构建可能无法在服务器启动。可以先查看镜像发布的平台：

```bash
docker buildx imagetools inspect nginx:1.28-alpine
```

已有正确配置的多平台 builder 时，可在应用项目中执行：

```bash
docker buildx build --platform linux/amd64,linux/arm64 -t YOUR_DOCKERHUB_USER/notes-site:1.0.0 --push .
```

这需要构建器支持相关平台，并保证基础镜像与应用依赖兼容。不是加了参数就自动完成原生编译和每个平台的运行验证，详见[多平台构建](https://docs.docker.com/build/building/multi-platform/)。

## 本机仓库的使用边界

另一台电脑的 `localhost:5000` 指向它自己，不能访问你机器的回环仓库。跨机器使用时需要实际域名或地址、可信 TLS、访问控制、持久存储与备份；不要直接把本例的无认证 HTTP 端口发布到公网。

清理本例容器：

```bash
docker stop demo-registry
docker rm demo-registry
```

卷里仍有上传的数据。确定练习镜像不再需要后再执行 `docker volume rm registry-data`。仓库部署的完整条件见 [Distribution 部署指南](https://distribution.github.io/distribution/about/deploying/)。
