---
title: "Linux：管理用户、组与 sudo 权限"
image: "./images/users-cover.webp"
published: 2026-12-01
description: "查询账户与组，区分附加组和主要组，用明确的权限完成管理操作。"
tags: ["Linux"]
category: "Linux"
slug: "linux/users"
series: "Linux 账户与系统管理"
seriesOrder: 1
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E5%91%BD%E4%BB%A4/"
---

文件属于谁、一个进程能够做什么，往往要先看它使用的账户和组。本篇先查询当前身份，再用明确的练习账户说明管理动作；命令名称按常见 Linux 用户管理工具讲解，默认组名和账户策略不绑定发行版。

## 先查询当前身份

```bash
id
id -un
id -Gn
who
```

`id` 显示用户 ID、主要组和附加组；`who` 查看登录记录，不等于列出全部账户。

```bash
getent passwd "$(id -un)"
getent group "$(id -gn)"
```

`getent` 通过本机名称服务配置查询，账户不一定只来自 `/etc/passwd`，也可能来自目录服务。`/etc/passwd` 常见字段包括用户名、UID、GID、说明、主目录和登录 Shell；密码散列通常不放在这个公开可读文件中。

## 创建练习用户与组

下面需要有相应 sudo 权限，假定 `labedit` 组、`labreader` 用户尚未存在，并且已确认 `/bin/bash` 是本机可用的登录 Shell。不同工具的自动建组、默认主目录和密码策略可能不同，关键选项显式给出：

```bash
sudo groupadd labedit
sudo useradd -m -s /bin/bash labreader
sudo passwd labreader
sudo usermod -aG labedit labreader
id labreader
```

`-m` 创建主目录，`passwd` 交互设置密码。`usermod -aG` 把用户追加到附加组；单独使用 `-G` 会设置整份附加组列表，可能移除原有成员资格。`-g` 修改的是主要组，两者不能互换。

数据库中的组成员已更新，不代表已经运行的会话立刻获得新组。重新登录后，在新会话运行 `id` 核对实际凭据。

## 切换身份与运行单条管理命令

```bash
su - labreader
```

`su -` 请求以目标账户的登录环境启动 Shell。普通 `su labreader` 的环境保留行为不同，具体还会受 PAM 和本机策略影响，不能解释成“只获得执行权限、不改变任何环境”。

完成查看后，用 `exit` 回到原会话。`sudo` 则按策略允许你以另一个身份运行命令：

```bash
sudo -l
sudo -u labreader id
```

第一条列出当前用户可运行的 sudo 操作，第二条请求以 `labreader` 身份运行 `id`。`sudo` 不等于给普通账户永久附加一个 root 属性；每次请求都由策略决定。

## 修改 sudo 策略时使用语法检查

不要依赖某个发行版一定存在 `sudo` 或 `wheel` 组，也不要按“配置文件第 91 行”定位规则。需要设置管理员规则时，用 `visudo` 编辑；它会进行必要的语法检查：

```bash
sudo visudo
```

例如下面规则的含义是：允许 `labadmin` 在任意主机、以任意用户和组运行任意命令，通常仍须按策略认证。这是一条完整管理权限规则，不是普通只读权限：

```text
labadmin ALL=(ALL:ALL) ALL
```

实际配置应与账户职责对应。`NOPASSWD: ALL` 会进一步改变认证要求，不作为解决“每次输入密码麻烦”的默认步骤。若使用 `/etc/sudoers.d`，先确认主配置启用了该目录，并通过 `visudo -f 文件` 编辑，再检查整体策略。

## 改名和删除也有范围

| 命令 | 作用与边界 |
| --- | --- |
| `groupmod -n 新名 旧名` | 修改组名，组 ID 与现有文件归属应另行核对 |
| `userdel 用户名` | 删除本地账户记录，通常不删除主目录 |
| `userdel -r 用户名` | 还请求删除主目录和邮件文件等，不代表清除该用户在所有磁盘上的文件 |
| `groupdel 组名` | 删除组记录，需先处理主要组等依赖 |

练习账户不再使用时，先结束它的会话并确认文件去向，再删除。文件保存的所有者身份基于数字 UID/GID，删除账户不会自动把散落文件交给新所有者。

参考：[useradd](https://man7.org/linux/man-pages/man8/useradd.8.html)、[usermod](https://man7.org/linux/man-pages/man8/usermod.8.html)、[sudoers 官方手册](https://www.sudo.ws/docs/man/sudoers.man/)。
