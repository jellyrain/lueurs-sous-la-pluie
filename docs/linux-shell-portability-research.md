# Linux 与 Shell 教程的可移植边界

内部研究笔记，核对日期：2026-12-01。保留迁移开始前的内容组织研究，不作为文章正文；没有选择默认发行版。下文区分官方事实与编辑建议，当前迁移进度以 [Linux 与 Shell 迁移记录](linux-shell-migration.md) 为准，后续技术复核见 [事实核对](linux-shell-fact-check.md)。

## 旧页初查范围

最初按 [迁移交接](learn-migration.md) 使用旧站快照 `254f4d7a7849bcfd8001771e8bb89d899a74f238`，核对 `sitemap.xml` 与 `Linux&Shell` 目录中的 HTML，集合一致，共 16 页。初查时的 67 篇文章中没有对应的 `sourceLink`，当时只清点、阅读和讨论。用户随后批准开始迁移，当前已从 14 个来源页写入 30 篇正文，另外 2 页数据库安装笔记延后。

- Linux 8 页：概述、文件与目录结构、网络与系统配置、Vim、命令、包管理器，以及 CentOS 7 下安装 MySQL 5.7、Oracle 11g 两页。
- Shell 8 页：概述、基础、变量、运算符、流程控制、控制台输入、函数、文本处理。
- 《Linux 命令》和《文本处理》都是大型汇总页，后续已按任务拆篇；Vim 页只有一个外链，本次已补写完整入门。16 页不能直接作为新文章篇数。
- 用户已确认 Linux 覆盖“日常命令 + 基础系统管理”，并批准开始迁移。实施方案保留 Linux、Shell 两个分类，组成日常操作、账户与系统管理、网络服务与软件、Bash 脚本、文本处理五个系列。MySQL 5.7、Oracle 11g 的旧版安装页单列为后续数据库专题。

逐页提取及计数保存在本地 `outputs/linux-shell-review/inventory.json`、`verification.json`；各页正文未发现嵌入图片或图片附件链接。

## 内容组织建议

建议按“共同概念 → 工具实现 → 管理组件 → 环境配置”组织，而非用一个发行版贯穿全部主题。路径、权限、进程、标准输入输出、管道等概念可以构成基础主线；具体命令还需说明使用的是 POSIX 接口、GNU 实现还是 Bash。系统管理操作再注明 systemd、NetworkManager、包管理器等前提。发行版无关不等于所有同名工具的选项完全相同。

