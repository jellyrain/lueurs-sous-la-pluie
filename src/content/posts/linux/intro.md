---
title: "Linux：认识终端、命令与工作环境"
image: "./images/intro-cover.webp"
published: 2026-12-01
description: "分清内核、发行版、终端和 Shell，识别当前环境并查找命令帮助。"
tags: ["Linux"]
category: "Linux"
slug: "linux/intro"
series: "Linux 日常操作"
seriesOrder: 1
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E6%A6%82%E8%BF%B0/"
---

打开终端后，看到一个等待输入的提示符，却不知道该从哪里开始：终端是 Linux 吗？`cd` 为什么没有对应的程序文件？换一台机器后，命令为什么又不一样？先把这几层分开，才能判断教程中的操作是否适用于自己的环境。

## 分清内核、发行版、终端和 Shell

| 名称 | 负责什么 | 例子 |
| --- | --- | --- |
| Linux 内核 | 管理进程、内存、设备和文件系统等资源 | `uname` 查询的内核信息 |
| 发行版 | 将内核、用户空间工具、软件仓库和默认配置组合起来 | Debian、Fedora 等 |
| 终端 | 提供字符输入输出界面 | 桌面终端、远程登录后的终端 |
| Shell | 解析命令，执行内建命令或启动程序 | Bash、dash、zsh |

GNU/Linux 是一种常见的系统组合，但同样使用 Linux 内核的环境也可能采用 BusyBox 等其他工具。图形桌面与命令行可以共存，系统是否收费、支持服务是否收费，也不能只由“Linux”这个名称判断。

## 先观察当前环境

这些命令只读取信息：

```bash
uname -s
uname -r
cat /etc/os-release
printf '%s\n' "$SHELL"
```

`uname -s` 在 Linux 系统中通常输出 `Linux`；`/etc/os-release` 描述当前用户空间系统的标识。容器中看到的内核与主机共享，发行版信息则可能来自容器自身，两者不要混为一谈。

`$SHELL` 通常记录登录 Shell 的路径，**不保证就是当前正在执行命令的解释器**。运行 `bash` 后，即使进入了 Bash，继承来的 `$SHELL` 也未必改变。Bash 系列示例明确用 `bash script.sh` 执行，不根据这个变量猜测解释器。

## 看清一条命令由什么组成

```bash
ls -l /etc
```

这里 `ls` 是命令名，`-l` 是选项，`/etc` 是参数。空格分隔各部分；文件名本身含空格时，用引号保留边界：

```bash
mkdir -p "$HOME/linux-lab"
cd "$HOME/linux-lab"
mkdir 'reading notes'
ls -ld 'reading notes'
```

提示符中的 `$` 或 `#` 一般不属于要输入的命令。本系列把命令放在代码块中，需要管理权限的步骤会显式写 `sudo`。

## 找到命令，并阅读它的帮助

以下两条使用 Bash 内建的 `type`：

```bash
type cd
type ls
```

`cd` 通常是 Shell 内建命令，因为它需要改变当前 Shell 的工作目录。`ls` 通常是外部程序，也可能先匹配到别名或函数。`ll` 常见于个人配置，但不是必须存在的标准命令；教程使用 `ls -l` 表达同样的查看需求。

在 Bash 中，内建命令可以用 `help` 查询：

```bash
help cd
```

安装了手册后，可以查询外部命令和配置文件的手册：

```bash
man ls
man 5 passwd
```

手册编号区分主题。`passwd(1)` 是修改密码的命令，`passwd(5)` 描述账户文件的格式。进入手册后，常可用 `/关键词` 搜索、`n` 找下一个结果、`q` 退出。GNU 工具通常还提供 `--help`，但不能认为所有命令都接受这个选项。

## 熟悉终端中的几种动作

| 按键 | 常见作用 |
| --- | --- |
| Tab | 补全命令和路径，具体行为取决于 Shell 配置 |
| 上下方向键 | 在交互历史中寻找命令 |
| Ctrl+C | 向前台进程组发送中断请求，程序如何响应由它决定 |
| Ctrl+L | 在常见终端或行编辑配置中清屏并重绘 |
| Ctrl+D | 空输入时表示输入结束；在交互 Shell 中可能退出 |

`Ctrl+Q` 常用于恢复被软件流控暂停的终端输出，不能笼统解释为“退出程序”。

在启用了命令历史的交互 Bash 中，可以查看最近五条历史条目：

```bash
history 5
```

历史记录受当前 Shell 的选项与保存设置影响，不是系统中所有用户、所有终端命令的完整审计日志。重复使用某条命令前，仍要核对它的路径和参数。

后续日常操作主要使用常见 GNU 工具。遇到 Bash、GNU 扩展或 systemd 等具体组件时，会在相应章节说明前提；命令不可用时，先识别工具和环境，再查看[软件包管理](/lueurs-sous-la-pluie/posts/linux/packages/)。

参考：[os-release](https://www.freedesktop.org/software/systemd/man/latest/os-release.html)、[Bash 的命令查找与执行](https://www.gnu.org/software/bash/manual/html_node/Command-Search-and-Execution.html)、[Bash 历史命令](https://www.gnu.org/software/bash/manual/html_node/Bash-History-Builtins.html)。
