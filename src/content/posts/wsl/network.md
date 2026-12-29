---
title: WSL：连通本地服务并排查 DNS 与代理
image: ./images/network-cover.webp
published: 2026-12-29
description: 在 Ubuntu 启动本地网页，分别从两端测试端口，再按网络模式检查宿主地址、域名解析与 HTTP 代理。
tags: [WSL, Windows, Linux, 网络]
category: WSL
slug: wsl/network
series: WSL 安装、开发与维护
seriesOrder: 8
showLicense: false
---

Ubuntu 里已经启动了网页，Windows 浏览器却打不开。与此同时，Ubuntu 下载软件也报错。先分别测试三条路径，才能知道该去改服务、网络模式还是代理。

| 要验证的路径 | 第一项检查 |
| --- | --- |
| Windows 浏览器访问 Ubuntu | 服务在 Linux 里监听哪个地址和端口 |
| Ubuntu 访问 Windows 工具 | WSL 的网络模式和工具绑定的地址 |
| Ubuntu 访问外部站点 | 名称能否解析、是否必须经过代理 |

[按问题查阅 WSL 系列](../../../wsl/)

## 先让一个已知页面在 Ubuntu 内可用

在 **Ubuntu Bash** 准备工具。如果软件源已经失联，先用后面的 `getent` 检查名称解析，恢复后再安装缺少的程序。

```bash
sudo apt update
sudo apt install python3 curl iproute2
```

单独创建一个只含测试页的目录，启动 Python 自带的开发服务器。只绑定 IPv4 回环地址，避免把整个主目录共享出去。

```bash
site=$(mktemp -d)
printf 'hello from Ubuntu\n' > "$site/index.html"
python3 -m http.server 8765 --bind 127.0.0.1 --directory "$site"
```

保持这个窗口打开。在第二个 **Ubuntu Bash** 标签页检查同一端口。

```bash
ss -ltn 'sport = :8765'
curl --noproxy '*' -fsS http://127.0.0.1:8765/
```

应先看到 `LISTEN` 和 `127.0.0.1:8765`，再收到下面的正文。

```text
hello from Ubuntu
```

没有监听记录，回第一个窗口看进程是否已经退出。若报 `Address already in use`，换一个空闲端口并同步修改后续 URL。能连上却收到别的内容时，先查原有进程占用了哪个端口。

## 从 Windows 请求同一个页面

在 **PowerShell** 中调用 `curl.exe`，明确使用 Windows 的程序。这里仅对发往本机的这次请求跳过代理。

```powershell
Test-NetConnection 127.0.0.1 -Port 8765
curl.exe --noproxy "*" -fsS http://127.0.0.1:8765/
```

检查 `TcpTestSucceeded` 是否为 `True`，并核对输出是否仍是 `hello from Ubuntu`。然后在 Windows 浏览器打开 `http://127.0.0.1:8765/`。Ubuntu 服务窗口里应该多一条访问记录。

- 两次命令行请求都成功，只有浏览器失败，检查浏览器是否强制切换到了 HTTPS，或把本机地址发给了代理。
- Ubuntu 成功而 Windows 端口测试失败，检查是否在 NAT 模式下关闭了 `localhostForwarding`，以及 Windows 防火墙策略是否阻止了连接。
- Windows 能连接，Ubuntu 窗口却没有访问记录，用 `Get-NetTCPConnection -LocalPort 8765 -State Listen` 查看 Windows 监听项，排除同端口的另一个服务。

试验结束，在运行服务器的窗口按 `Ctrl+C`。此时再请求应连接失败。这一步还能帮助判断刚才响应的究竟是哪一个进程。

## 反过来从 Ubuntu 找 Windows

假设 Windows 上的开发工具提供了一个 HTTP 接口，端口为 `9000`。先在 **PowerShell** 确认这个工具已经启动。

```powershell
Get-NetTCPConnection -LocalPort 9000 -State Listen |
    Select-Object LocalAddress, LocalPort, OwningProcess
```

没有监听项时，先启动工具或确认端口。接下来根据网络模式选择地址。

### NAT 模式

