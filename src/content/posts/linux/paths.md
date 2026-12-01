---
title: "Linux：沿着路径找到文件"
image: "./images/paths-cover.webp"
published: 2026-12-01
description: "用绝对路径、相对路径和目录职责定位文件，区分逻辑路径与物理路径。"
tags: ["Linux"]
category: "Linux"
slug: "linux/paths"
series: "Linux 日常操作"
seriesOrder: 2
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E6%96%87%E4%BB%B6%E4%B8%8E%E7%9B%AE%E5%BD%95%E7%BB%93%E6%9E%84/"
---

拿到一个文件名，还不足以定位文件：它可能在当前目录，也可能位于另一个用户的主目录。本篇从一个自己的练习目录出发，理解路径与常见系统目录的职责。

## 建立可以反复使用的目录

```bash
mkdir -p "$HOME/linux-lab/project/notes"
cd "$HOME/linux-lab/project"
pwd
```

假设主目录是 `/home/alice`，最后会输出：

```text
/home/alice/linux-lab/project
```

主目录位置由账户配置决定，不一定总是 `/home/用户名`。`$HOME` 表示当前环境中的主目录；`/root` 常用作 root 账户的主目录，和整个文件树的根目录 `/` 是两个概念。

## 绝对路径从根开始，相对路径从当前位置开始

| 写法 | 从哪里解释 |
| --- | --- |
| `/etc/hosts` | 从根目录 `/` 开始 |
| `notes/todo.txt` | 从当前工作目录开始 |
| `./notes` | 当前目录中的 `notes` |
| `../archive` | 先到父目录，再找 `archive` |

继续操作：

```bash
cd notes
pwd
cd ..
pwd
cd -
```

`cd ..` 返回父目录；`cd -` 切回上一次工作目录，并通常打印切换结果。直接运行 `cd` 则回到主目录。

Bash 会展开未引用的 `~`，但不会把单引号里的 `~` 当成主目录：

```bash
printf '%s\n' ~
printf '%s\n' '~'
```

编写脚本时，`"$HOME/路径"` 往往更容易表达“主目录下面的一段完整路径”。

## 理解目录职责，不把布局当作固定物理结构

| 目录 | 常见职责 |
| --- | --- |
| `/etc` | 主机配置文件 |
| `/usr` | 已安装的用户空间程序、库和共享数据等 |
| `/usr/local` | 本地管理员安装、与发行版管理内容分开的程序等 |
| `/var` | 经常变化的数据，例如日志、缓存与服务状态数据 |
| `/tmp` | 临时文件；不能依赖其中内容长期保留 |
| `/run` | 本次启动期间的运行时数据 |
| `/dev` | 设备节点等接口 |
| `/proc`、`/sys` | 内核向用户空间提供的信息与控制接口 |
| `/boot` | 启动所需文件，具体布局依安装方式而异 |
| `/mnt`、`/media` | 常见挂载位置，桌面系统也可能使用其他路径 |

`/tmp` 可以位于磁盘文件系统，也可以挂载为 tmpfs，不能直接解释成“放在内存中”。`/usr` 也不是任何第三方应用都必须使用的唯一安装位置。

现代系统中的 `/bin`、`/sbin`、`/lib` 可能是指向 `/usr` 下对应目录的符号链接。查看实际环境：

```bash
ls -ld /bin /sbin /lib
```

目录的逻辑职责与它是否是符号链接，是两个不同的问题。

## 为什么 pwd 会有两个合理的结果

在自己的练习目录中创建一个链接：

```bash
cd "$HOME/linux-lab/project"
ln -s notes notes-link
cd notes-link
pwd -L
pwd -P
```

逻辑路径可能以 `notes-link` 结尾，物理路径则以 `notes` 结尾。`pwd -L` 保留走进来的逻辑路径；`pwd -P` 解析路径中的符号链接。已有 `notes-link` 时，不必重复创建。

符号链接保存的是目标路径。相对目标从**链接所在目录**解释，而不是从使用者当时的工作目录解释。创建和整理链接的完整示例见[文件操作](/lueurs-sous-la-pluie/posts/linux/files/)。

最后要区分“目录树”和“磁盘”：一个目录下可以挂载另一个文件系统；同一个文件系统也可以通过不同挂载关系出现。路径能访问某个位置，并不说明这个位置属于哪块磁盘，继续查看[存储与挂载](/lueurs-sous-la-pluie/posts/linux/storage/)。

参考：[systemd 文件系统层级](https://www.freedesktop.org/software/systemd/man/latest/file-hierarchy.html)、[GNU pwd](https://www.gnu.org/software/coreutils/manual/html_node/pwd-invocation.html)。
