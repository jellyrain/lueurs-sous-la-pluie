---
title: WSL：安装并初始化 Ubuntu
image: ./images/install-cover.webp
published: 2026-12-29
description: 在 Windows 11 安装 Ubuntu 24.04 LTS，建立普通账户，检查 WSL 2、软件源和 sudo 权限。
tags: [WSL, Windows, Ubuntu]
category: WSL
slug: wsl/install
series: WSL 安装、开发与维护
seriesOrder: 2
showLicense: false
---

安装结束后，Windows 里已经能找到 Ubuntu，第一次打开却停在要求输入用户名的地方。这一步在创建 Linux 账户。完成后还要确认进的是哪套 Ubuntu、能否提权，以及软件源是否可用。

[按问题查阅 WSL 系列](../../../wsl/)

本篇在 Windows 11 上安装 **Ubuntu 24.04 LTS**，使用默认磁盘位置。想把系统放到 D 盘，在执行安装命令前改走[指定安装位置](../location/)的步骤，两种安装方式选一种。

## 先看电脑上已经有什么

在 **PowerShell** 中运行下面两条命令。打开任务管理器的“性能 → CPU”，同时确认“虚拟化”已启用。若 Windows 自身运行在虚拟机里，还要由外层平台提供嵌套虚拟化。

```powershell
wsl.exe --status
wsl.exe --list --verbose
```

| 看到的结果 | 下一步 |
| --- | --- |
| 提示未安装适用于 Linux 的 Windows 子系统 | 走下面的首次安装流程 |
| WSL 已可用，但没有目标发行版 | 直接查询在线列表并安装指定发行版 |
| 列表已有 `Ubuntu-24.04` | 跳过安装，直接启动并检查账户 |
| 列表只有 `Ubuntu` | 先用 `wsl.exe -d Ubuntu --exec cat /etc/os-release` 查版本，合适就沿用这个名字 |

`Ubuntu` 与 `Ubuntu-24.04` 是两个注册名。直接运行 `wsl.exe --install` 采用默认发行版，默认版本可能随时间变化。下面把平台和发行版分开装，便于指定版本。

## 首次安装 WSL 平台

用日常登录的 Windows 账户**以管理员身份打开 PowerShell**，执行下面的命令。`--no-distribution` 让这一步只准备平台。

```powershell
wsl.exe --install --no-distribution
```

按提示重启 Windows。回到自己的账户，打开普通 **PowerShell** 检查组件并列出可安装的系统。

```powershell
wsl.exe --version
wsl.exe --list --online
```

在线列表中找到类似下面的行。复制左侧的 `NAME` 即可，右侧是便于阅读的说明。

```text
NAME            FRIENDLY NAME
Ubuntu-24.04    Ubuntu 24.04 LTS
```

如果已有 WSL 但无法识别新选项，先执行 `wsl.exe --update`，再查 `wsl.exe --help`。对于受组织管理的设备，更新渠道和可选功能可能由管理员统一配置。

## 安装发行版并建立普通账户

在 **PowerShell** 中执行安装。第一条为以后新装的发行版选择 WSL 2，不会转换已有实例。

```powershell
wsl.exe --set-default-version 2
wsl.exe --install -d Ubuntu-24.04
```

下载和解包需要一些时间。若下载一直停在 0%，结束这次尝试后先用 `wsl.exe -l -v` 确认尚未注册，再尝试微软提供的另一下载渠道。

```powershell
wsl.exe --install --web-download -d Ubuntu-24.04
```

安装完成后若没有自动进入首次设置，用 `wsl.exe -d Ubuntu-24.04` 启动。按提示依次输入用户名、密码和确认密码。用户名可以选 `lin` 这样的小写名称。这个密码供 Ubuntu 内的 `sudo` 等操作使用，和 Windows PIN 分开管理。输入密码时屏幕不会显示星号，输完按回车即可。

## 验证账户、权限和软件源

看到 Linux 提示符后，在 **Ubuntu Bash** 中运行以下命令。

```bash
cd ~
whoami
pwd
grep '^VERSION_ID=' /etc/os-release
sudo -v
sudo whoami
```

忽略首次使用 `sudo` 的提示，示例结果如下。

```text
lin
/home/lin
VERSION_ID="24.04"
root
```

最后一行是以管理员身份执行的那一次 `whoami` 的结果。再单独执行 `whoami` 仍应得到 `lin`。接下来刷新软件包索引，安装后续示例用到的程序。

```bash
sudo apt update
sudo apt install curl python3
python3 --version
curl --version
```

看完 `apt update` 末尾的警告再继续。若出现 `Temporary failure resolving`，先[检查 DNS 与代理](../network/)。更新索引只会刷新可安装包的清单，得到可升级数量后，可另行执行 `sudo apt upgrade` 并审阅改动。

在 **Ubuntu Bash** 输入 `exit`，回到 **PowerShell** 执行 `wsl.exe -l -v`。确认目标行最后一列为 `2`。`Running` 和 `Stopped` 都可能出现，状态取决于还有没有活动进程以及检查时机。

安装选项可查[微软安装指南](https://learn.microsoft.com/en-us/windows/wsl/install)和 [Ubuntu 的 WSL 安装说明](https://ubuntu.com/wsl/docs/latest/howto/install-ubuntu-wsl2/)。
