---
title: "Linux：配置网络连接与主机名"
image: "./images/configuration-cover.webp"
published: 2026-12-01
description: "识别网络管理组件，再配置连接、主机名和本机名字映射。"
tags: ["Linux"]
category: "Linux"
slug: "linux/configuration"
series: "Linux 网络、服务与软件"
seriesOrder: 4
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E7%BD%91%E7%BB%9C%E9%85%8D%E7%BD%AE%E5%92%8C%E7%B3%BB%E7%BB%9F%E9%85%8D%E7%BD%AE/"
---

`ip address` 能看见地址，不代表你已经知道重启后由谁配置它。持久网络配置需要先找到管理当前接口的组件，再修改它负责的配置。

下面涉及连接修改的部分用于有本地控制台和管理权限的独立练习网络。地址、接口、网关都要来自实际网络规划；示例的 `192.0.2.0/24` 是文档网段，不是可直接套在任意机器上的配置。

## 先观察管理者，不猜配置文件名

```bash
ip -br address
ip route
command -v nmcli networkctl
```

在使用 systemd 的环境中，还可分别查询：

```bash
systemctl is-active NetworkManager.service
systemctl is-active systemd-networkd.service
```

软件已经安装、服务正在运行、某个接口正被它管理，是三个不同条件。可以再用 `nmcli device status` 或 `networkctl status 接口名` 核对接口归属；查询不可用时，回到实际系统的网络配置说明。

不能把 `/etc/sysconfig/network-scripts/ifcfg-ens33` 当作通用入口，也不应让不同管理器同时为同一接口提供互相覆盖的配置。

## 运行时修改与持久连接

`ip address add`、`ip route add` 等命令可以直接改变当前内核网络状态，但通常不会自动更新持久配置，之后也可能被管理器重新应用的配置覆盖。

NetworkManager 使用连接配置描述地址、路由和 DNS 等。先列出已有配置：

```bash
nmcli device status
nmcli connection show
```

设备名与连接名可以不同。以实际连接配置为对象修改，而不是从接口名猜配置名。

## NetworkManager 的静态地址示例

假定独立练习网中的连接名为 `lab-wired`，确认它对应目标设备，规划地址为 `192.0.2.10/24`、网关为 `192.0.2.1`、DNS 服务器为 `192.0.2.53`：

```bash
sudo nmcli connection modify 'lab-wired' \
    ipv4.method manual \
    ipv4.addresses '192.0.2.10/24' \
    ipv4.gateway '192.0.2.1' \
    ipv4.dns '192.0.2.53'
nmcli connection show 'lab-wired'
sudo nmcli connection up 'lab-wired'
```

`modify` 修改保存的 profile，`up` 请求激活并应用连接；应用可能暂时断开连接，因此不能在唯一的远程连接中把改地址当作无感操作。

确认结果：

```bash
ip -br address
ip route
nmcli device show
```

需要回到 DHCP 时，修改 `ipv4.method auto`，同时清除之前手工保存的地址、网关和 DNS，再重新应用；具体是否采用自动 DNS 还取决于 `ignore-auto-dns` 等配置。IPv6 是另一组设置，不会因为只修改 IPv4 就自动按相同方式处理。

## systemd-networkd 使用另一套配置

在明确由 networkd 管理的独立环境中，`.network` 文件可以这样描述一张接口。假定实际接口名为 `enp1s0`：

```ini
[Match]
Name=enp1s0

[Network]
Address=192.0.2.10/24
Gateway=192.0.2.1
DNS=192.0.2.53
```

文件通常由管理员放到 `/etc/systemd/network/`，也可能由上层配置工具生成；应编辑实际拥有配置的那一层。networkd 中的 `DNS=` 需要相应解析组件消费，不能因此假定任何系统都会立即更新 `/etc/resolv.conf`。

应用方式及 `networkctl reload`、`networkctl reconfigure` 支持以本机 systemd 版本为准。NetworkManager 与 networkd 的示例是不同环境分支，不是在同一接口上连续执行的两步。

## 主机名与 hosts 映射

在具备相应 systemd 组件的环境中，可查询与设置主机名：

```bash
hostnamectl status
sudo hostnamectl set-hostname lab-node
```

管理员也可以按实际需求维护 `/etc/hosts`，例如：

```text
192.0.2.10 lab-node
```

这个映射只影响使用该本机配置的解析流程，不会自动向全网发布 DNS 记录。用 `getent hosts lab-node` 核对名称服务最终结果；主机名变更也不意味着每个正在运行的应用都立即重读名字。

参考：[nmcli](https://www.networkmanager.dev/docs/api/latest/nmcli.html)、[systemd.network](https://www.freedesktop.org/software/systemd/man/latest/systemd.network.html)、[hostnamectl](https://www.freedesktop.org/software/systemd/man/latest/hostnamectl.html)。
