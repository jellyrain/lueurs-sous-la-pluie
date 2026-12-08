---
title: Docker：安装环境并验证运行
image: ./images/installation-cover.webp
published: 2026-12-08
description: 按操作系统选择 Docker Desktop 或 Engine，在 Ubuntu 配置官方软件源，并检查 context、引擎和 Compose 插件。
tags: [Docker, Linux]
category: Docker
slug: docker/installation
series: Docker 从入门到部署
seriesOrder: 2
showLicense: false
---

终端能执行 `docker --version`，只说明找到了客户端。真正运行容器还需要 Docker Engine；多服务示例另外需要 Compose 插件。安装完成的目标，是客户端能连接引擎，并成功运行一个短命容器。

[按问题查阅本系列](../../../docker/)

本文运行 **Linux 容器**。后续多行命令按 Bash 编写：Linux、macOS 可以使用对应终端，Windows 可在已与 Docker Desktop 集成的 WSL 2 发行版中执行。

## 根据环境选安装方式

| 环境 | 常见选择 | 需要确认 |
| --- | --- | --- |
| Windows 开发机 | Docker Desktop，使用受支持的 WSL 2 后端 | 硬件虚拟化、WSL 版本、Linux 容器模式及发行版集成 |
| macOS 开发机 | 与 Apple silicon 或 Intel 匹配的 Docker Desktop | 下载架构与系统要求 |
| Linux 开发机或服务器 | 对应发行版的 Docker Engine | 官方支持范围、服务启动、Compose 与 Buildx 插件 |

Desktop 依据系统和组织情况可能有不同的许可条件，安装前查看其[安装入口与订阅条款](https://docs.docker.com/desktop/)。服务器通常只需要 Engine，不需要桌面应用。

## Windows 与 macOS：先启动 Desktop

从官方安装页选择自己的系统与 CPU 架构，按安装程序完成配置，再启动 Docker Desktop，等待引擎就绪。

Windows 使用 WSL 2 时，在 Desktop 设置中启用目标发行版的 WSL Integration，然后在该发行版的终端验证。不要为了让命令可用，又在同一个发行版里重复安装另一套 Engine，造成 context 和数据位置混淆。

验证命令：

```bash
docker version
docker compose version
docker buildx version
```

第一条应同时出现 Client 与 Server，后两条分别输出 Compose 和 Buildx 的版本。如果只有 Client，先确认 Desktop 是否已经启动。

## Ubuntu：使用官方 apt 软件源

下面以一台新装的 **Ubuntu 24.04 LTS** 为例，需要 `sudo` 权限。其他发行版按[Engine 安装页](https://docs.docker.com/engine/install/)选择对应步骤，不要直接套用 Ubuntu 仓库。

先查看发行版与架构：

```bash
cat /etc/os-release
dpkg --print-architecture
```

如果机器已经装过发行版自带的 Docker、Podman 兼容包或旧版 containerd，先按官方页面核对冲突包和现有服务，保存配置与数据，再决定如何处理。以下步骤以没有冲突包的新环境为前提。

安装证书与下载工具，保存 Docker 公钥：

```bash
sudo apt-get update
sudo apt-get install -y ca-certificates curl
sudo install -m 0755 -d /etc/apt/keyrings
sudo curl -fsSL https://download.docker.com/linux/ubuntu/gpg -o /etc/apt/keyrings/docker.asc
sudo chmod a+r /etc/apt/keyrings/docker.asc
```

创建软件源文件：

```bash
sudo tee /etc/apt/sources.list.d/docker.sources > /dev/null <<EOF
Types: deb
URIs: https://download.docker.com/linux/ubuntu
Suites: $(. /etc/os-release && echo "${UBUNTU_CODENAME:-$VERSION_CODENAME}")
Components: stable
Architectures: $(dpkg --print-architecture)
Signed-By: /etc/apt/keyrings/docker.asc
EOF
```

安装引擎、CLI 和两个插件：

```bash
sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin
sudo systemctl enable --now docker
sudo docker version
sudo docker compose version
```

软件源步骤依据[官方 Ubuntu 安装说明](https://docs.docker.com/engine/install/ubuntu/)。软件包具体版本随仓库更新；需要固定版本的服务器，应先用 `apt-cache policy docker-ce` 查询，并记录整套组件的版本。

## 决定怎样获得引擎访问权限

Linux 上可以继续给 Docker 命令加 `sudo`。如果想按后续文章直接输入 `docker`，可以让自己的账户加入 `docker` 组：

```bash
sudo usermod -aG docker "$USER"
```

注销并重新登录后，再运行 `docker version`。`docker` 组通常能控制具有宿主 root 权限的守护进程，因此只应加入可信的管理账户；它不是普通的只读权限。多用户机器还可以评估 [Rootless 模式](https://docs.docker.com/engine/security/rootless/)。

## 做一次完整验证

以下命令假设当前账户已经有引擎访问权限；否则在 Linux 上加 `sudo`：

```bash
docker context ls
docker context show
docker info --format '{{.OSType}}'
docker run --rm hello-world
```

`OSType` 应是 `linux`，最后一条会拉取测试镜像、创建容器、输出欢迎说明并退出。`--rm` 让这个已经完成任务的容器自动删除，镜像仍保留在本机。

最后运行：

```bash
docker ps -a
```

列表里没有刚才的临时容器是正常结果。

## 按错误位置排查

| 现象 | 优先检查 |
| --- | --- |
| `docker: command not found` | CLI 是否安装、终端是否重新打开、WSL 集成是否启用 |
| `Cannot connect to the Docker daemon` | Desktop 或 Engine 是否启动、当前 context 是否正确 |
| socket `permission denied` | 当前用户权限；不要把 socket 改成所有人可写 |
| 拉取镜像超时 | DNS、网络代理、仓库服务可达性；CLI 代理和引擎代理分别配置 |
| `no matching manifest` | CPU 架构和镜像支持的平台是否匹配 |

完成这些检查后，就可以[运行一个真正的网站容器](../containers/)。
