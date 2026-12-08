---
title: Nginx：安装并运行第一个站点
image: ./images/getting-started-cover.webp
published: 2026-12-07
description: 从安装和独立实验目录开始，读懂配置层级，运行网页，再检查配置、平滑重载和停止服务。
tags: [Nginx, Linux, Web 服务]
category: Nginx
slug: nginx/getting-started
series: Nginx 部署与查阅
seriesOrder: 1
showLicense: false
---

把一个 HTML 文件放到服务器上，还需要一个接收 HTTP 请求、找到文件并返回响应的程序。Nginx 可以承担这件事，也可以把请求转发给后端应用。本篇先让一个最小站点跑起来，并建立后续可以反复使用的实验目录。

[按问题查阅本系列](../../../nginx/)

## 安装后，先确认实际使用的程序

以下命令面向 Linux。Debian、Ubuntu 可以使用发行版的软件包：

```bash
sudo apt update
sudo apt install nginx curl
nginx -v
nginx -V
```

Fedora 等使用 DNF 的系统可以运行 `sudo dnf install nginx curl`。包的版本和附带模块由仓库决定，需要官方软件包时，按 [Nginx 的安装说明](https://nginx.org/en/linux_packages.html)选择对应发行版。不要同时混用多个软件源安装同一服务。

`-v` 显示版本，`-V` 还显示构建参数。配置文件位置、运行账户以及 SSL 等模块的可用性，应以实际安装结果为准。下面使用独立目录和 8080 端口，不修改软件包附带的默认站点。

## 准备独立实验目录

```bash
mkdir -p /tmp/nginx-lab/{conf/sites,html,logs}
cd /tmp/nginx-lab
cp /etc/nginx/mime.types conf/mime.types
printf '<h1>Hello, Nginx!</h1>\n' > html/index.html
```

如果 `mime.types` 不在 `/etc/nginx`，先根据 `nginx -V` 的 `--conf-path` 查找。`/tmp` 适合可丢弃的实验；生产站点应使用持久目录，并为运行账户安排读取权限。

将下面内容保存到 `conf/nginx.conf`：

```nginx
worker_processes 1;
pid logs/nginx.pid;
error_log logs/error.log notice;

events {
    worker_connections 256;
}

http {
    include mime.types;
    default_type application/octet-stream;
    access_log logs/access.log;
    include sites/*.conf;
}
```

再创建 `conf/sites/demo.conf`：

```nginx
server {
    listen 127.0.0.1:8080;
    server_name localhost;
    root html;

    location / {
        index index.html;
        try_files $uri $uri/ =404;
    }
}
```

`127.0.0.1` 只接收本机请求。要让其他机器访问，需要调整监听地址，并按实际网络开放端口。这里保留本机监听，便于安全地重复实验。

## 配置为什么要分这些层

| 位置 | 本例放了什么 | 作用 |
| --- | --- | --- |
| 最外层 main | `worker_processes`、`pid` | 管理进程与运行文件 |
| `events` | `worker_connections` | 配置连接处理 |
| `http` | MIME 类型、日志、站点 include | HTTP 服务的公共配置 |
| `server` | 地址、域名、站点目录 | 定义一个虚拟主机 |
| `location` | 路径与处理方式 | 决定如何处理某一类请求 |

简单指令以分号结尾，配置块用花括号包围。`include` 只是把另一份文件的配置放到当前位置解析，所以 `sites/*.conf` 里的 `server` 属于 `http` 层，不能再包一层 `http`。

master 进程负责读取配置和管理 worker；worker 负责处理连接。`worker_connections` 是每个 worker 的连接上限，代理到后端的连接也会消耗连接资源，不能直接把它当作网站可以同时服务的人数。配置结构与进程模型可参见 [官方入门指南](https://nginx.org/en/docs/beginners_guide.html)。

## 检查配置，再启动

```bash
nginx -p /tmp/nginx-lab/ -c conf/nginx.conf -t
nginx -p /tmp/nginx-lab/ -c conf/nginx.conf
curl -i http://127.0.0.1:8080/
```

检查成功后能看到 `syntax is ok` 和 `test is successful`。响应的关键部分应当是：

```text
HTTP/1.1 200 OK
Content-Type: text/html

<h1>Hello, Nginx!</h1>
```

`-p` 指定运行前缀，`-c` 指定配置文件。后面的启动、重载、停止都使用相同参数，避免操作到系统默认实例。`root html` 相对运行前缀解析，因而对应 `/tmp/nginx-lab/html`；`include sites/*.conf` 则相对主配置所在的 `conf` 目录查找。

## 修改之后怎样生效

直接修改 `html/index.html` 后，下一次读取文件就能拿到新内容，不必为改网页重载配置。修改监听地址、路径规则或请求头等配置时，先检查，再重载：

```bash
nginx -p /tmp/nginx-lab/ -c conf/nginx.conf -t
nginx -p /tmp/nginx-lab/ -c conf/nginx.conf -s reload
```

第二条只在检查成功后执行。reload 会让新的 worker 接手请求，旧 worker 继续处理已有请求后退出。长连接可能使旧 worker 保留更久；它不意味着所有连接立即切换到新配置。

实验完成后平滑停止：

```bash
nginx -p /tmp/nginx-lab/ -c conf/nginx.conf -s quit
```

| 操作 | 实验实例 | 软件包的 systemd 服务 |
| --- | --- | --- |
| 查看配置 | 同参数加 `-T` | `sudo nginx -T` |
| 检查配置 | 同参数加 `-t` | `sudo nginx -t` |
| 重载 | 同参数加 `-s reload` | `sudo systemctl reload nginx` |
| 停止 | 同参数加 `-s quit` | `sudo systemctl stop nginx` |

右列只用于由 systemd 管理的默认服务，不要拿它控制本篇的独立实例。`-T` 会输出展开后的配置，分享输出前要检查是否包含内部地址或凭据。

## 无法访问时先查这三处

- `bind() failed`：8080 已被占用，先用 `ss -ltnp` 查看监听者，或换一个端口。
- `open() ... failed`：确认前缀、配置路径与文件权限，尤其检查所有父目录是否可进入。
- 配置检查通过但请求失败：`-t` 只能检查配置和相关资源，不能保证 DNS、网络和后端服务都正常；继续看 `logs/error.log`。

下篇[理解请求匹配与文件路径](../request-routing/)，把“域名、URL 路径和磁盘文件”之间的关系分清。
