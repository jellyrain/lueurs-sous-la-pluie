---
title: Docker：查找、保存与整理镜像
image: ./images/images-cover.webp
published: 2026-12-08
description: 读懂镜像名称、标签与摘要，练习拉取、检查、打标签和离线传输，区分镜像归档与容器文件系统导出。
tags: [Docker, 镜像]
category: Docker
slug: docker/images
series: Docker 从入门到部署
seriesOrder: 4
showLicense: false
---

同事让你“用和服务器一样的 Nginx 镜像”，只给一个 `nginx:latest` 并不足以锁定内容。标签可以变化，镜像还可能包含多个 CPU 平台的版本。先把名称和摘要记录清楚，再考虑怎样下载、传输和清理。

[按问题查阅本系列](../../../docker/)

本文需要已连接的 Linux 容器引擎，命令在 Bash 中执行。

## 读懂一个完整名称

```text
docker.io/library/nginx:1.28-alpine
```

| 部分 | 作用 |
| --- | --- |
| `docker.io` | 仓库服务地址；省略时通常使用 Docker Hub |
| `library/nginx` | 仓库路径；Docker Hub 官方镜像常使用 `library` 命名空间 |
| `1.28-alpine` | 标签，由镜像维护者赋予含义 |

不写标签时默认使用 `latest`。它只是默认标签，不保证是最新发布、最新稳定或适合生产的版本。

选择镜像时检查发布者、支持的平台、标签说明与维护状态。本文固定使用一些教学标签，不把它们称作当前最新版本。部署前应结合自己的兼容性与更新策略选择。

## 拉取并检查镜像

```bash
docker pull nginx:1.28-alpine
docker image ls nginx
docker image inspect nginx:1.28-alpine --format '{{json .RepoDigests}}'
docker image inspect nginx:1.28-alpine --format '{{.Os}}/{{.Architecture}}'
```

第一次输出摘要列表，形式类似 `nginx@sha256:...`。实际哈希取决于拉取的内容，不要复制文章里省略的占位符当作完整地址。

查看启动默认值：

```bash
docker image inspect nginx:1.28-alpine --format '{{json .Config.Entrypoint}} {{json .Config.Cmd}}'
docker history nginx:1.28-alpine
```

`history` 展示镜像层的构建历史线索，不能保证还原出原项目的完整 Dockerfile，也不能代替镜像安全检查。

## 标签、镜像 ID 与摘要怎么选

| 标识 | 常见用途 | 需要注意 |
| --- | --- | --- |
| 标签 | 人阅读和发布版本，如 `notes-web:1.0` | 可以重新指向别的内容 |
| 本地镜像 ID | 在当前引擎定位镜像 | 不是远程仓库的完整可拉取地址 |
| 仓库摘要 | 依据内容拉取，如 `仓库@sha256:完整摘要` | 仍要核对平台及仓库访问权限 |

多平台镜像的索引摘要和平台专属 manifest 摘要可能不同。记录发布版本时，把仓库地址、使用的平台和摘要一起保存，比只抄一个短 ID 更清楚。

如果标签已经更新，`docker pull` 会更新本地标签的指向，但已经存在的容器仍使用创建时的镜像。要切换版本，需要重建容器。

## 给同一份镜像增加本地标签

```bash
docker tag nginx:1.28-alpine local-web:demo
docker image ls local-web
```

新标签引用同一份镜像内容，不会再复制一套所有层。它也没有上传到远程；上传需要 `docker push`，见[镜像仓库](../registry/)。

## 把镜像带到离线机器

在来源机器保存镜像：

```bash
docker image save -o nginx-demo.tar nginx:1.28-alpine
```

把 `nginx-demo.tar` 传到另一台机器，再执行：

```bash
docker image load -i nginx-demo.tar
docker image ls nginx
```

`save` / `load` 保留镜像层和所保存的标签。离线目标仍需兼容的操作系统与 CPU 架构；归档不能把 amd64 镜像变成 arm64 镜像。归档中也不会自动包含运行参数、容器网络或数据卷。

`docker container export` 导出的是容器文件系统，和 `docker image save` 不同。它不包含卷内数据，也不是完整应用备份；把它再 `import` 回来，不能指望自动恢复原镜像配置与层历史。

## 删除标签前先查看引用

```bash
docker ps -a --filter ancestor=nginx:1.28-alpine
docker image rm local-web:demo
```

删除本地额外标签不会影响远程仓库。若同一镜像仍有其他标签或被容器引用，底层内容未必释放；遇到引用冲突，应先判断容器是否还需要，再删除对应容器，而不是直接加 `--force`。

更大范围的磁盘清理见[资源与空间管理](../resources/)。镜像命令细节可查阅 [pull](https://docs.docker.com/reference/cli/docker/image/pull/)、[save](https://docs.docker.com/reference/cli/docker/image/save/)、[load](https://docs.docker.com/reference/cli/docker/image/load/)和 [export](https://docs.docker.com/reference/cli/docker/container/export/)。
