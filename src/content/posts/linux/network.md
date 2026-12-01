---
title: "Linux：排查地址、路由、解析与端口"
image: "./images/network-cover.webp"
published: 2026-12-01
description: "按连通路径检查网卡、路由、名字解析和监听端口，区分各层故障。"
tags: ["Linux"]
category: "Linux"
slug: "linux/network"
series: "Linux 网络、服务与软件"
seriesOrder: 1
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E7%BD%91%E7%BB%9C%E9%85%8D%E7%BD%AE%E5%92%8C%E7%B3%BB%E7%BB%9F%E9%85%8D%E7%BD%AE/"
---

访问服务失败时，可能是没有地址、没有路由、名字没有解析成功，也可能是程序只监听了本机地址。按层次检查，比把所有问题都归因于防火墙更有效。

本篇查询示例使用 Linux 的 iproute2、名称服务工具及可选的 curl。先用 `command -v ip ss getent` 确认可用工具；`ifconfig`、`netstat` 未安装，不代表网络本身有故障。

## 先看链路与地址

```bash
ip -br link
ip -br address
```

接口名来自实际系统，可能是 `eth0`、`enp1s0` 等，不能写死为 `ens33`。链路状态、接口是否启用、IPv4/IPv6 地址需要分别看；有地址也不等于存在到目标的可用路由。

本机最小连通性可以先检查回环地址：

```bash
ping -c 1 127.0.0.1
```

能 ping 通只说明相关 ICMP 路径可用，不证明某个 TCP 服务工作正常；反过来，ICMP 被过滤也不能证明所有网络通信都失败。

## 看实际会选择哪条路由

```bash
ip route
ip route get 192.0.2.10
```

`192.0.2.10` 是文档示例地址，不是要求访问的公共服务。第二条只询问内核如何为该目标选路，常会显示出口接口、网关和源地址；结果取决于本机配置。IPv6 路由可用 `ip -6 route` 查询。

默认路由、直连网段、策略路由都可能参与决定。检查某个实际目标时，用它真实解析出的地址进行查询，而不是仅看路由表里有没有一行 `default`。

## 把名字解析与网络传输分开

```bash
getent ahosts example.com
cat /etc/hosts
ls -l /etc/resolv.conf
```

`getent` 按本机名称服务配置查询，结果可能来自 hosts、DNS 或其他来源，不能把它当作纯 DNS 查询工具。`/etc/resolv.conf` 也可能是受管理的文件或链接。

使用 systemd-resolved 的环境可以进一步运行 `resolvectl status`、`resolvectl query example.com`；没有这个组件时，不能照搬该诊断方式。需要直接查询 DNS 服务器时，可使用已安装的 `dig` 等工具，区分服务器响应与整个系统最终采用的解析结果。

持久配置 DNS 应交给实际网络管理组件，见[网络连接配置](/lueurs-sous-la-pluie/posts/linux/configuration/)。

## 用一个本机 HTTP 服务观察监听地址

如果已安装 Python 3，在准备提供内容的个人练习目录中运行：

```bash
python3 -m http.server 8000 --bind 127.0.0.1
```

另一个终端查询：

```bash
ss -lntp 'sport = :8000'
curl -I http://127.0.0.1:8000/
```

预期看到服务监听在 `127.0.0.1:8000`，HTTP 返回成功响应。它只接受本机回环连接，另一台机器不能通过宿主机网卡地址访问这个监听 socket。完成后在服务终端用 Ctrl+C 结束。

| 地址 | 常见含义 |
| --- | --- |
| `127.0.0.1` | IPv4 回环，仅本机 |
| `0.0.0.0` | 绑定所有本地 IPv4 地址 |
| 某个具体网卡地址 | 只绑定该本地地址 |
| `[::]` | IPv6 通配监听，是否同时接受 IPv4 还取决于设置 |

`ss -lntp` 中，`-l` 查监听、`-n` 用数字显示、`-t` 查 TCP、`-p` 请求进程信息；其他账户的进程归属未必对当前用户可见。

## 按证据定位下一层

1. 没有期望地址：检查链路和地址配置。
2. 没有合适路由：检查目标网段、网关及实际选路。
3. 地址可访问但名字不行：检查名称服务链路。
4. 本机没有监听：检查程序启动状态和日志。
5. 有监听但远程不通：核对绑定地址、防火墙、上游网络与服务协议。

“连接被拒绝”“超时”“名字无法解析”提供的线索不同，但单个症状也不能唯一决定根因。保留具体命令与输出，再逐层收窄。

参考：[ip](https://man7.org/linux/man-pages/man8/ip.8.html)、[ss](https://man7.org/linux/man-pages/man8/ss.8.html)、[getent](https://man7.org/linux/man-pages/man1/getent.1.html)。
