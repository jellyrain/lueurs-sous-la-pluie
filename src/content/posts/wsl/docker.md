---
title: WSL：接入 Docker Desktop 并运行容器
image: ./images/docker-cover.webp
published: 2026-12-29
description: 为指定发行版打开集成，确认 Docker CLI 连接的引擎，用只读挂载从 Windows 查看容器页面。
tags: [WSL, Docker, Ubuntu]
category: WSL
slug: wsl/docker
series: WSL 安装、开发与维护
seriesOrder: 13
showLicense: false
---

PowerShell 已经能运行 `docker ps`，Ubuntu 里却提示找不到 `docker`。还有一种情况更隐蔽，两边都能列出容器，但看到的列表完全不同。用一次本地网页试验，可以同时确认命令来源、引擎连接、目录挂载和端口发布。

[按问题查阅 WSL 系列](../../../wsl/)

## 在 Windows 打开目标发行版的集成

本篇采用 Docker Desktop 的 **WSL 2 后端和 Linux 容器模式**。先在 **PowerShell** 查看 WSL 软件包版本与发行版架构。

```powershell
wsl.exe --version
wsl.exe --list --verbose
```

Docker 的 [WSL 后端指南](https://docs.docker.com/desktop/features/wsl/)列出 WSL 软件包的最低要求为 2.1.5。还要满足所安装 Desktop 版本的 Windows 系统要求。`Ubuntu-24.04` 所在行的 `VERSION` 应为 `2`，这两处数字含义不同。

如果 Ubuntu 里曾独立安装 Docker Engine 或 CLI，先确认旧引擎上的镜像、卷与容器数据归属并做好备份。按安装来源处理冲突后再切换。本文只使用 Desktop 提供的引擎。

1. 在 Windows [安装并启动 Docker Desktop](https://docs.docker.com/desktop/setup/install/windows-install/)，等待引擎就绪。
2. 在 Settings → General 确认使用 WSL 2 引擎。某些安装默认启用，界面不显示这个开关。
3. 进入 Settings → Resources → WSL Integration，为 `Ubuntu-24.04` 打开集成，应用设置。若找不到入口，确认当前处于 Linux 容器模式，并检查实际使用的后端。
4. 重新打开 Ubuntu 终端。使用 VS Code 时，确认窗口连接的也是这套发行版。

## 对照两端的连接

在 **Ubuntu Bash** 执行以下检查。

```bash
echo "$WSL_DISTRO_NAME"
type -a docker
docker context ls
docker version
docker info --format '{{.OSType}} {{.Name}}'
```

`docker version` 应同时显示 Client 和 Server，最后一条应以 `linux` 开头。只有客户端版本时，先解决连接问题。Windows 和 Ubuntu 的 context 名称可以不同，下面用同一个容器 ID 验证是否到达同一引擎。

若你平时也用远程 Docker 主机，先执行 `docker context inspect "$(docker context show)"`，确认端点属于本机 Desktop，再做挂载试验。还可以用以下命令查看当前 Shell 是否设置过影响连接的变量。

```bash
env | cut -d= -f1 | grep -E '^DOCKER_(CONTEXT|HOST|TLS_VERIFY|CERT_PATH)$'
```

没有匹配时不会输出。若有意配置了远程端点，另开一个干净的会话再试，不要直接删除团队的配置。

## 让容器读取 Ubuntu 里的文件

在 **Ubuntu Bash** 新建一个只放测试页面的目录。下面使用官方 Nginx 镜像，首次运行需要能访问镜像仓库。

```bash
mkdir -p ~/projects
site=$(mktemp -d "$HOME/projects/wsl-page.XXXXXX")
printf '<h1>served from Ubuntu</h1>\n' > "$site/index.html"
docker run --detach --rm --name wsl-page \
  --publish 127.0.0.1:8767:80 \
  --mount "type=bind,src=$site,dst=/usr/share/nginx/html,readonly" \
  nginx:alpine
```

成功时会返回一串容器 ID。若有重名容器或端口冲突，给试验换个名字或端口，后续命令同步修改，不要停止不明容器。

| 设置 | 结果 |
| --- | --- |
| `src=$site` | 文件由 Ubuntu 里的编辑器维护，保持这个终端打开以便复用变量 |
| `dst=/usr/share/nginx/html` | 容器在 Nginx 默认页面目录读取这些文件 |
| `readonly` | 这个容器不能通过挂载改写源目录 |
| `127.0.0.1:8767:80` | 把宿主的 IPv4 回环端口 8767 发布到容器的 80 端口 |
| `--rm` | 容器停止后自动移除，源目录仍保留 |

这里限定发布地址，避免默认绑定到所有网卡。涉及旧版 Engine 的网络限制请查 [Docker 端口发布说明](https://docs.docker.com/engine/network/port-publishing/)。

## 从 Windows 验证，再回 Ubuntu 改一行

在 **PowerShell** 执行以下命令，第一条的 ID 应和刚才启动时返回的一致。

```powershell
docker inspect --format '{{.Id}}' wsl-page
docker port wsl-page
curl.exe --noproxy "*" -fsS http://127.0.0.1:8767/
```

最后一条应返回 `<h1>served from Ubuntu</h1>`。回到保留了 `$site` 的 **Ubuntu Bash** 中改动页面。

```bash
printf '<h1>updated in WSL</h1>\n' > "$site/index.html"
docker exec wsl-page cat /usr/share/nginx/html/index.html
```

容器内应读到 `updated in WSL`。在 Windows 重新请求也应看到新内容，无需重建镜像。

- Windows 查不到这个 ID 时，先比较两端端点和环境变量。
- 容器内文件不对，运行 `docker inspect --format '{{json .Mounts}}' wsl-page`，核对绑定的源和目标。
- 容器有新文件但浏览器没变，检查 `docker port` 和 `docker logs --tail 20 wsl-page`，确认请求是否真的进了容器。

确认是自己刚启动的容器后，在 **Ubuntu Bash** 执行 `docker stop wsl-page`。再用 `cat "$site/index.html"` 检查源文件仍在。若需要进一步学习镜像、卷和 Compose，可以从 [Docker 系列](../../../docker/)继续。发行版导出也不会把 Desktop 管理的所有卷一起备份。
