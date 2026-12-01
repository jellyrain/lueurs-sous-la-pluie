---
title: "Linux：读懂文件与目录权限"
image: "./images/permissions-cover.webp"
published: 2026-12-01
description: "结合实际读写与进入目录的动作理解权限位、所有权和 umask。"
tags: ["Linux"]
category: "Linux"
slug: "linux/permissions"
series: "Linux 账户与系统管理"
seriesOrder: 2
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E5%91%BD%E4%BB%A4/"
---

能读取一个文件，却不能删除它；文件看起来可写，服务仍报告拒绝访问。这些现象需要把文件自身、所在目录和其他访问控制分别检查。

## 从一行属性开始

```bash
mkdir -p "$HOME/linux-lab/permissions"
cd "$HOME/linux-lab/permissions"
printf 'private note\n' > note.txt
chmod 640 note.txt
ls -l note.txt
```

常见结果类似：

```text
-rw-r----- 1 alice alice 13 Dec  1 10:00 note.txt
```

第一个字符表示文件类型：`-` 是普通文件、`d` 是目录、`l` 是符号链接。随后九位依次是所有者、所属组、其他人的权限。所有者、组名、时间格式以及额外的 ACL 或安全标记以本机结果为准。

## rwx 对文件和目录的含义不同

| 权限 | 普通文件 | 目录 |
| --- | --- | --- |
| r | 读取内容 | 列举目录项名称 |
| w | 修改内容 | 创建、删除、改名目录项，通常还需要 x |
| x | 请求执行，仍取决于格式与其他约束 | 搜索目录，即通过名称访问内部对象 |

访问 `/home/alice/notes/note.txt` 时，每一级父目录都涉及搜索权限。目录有 r 没有 x，可能看得到名字，却无法取得文件属性或进入子目录。

删除文件主要改变父目录的目录项，所以文件自身没有 w 也可能被删除；父目录权限、sticky bit、ACL、挂载选项等仍会影响结果。不能只检查最终文件的一组权限位。

## 用符号或数字修改权限

```bash
chmod u=rw,g=r,o= note.txt
chmod g-w note.txt
chmod 640 note.txt
```

数字位中，r 为 4、w 为 2、x 为 1，三项相加得到一组权限。`640` 是所有者读写、组只读、其他人无权限。

| 模式 | 常见用途 |
| --- | --- |
| `600` | 仅所有者读写的普通文件 |
| `644` | 所有者读写、其他人可读的普通文件 |
| `700` | 仅所有者能完整访问的目录 |
| `755` | 所有者可管理、其他人可读取和进入的目录 |

这些是理解示例，不是给所有文件统一套用的规则。尤其不要把整棵目录递归改为 `777`；它既扩大写权限，也掩盖真正的身份或目录问题。GNU `chmod` 的大写 `X` 可以只给目录或已可执行对象增加执行位，适合在理解范围后处理混合树。

## 所有权与组

```bash
id -un
id -gn
ls -ld . note.txt
```

管理员可以用 `chown 用户:组 文件` 调整所有者和组；普通用户能否用 `chgrp` 改组取决于文件归属和组成员资格。`-R` 会递归影响后代对象，使用前应列出目标并理解链接跟随规则。

## umask 影响新建权限

在 Bash 的子环境中练习，退出后不改变当前 Shell 的 umask：

```bash
(
    umask 027
    touch private.txt
    mkdir private-dir
    ls -ld private.txt private-dir
)
```

在没有默认 ACL 等额外因素时，新普通文件通常由 `666` 去掉掩码位，得到 `640`；目录通常由 `777` 去掉掩码位，得到 `750`。这是**按位屏蔽**，不是一般意义上的十进制减法，也不会回头修改已存在文件。

## 权限位不是最后一层

还可能存在 ACL、SELinux、AppArmor、只读挂载及服务的隔离配置。`chmod` 成功不保证这些机制允许访问。排查时先确认进程身份、完整路径的目录权限、实际挂载状态，再查看启用组件的拒绝日志，详见[访问控制与防火墙](/lueurs-sous-la-pluie/posts/linux/firewall/)。

参考：[GNU 文件权限](https://www.gnu.org/software/coreutils/manual/html_node/File-permissions.html)、[path_resolution](https://man7.org/linux/man-pages/man7/path_resolution.7.html)、[umask](https://man7.org/linux/man-pages/man2/umask.2.html)。