GNU Coreutils 官方说明其工具大体兼容 POSIX，但部分默认行为存在差异，标准版本之间也可能不同。因此“Linux 命令”不应直接等同于“GNU 工具所有参数”。编辑时可保留常用 GNU 能力，但应在首次出现扩展时注明实现与最低版本。[GNU Coreutils：Standards conformance](https://www.gnu.org/software/coreutils/manual/html_node/Standards-conformance.html)

## Bash 与 sh 必须分清

**事实：**Bash 以 `sh` 名称启动时，会改变启动文件处理方式，并在读取启动文件后进入 POSIX 模式。因此，即使某个环境中 `sh` 指向 Bash，也不能把 `sh script.sh` 与 `bash script.sh` 当作统一的 Bash 教程执行方式，更不能把“sh 是 bash 的软链接”写成普遍定义。[GNU Bash：Bash Startup Files](https://www.gnu.org/software/bash/manual/html_node/Bash-Startup-Files.html)

**建议：**主线明确命名为 Bash 脚本，完整脚本给出 Bash shebang，并使用 `bash example.sh` 演示显式执行。采用 `#!/usr/bin/env bash` 时说明它依赖 `env` 路径及 `PATH` 找到所需 Bash；固定解释器路径则先确认目标环境。另设简短 POSIX sh 对照，不强求全部 Bash 示例改写。

**已核对的语法边界：**Bash 手册明确提供 `[[ ... ]]` 条件构造、一维索引/关联数组，以及作为 `.` 同义命令的 `source`。这些应放在 Bash 语境中，不把它们视为任意 `sh` 都支持的语法。[条件构造](https://www.gnu.org/software/bash/manual/html_node/Conditional-Constructs.html)、[数组](https://www.gnu.org/software/bash/manual/html_node/Arrays.html)、[Bash 内建命令](https://www.gnu.org/software/bash/manual/html_node/Bash-Builtins.html)

**管道事实：**Bash 默认以末尾命令状态作为管道状态；开启 `pipefail` 后，取最右侧非零状态，全部成功才为零。可用 `false | true` 对比开关前后的 `$?`。不要直接将 `set -euo pipefail` 解释成“一切错误都会自动退出”。[GNU Bash：Pipelines](https://www.gnu.org/software/bash/manual/html_node/Pipelines.html)、[The Set Builtin](https://www.gnu.org/software/bash/manual/html_node/The-Set-Builtin.html)

**核验边界：**初查时 Open Group 页面返回 403，未直接读取 POSIX.1-2024 最终正文，不以第三方转载替代一级依据。后续已核对 Austin Group 接受 `pipefail` 进入 Issue 8 的官方议题，因此正文不称它为“Bash 独有”；旧 `sh` 的支持仍需确认。算术写法使用 `$((...))`，Bash 的 `((...))` 单独介绍；旧 `$[...]` 在历史 Bash 手册中的弃用说明及当前版本未全覆盖的边界见事实核对，不声称它已经无法运行。[POSIX.1-2024：Shell Command Language](https://pubs.opengroup.org/onlinepubs/9799919799/utilities/V3_chap02.html)、[Austin Group 议题 789](https://www.austingroupbugs.net/view.php?id=789)

## 系统管理内容的呈现方式

**事实：**`systemctl` 控制 systemd 的系统与服务管理器；它不是 CentOS 7 专有命令。教程应写“在使用 systemd 的环境中”，同时核对服务名与相关功能的 systemd 版本。[systemd：systemctl](https://www.freedesktop.org/software/systemd/man/latest/systemctl.html)

**事实：**Ubuntu 官方使用 APT 安装、更新、移除软件，并区分更新软件索引与升级已装软件；也明确 `apt` 面向交互使用，脚本应使用 `apt-get`。不能仅把旧 `yum` 字符串替换成 `apt`。[Ubuntu：Install and manage packages](https://ubuntu.com/server/docs/how-to/software/package-management/)

**建议：**软件安装先讲软件包、仓库和依赖，再提供“APT 环境”“DNF 环境”的短小并列步骤；实际包名、仓库配置和权限条件分别验证。网络配置先讲地址、路由、DNS，再按管理组件给操作方法，避免固定 `ifcfg-ens33`。已取得的 RHEL 官方资料说明，RHEL 9 起 NetworkManager 默认使用 keyfile，旧 ifcfg 格式已弃用，足以说明旧配置路径不能当作通用规则。[RHEL 9：NetworkManager connection profiles in keyfile format](https://docs.redhat.com/en/documentation/red_hat_enterprise_linux/9/html/configuring_and_managing_networking/assembly_networkmanager-connection-profiles-in-keyfile-format_configuring-and-managing-networking)

初查时没有逐项核验 SELinux、AppArmor 与 firewalld 的具体命令和版本；后续已补核访问控制与 firewalld 配置生命周期，但仍未逐一验证各发行版默认启用状态。正文将访问控制与防火墙分开讲，先识别当前组件、说明需求、给出针对性配置；不把关闭防护或 `kill -9` 当作日常起手步骤。GNU sed 步进地址、大小写转换以及 GNU awk `switch` 的扩展依据已在对应文章与事实核对中补齐。

## CentOS 7 的处理

**事实：**CentOS 官方给出的 CentOS Linux 7 生命周期结束日期为 **2024-06-30**。这支持停止把它用作新教程的默认实验环境，但不推出必须改绑另一发行版的结论。建议正文围绕能力和组件设前提，实测记录再列具体发行版、版本及工具版本。[CentOS 官方生命周期说明](https://centos.org/centos-linux/)
