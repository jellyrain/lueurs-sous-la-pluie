---
title: "Linux：理解软件包、仓库与依赖"
image: "./images/packages-cover.webp"
published: 2026-12-01
description: "认识软件包与仓库的关系，按 APT 或 DNF 环境查询、安装和移除工具。"
tags: ["Linux"]
category: "Linux"
slug: "linux/packages"
series: "Linux 网络、服务与软件"
seriesOrder: 3
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E5%8C%85%E7%AE%A1%E7%90%86%E5%99%A8/"
---

安装一个命令时，真正需要确认的是：软件包从哪里来、依赖由谁解决、安装后怎样查询和移除。发行版的仓库与工具不同，但这条操作链可以用同一套问题理解。

## 分清软件包、仓库与包管理器

| 名称 | 作用 |
| --- | --- |
| 软件包 | 保存程序、元数据和安装所需信息等 |
| 本地包数据库 | 记录已安装的包及其文件、版本等 |
| 软件仓库 | 提供可获取的软件包和索引元数据 |
| 高层包管理器 | 查询仓库，解决依赖并执行事务 |

RPM 与 DEB 是不同的包格式与工具体系，不能把 RPM 当成所有 Linux 系统统一使用的安装格式。`rpm`、`dpkg` 与 `dnf`、`apt` 所负责的层次也不完全相同。

## 先识别本机工具

```bash
cat /etc/os-release
command -v apt apt-get dpkg dnf rpm
```

出现某个程序不代表本机所有仓库都已经配置好。容器或精简系统还可能使用其他工具；以下只运行与本机实际管理体系对应的一组步骤，不需要为了跟教程同时安装两套管理器。

## APT 环境中的查询与安装

以下以常见包 `less` 为例，需要相应管理权限和可用仓库：

```bash
sudo apt update
apt show less
sudo apt install less
dpkg -L less
```

`update` 更新索引，不直接升级所有已安装包。`install` 请求安装目标并解决依赖，`dpkg -L` 查询安装包登记的路径。安装事务会显示将发生的变化，先阅读，再确认。

| 操作 | 含义 |
| --- | --- |
| `apt search 关键词` | 搜索仓库索引 |
| `apt show 包名` | 查看包描述和版本信息等 |
| `apt upgrade` | 请求升级已安装包，具体变化需阅读事务 |
| `apt remove 包名` | 移除包，通常保留部分配置 |
| `apt purge 包名` | 进一步请求清除该包的配置，仍不等于清除所有用户数据 |

交互终端中使用 `apt` 较方便；编写自动化脚本时，按官方建议使用接口更适合脚本的 `apt-get`，并显式处理退出状态。不能靠解析面向人的进度文字判断成功。

## DNF 环境中的对应步骤

```bash
dnf info less
sudo dnf install less
dnf list --installed less
rpm -ql less
```

查询与安装仍是同一条思路，但参数和输出不应简单从 APT 逐字替换。DNF 4、DNF 5 的插件与部分选项存在差异，先看 `dnf --version` 和本机帮助。

`dnf check-update` 在 DNF 4 中发现更新时可返回 `100`，表示有更新可用，不等于普通执行错误，也不等于已经安装了更新。自动化应按实际版本的退出码约定处理。

移除前也先阅读依赖事务：

```bash
sudo dnf remove less
```

## 本地包也要考虑依赖

对自己已经取得并确认来源的本地包，支持相应用法的高层管理器可以处理：

```bash
sudo apt install ./example.deb
```

或者在 DNF 环境：

```bash
sudo dnf install ./example.rpm
```

这里的文件名是待替换的示例，需要对应文件真实存在。低层 `rpm -ivh`、`rpm -e`、`dpkg -i` 等命令适合查询或特定管理场景，但不会因此自动获得与仓库事务完全相同的依赖处理流程。绕过依赖检查不能作为常规安装方法。

## 仓库与镜像的调整属于环境配置

仓库地址、发行版版本代号、CPU 架构、签名密钥与元数据必须配套。不能把另一版本的 `.repo` 文件直接覆盖过来，也不能为了消除签名提示随意关闭验证。

优先阅读本机发行版和仓库供应方的配置说明；先备份对应配置，再核对索引更新结果。软件包签名用于验证来源和完整性，镜像快慢与是否信任供应方是不同问题。

参考：[Ubuntu 软件包管理](https://ubuntu.com/server/docs/how-to/software/package-management/)、[DNF 命令参考](https://dnf.readthedocs.io/en/stable/command_ref.html)、[DNF 5 差异](https://dnf5.readthedocs.io/en/latest/changes_from_dnf4.7.html)。
