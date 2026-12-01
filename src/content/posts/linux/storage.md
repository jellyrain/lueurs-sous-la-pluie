---
title: "Linux：检查磁盘空间与挂载关系"
image: "./images/storage-cover.webp"
published: 2026-12-01
description: "联系 df、du、lsblk 和 findmnt 的结果，区分设备、文件系统与目录。"
tags: ["Linux"]
category: "Linux"
slug: "linux/storage"
series: "Linux 账户与系统管理"
seriesOrder: 4
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E5%91%BD%E4%BB%A4/"
---

目录里的文件加起来只有几百兆，`df` 却说磁盘快满了；新接入的设备已经出现，却没有在目标目录中看到内容。这需要把设备、文件系统和挂载点分开观察。

本篇的系统查询命令面向安装了常见 GNU 工具及 util-linux 的 Linux 环境。示例设备名只用于解释输出，实际操作前以本机查询结果为准。

## 先看文件系统整体空间

```bash
df -h .
df -i .
```

第一条查看当前路径所属文件系统的容量，第二条查看 inode 使用情况。可能还有容量，却因为 inode 等资源耗尽而不能新建文件。

`df` 的结果针对整个文件系统，不是当前目录自身的大小；挂载关系不同，查询同一个目录树中的两个位置可能得到不同文件系统。

## 再看目录树中的占用

```bash
du -sh "$HOME/linux-lab"
du -h --max-depth=1 "$HOME/linux-lab"
```

`-s` 汇总，GNU `--max-depth=1` 限制展示深度。权限不足的目录无法完整遍历；目录中还可能存在其他挂载点，需要时使用 `du -x` 将统计限制在同一文件系统中。

| 工具或指标 | 主要回答的问题 |
| --- | --- |
| `df` | 文件系统整体使用和可用空间是多少？ |
| `du` | 遍历得到的文件与目录实际占用了多少空间？ |
| `ls -l` 的大小 | 文件逻辑内容长度是多少？ |

这些数值不保证相等。稀疏文件、硬链接、文件系统元数据和保留空间都会影响比较。已删除但仍被进程打开的文件可以继续占用空间，却不再出现在目录遍历结果中；处理前先定位占用进程，不要从差值直接推断文件系统损坏。

可在自己的练习目录观察一个稀疏文件：

```bash
mkdir -p "$HOME/linux-lab/storage"
cd "$HOME/linux-lab/storage"
truncate -s 16M sparse.img
ls -lh sparse.img
du -h sparse.img
```

在支持稀疏文件的文件系统上，逻辑长度可以是 16 MiB，而实际分配量很小；具体占用以文件系统结果为准。

## 将块设备与挂载点联系起来

```bash
lsblk -f
findmnt --target "$HOME"
```

`lsblk -f` 展示设备、文件系统类型、UUID 和挂载信息等。`findmnt --target` 回答一个路径落在哪个挂载文件系统中。Linux 的文件树从 `/` 展开，但其中可以拼接多个本地、网络或内存文件系统，并不意味着只有一个磁盘。

需要只读查询分区表时，管理员可使用 `sudo fdisk -l`。容器中可见的设备和实际挂载关系可能受限，查询到的列表不能直接等同于宿主机完整磁盘清单。

## 用绑定挂载理解“另一个入口”

下面是有挂载权限的 Linux 练习环境中的演示，不修改真实磁盘分区：

```bash
mkdir -p "$HOME/linux-lab/storage/data" "$HOME/linux-lab/storage/view"
cd "$HOME/linux-lab/storage"
printf 'same content\n' > data/note.txt
sudo mount --bind "$PWD/data" "$PWD/view"
cat view/note.txt
findmnt --target "$PWD/view"
sudo umount "$PWD/view"
```

挂载期间，`view` 是原目录内容的另一个入口，修改其中的文件会影响同一内容，它不是一份备份。挂载也不会凭空增加磁盘空间。

挂载会遮住挂载点原先已有的内容；卸载后，这些原内容重新可见。卸载提示忙碌时，先检查进程的工作目录和打开文件，确认自己没有停留在挂载点中。

## 临时挂载与持久配置

普通 `mount` 修改当前挂载状态，不等于建立重启后仍生效的配置。持久挂载可能由 `/etc/fstab` 或其他管理机制负责。配置时需核对设备标识、文件系统类型、挂载选项和启动依赖；UUID 比随插拔变化的 `/dev/sdX` 更适合表达某个特定文件系统。

如果目标是光盘镜像，通常按只读 loop 挂载处理；如果是网络共享，则还涉及协议工具与凭据。文件系统类型取决于实际支持的驱动，不能把旧系统中的类型名称当作所有 Linux 环境的通用配置。

参考：[GNU du](https://www.gnu.org/software/coreutils/manual/html_node/du-invocation.html)、[GNU df](https://www.gnu.org/software/coreutils/manual/html_node/df-invocation.html)、[mount](https://man7.org/linux/man-pages/man8/mount.8.html)、[findmnt](https://man7.org/linux/man-pages/man8/findmnt.8.html)。
