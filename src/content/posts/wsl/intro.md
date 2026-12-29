---
title: WSL：认识 Windows 上的 Linux 子系统
image: ./images/intro-cover.webp
published: 2026-12-29
description: 从 PowerShell 调用 Ubuntu，读懂 WSL 版本、发行版名称和 Linux 内核版本，判断一条命令在哪里运行。
tags: [WSL, Windows, Linux]
category: WSL
slug: wsl/intro
series: WSL 安装、开发与维护
seriesOrder: 1
showLicense: false
---

同一台电脑上，在一个标签页输入 `ls` 能列出 `C:\Users` 下的文件，换一个标签页又看到了 `/home`。两个窗口都能运行 Git，配置和提交身份却可能不同。要弄清这些差异，可以从一条命令的去向看起。

[按问题查阅 WSL 系列](../../../wsl/)

## 一条命令经过了哪些程序

假设 Windows 11 上已经安装了 Ubuntu 24.04 LTS。打开 Windows Terminal 的 **PowerShell** 标签页，执行下面两行。如果还没有发行版，先读[安装与初始化](../install/)，准备装到 D 盘则先看[指定安装位置](../location/)。

```powershell
Get-Location
wsl.exe -d Ubuntu-24.04 --exec pwd
```

假如 PowerShell 当前位于 `C:\Users\Lin`，并且 WSL 按默认方式挂载了 C 盘，第二条会输出下面的路径。

```text
/mnt/c/Users/Lin
```

`pwd` 在 Linux 里运行，却看到了刚才那个 Windows 目录。WSL 在启动进程时把能转换的当前目录传了过去。命令结束，光标又回到 PowerShell。

| 名称 | 在这个例子中的工作 |
| --- | --- |
| Windows Terminal | 显示标签页、接收按键、绘制文字 |
| PowerShell | 解析输入，启动 Windows 程序 `wsl.exe` |
| WSL | 找到名为 `Ubuntu-24.04` 的发行版，按需启动运行环境 |
| Ubuntu | 提供 `pwd`、Bash、软件包、账户和目录 |
| Linux 内核 | 执行程序发出的系统调用，管理进程和文件等资源 |

`--exec` 直接运行后面的程序。想连续执行多条 Linux 命令，在 **PowerShell** 里省略它和后面的程序，就会进入该发行版的默认 Shell。

```powershell
wsl.exe -d Ubuntu-24.04
```

在 **Ubuntu Bash** 中换到自己的主目录，依次看位置、用户名和系统名称。

```bash
cd ~
pwd
whoami
uname -s
```

如果创建的用户叫 `lin`，会看到这样的结果。

```text
/home/lin
lin
Linux
```

`cd` 只改变当前 Shell 的工作目录。输入 `exit` 回到原来的 PowerShell，再运行 `Get-Location`，路径仍是 `C:\Users\Lin`。这也解释了为什么在另一个标签页执行过 `cd`，当前窗口仍然找不到项目。第一次使用 Linux，可以接着练习[工作目录和相对路径](../../linux/paths/)。

## 三种版本号分别回答什么问题

在 **PowerShell** 中检查 WSL 程序和已经注册的发行版。

```powershell
wsl.exe --version
wsl.exe --list --verbose
```

第一条会列出 WSL 软件包和内核等组件的版本。第二条按发行版列出运行状态，例如下面这台装了两个系统的电脑。

```text
  NAME             STATE           VERSION
* Ubuntu-24.04     Running         2
  Debian           Stopped         1
```

星号指向默认发行版。`VERSION` 一列里的 `2` 表示 Ubuntu 采用 WSL 2 架构。若某项功能要求 WSL 软件包达到特定版本，要查第一条命令的输出。要知道 Ubuntu 自己的版本，再从 **PowerShell** 读取发行版内的文件。

```powershell
wsl.exe -d Ubuntu-24.04 --exec grep '^VERSION_ID=' /etc/os-release
wsl.exe -d Ubuntu-24.04 --exec uname -r
```

前者在本例中为 `VERSION_ID="24.04"`，后者显示正在使用的内核版本。注册名称可以自定义，判断系统版本应以实际文件为准。

## 什么时候选 WSL 2

WSL 1 在 Windows 上转换 Linux 系统调用。WSL 2 使用由 Windows 管理的轻量虚拟机运行真正的 Linux 内核。多个 WSL 2 发行版可以共享内核，各自保留软件包、账户和根文件系统。在 Ubuntu 安装了 Git，不能据此推断 Debian 也装好了。

| 使用情形 | 选择和理由 |
| --- | --- |
| 在 Linux 里编译、测试，或者用 Docker Desktop 的 WSL 后端 | 选 WSL 2，把源码也放进 Linux 文件系统 |
| 同一批文件必须放在 Windows 盘，且频繁跨系统读写 | 先测一次典型构建，某些跨文件系统负载在 WSL 1 上更快 |
| 只想把 Windows Terminal 的默认标签改成 Ubuntu | 修改[终端配置](../terminal/)即可，无须转换架构 |

本系列以 **Windows 11、WSL 2 和 Ubuntu 24.04 LTS** 为例。文中的 `Ubuntu-24.04` 始终代表 `wsl.exe -l -v` 列出的名称，`lin` 代表你创建的 Linux 用户。有关系统调用和文件性能的差异，见微软的 [WSL 架构比较](https://learn.microsoft.com/en-us/windows/wsl/compare-versions)和[跨系统使用文件](https://learn.microsoft.com/en-us/windows/wsl/filesystems)。