常见的默认 NAT 模式下，Ubuntu 的 `127.0.0.1` 指向 Linux 自己。可在 **Ubuntu Bash** 从默认路由取出 Windows 宿主地址。

```bash
host_ip=$(ip route show default | awk 'NR == 1 {print $3}')
printf 'Windows: %s\n' "$host_ip"
if [ -n "$host_ip" ]; then
    curl --connect-timeout 3 --noproxy '*' -i "http://$host_ip:9000/"
fi
```

若 Windows 工具只监听 `127.0.0.1`，发往宿主网卡地址的请求通常无法到达它。优先考虑下面的镜像模式，或让工具只监听所需接口并限制入站来源。切勿为了本机调试直接关闭防火墙。HTTP 返回 `404` 也说明已经有服务器响应，此时应检查接口路径。

### 镜像模式

在支持该功能的 Windows 11 22H2 及以上系统和新版 WSL 中，可以在 Windows 用户目录的 `.wslconfig` 合并以下设置。先记录原值，已有 `[wsl2]` 段时只改对应键。

```ini
[wsl2]
networkingMode=mirrored
```

保存所有发行版的工作，在 **PowerShell** 执行 `wsl.exe --shutdown` 后重开 Ubuntu。在 **Ubuntu Bash** 访问 `curl -i --noproxy '*' http://127.0.0.1:9000/`。这里显式使用 IPv4，镜像模式下从 Linux 到 Windows 的回环访问不支持 `::1`。若 VPN 或其他工具出现兼容问题，恢复原值，再完整重启 WSL。

## 分开验证 DNS、代理和 HTTPS

访问本机不需要解析外部域名。若只有下载软件失败，可以把下面的域名换成报错中的软件源主机，在 **Ubuntu Bash** 逐层检查。

```bash
getent ahostsv4 archive.ubuntu.com
env | cut -d= -f1 | grep -iE '^(http|https|all|no)_proxy$|^WSL_PAC_URL$'
curl -I --connect-timeout 5 https://archive.ubuntu.com/ubuntu/
```

第一条应返回地址。第二条只显示变量名，避免把代理密码复制到诊断记录。第三条若收到了 HTTP 响应头，说明请求已经到达某个 HTTP 服务，仍要看状态码和响应来源。

| 结果 | 下一步 |
| --- | --- |
| `Could not resolve host` | 在 PowerShell 对同一域名执行 `Resolve-DnsName archive.ubuntu.com`，确认问题是否只在 Linux |
| `Could not resolve proxy` | 检查配置的代理主机名、VPN 和域名解析 |
| `407 Proxy Authentication Required` | 确认应用采用了组织要求的代理认证方式 |
| 证书不受信任 | 检查时间及组织颁发的根证书，保留 TLS 验证 |

Windows 11 22H2 及以上配合新版 WSL，可按需要在 `.wslconfig` 的同一个 `[wsl2]` 段中检查下面两项。每次只改一个值，执行 `wsl.exe --shutdown` 后复测。

```ini
[wsl2]
dnsTunneling=true
autoProxy=true
```

DNS 隧道需要允许 WSL 生成 `/etc/resolv.conf`。如果以前在 `/etc/wsl.conf` 中设置过 `generateResolvConf=false` 并手写了 DNS，先保存原配置，确认是否需要恢复自动管理。自动代理读取 Windows 的 HTTP 代理信息，使用 PAC 脚本时还要确认具体客户端能否处理它。

若已确认有一个可达的 HTTP 代理，例如镜像模式下 Windows 在 `127.0.0.1:7890` 上提供服务，可以只给一次请求指定代理来验证。

```bash
curl -I --connect-timeout 5 --proxy http://127.0.0.1:7890 https://archive.ubuntu.com/ubuntu/
```

端口和协议以自己的工具为准。显式代理请求成功后，再检查出错应用自身的代理配置。更多适用条件见微软的 [WSL 网络说明](https://learn.microsoft.com/en-us/windows/wsl/networking)和 [VPN、DNS 与代理排查](https://learn.microsoft.com/en-us/windows/wsl/troubleshooting)。
