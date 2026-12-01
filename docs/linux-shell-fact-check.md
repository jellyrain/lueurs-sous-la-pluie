# Linux 与 Bash 教程事实核对

内部编辑资料，核对日期：2026-12-01。范围为发行版无关的日常操作、基础管理，以及 Bash 与 GNU 文本工具。这里只核对语义和前提，没有运行 Linux 管理命令，也不代表某个发行版上的集成测试。

## Bash：执行环境、引号和状态

- `sh` 不保证是 Bash；即使由 Bash 提供，以 `sh` 名称启动也会改变启动文件与运行模式。Bash 登录 shell 先读 `/etc/profile`，再读 `~/.bash_profile`、`~/.bash_login`、`~/.profile` 中第一个可读文件；交互非登录 shell 通常读 `~/.bashrc`；普通非交互脚本查 `BASH_ENV`。不要写成所有 shell 都读取同一组文件。[Bash 启动文件](https://www.gnu.org/software/bash/manual/html_node/Bash-Startup-Files.html)
- `bash file.sh` 在新的 Bash 中执行；`. ./file.sh` / `source ./file.sh` 在当前 shell 执行。`export` 使后续命令继承环境变量，不会向父进程回写变量。Bash 的 `local` 限于函数，作用域包括被该函数调用的函数，不是通用的块级变量声明。[Bash 手册：执行环境与内建命令](https://www.gnu.org/software/bash/manual/bash.html)
- 单引号保留字面值，不能用单引号内部的反斜杠转义单引号；双引号仍允许变量、命令与算术展开，反斜杠也不是对所有字符都生效。不能把双引号解释为完全禁止展开。[Bash 双引号](https://www.gnu.org/software/bash/manual/html_node/Double-Quotes.html)、[bash(1)：QUOTING](https://man7.org/linux/man-pages/man1/bash.1.html)
- 普通命令参数中，`"$@"` 保留每个原参数的边界；无位置参数时产生零个参数。`"$*"` 合并成一个字符串；未加引号的展开可能再进行分词和通配符展开。函数转发参数用 `command "$@"`。[bash(1)：Special Parameters](https://man7.org/linux/man-pages/man1/bash.1.html)
- 算术展开主讲 `$((expression))`，不要沿用 `$[expression]`。历史 Debian Bash 手册明确把后者列为弃用；本次没有核实每个当前 Bash 版本是否仍接受它，因此不写“已经删除”或预测删除版本。[Bash 算术展开](https://www.gnu.org/software/bash/manual/bash.html#Arithmetic-Expansion)、[历史 Bash 手册](https://dyn.manpages.debian.org/buster/bash/bash.1.en.html)
- 默认管道取最右侧命令的退出状态；Bash 启用 `pipefail` 后取最右侧非零状态，全部成功才为零。`set -e` 有条件、循环、AND/OR 列表等例外，不能保证捕获所有错误。[Bash 管道与 set](https://www.gnu.org/software/bash/manual/bash.html#Pipelines)
- 不要称 `pipefail` 为 Bash 独有：Austin Group 官方议题已接受其进入 Issue 8。POSIX.1-2024 正文此次返回 403，未直接读取最终正文；旧系统的 `sh` 是否实现仍须检查。[Austin Group 议题 789](https://www.austingroupbugs.net/view.php?id=789)、[POSIX.1-2024 官方正文入口](https://pubs.opengroup.org/onlinepubs/9799919799/utilities/V3_chap02.html)

## GNU 文本工具

- GNU `grep` 默认 BRE，`grep -E` 使用 ERE，`grep -F` 匹配固定字符串。BRE 与 ERE 不同之处不能简化成“前者完全不支持分组和重复”；GNU BRE 的 `\+`、`\?`、`\|` 不应当作所有 BRE 实现的共同能力。新示例用 `grep -E` / `grep -F`，不延续已弃用的 `egrep` / `fgrep` 名称。[GNU grep 手册](https://www.gnu.org/software/grep/manual/grep.html)
- `sed -E` 启用 ERE；GNU 官方说明它已进入 POSIX，故不能继续标为 GNU 专有，旧系统的支持另查。`first~step` 步进地址和替换中的 `\L`、`\U`、`\l`、`\u`、`\E` 是 GNU 扩展。`sed` 默认向标准输出写结果，不会直接修改输入文件；讲 `-i` 时应说明备份与实现差异。[sed 命令行选项](https://www.gnu.org/software/sed/manual/html_node/Command_002dLine-Options.html)、[GNU sed 地址与替换](https://www.gnu.org/software/sed/manual/sed.html)
- awk 数组是关联数组；`for (key in array)` 没有数值或插入顺序保证。gawk 的多字符 `RS` 按正则分隔记录，`RT` 保存实际分隔文本，属于扩展；`RS=""` 表示空行分隔的段落，不能与任意正则情况混为一谈。[gawk：记录与数组](https://www.gnu.org/software/gawk/manual/gawk.html)
- `switch` 是 gawk 特性，兼容模式不可用；相关示例应显式调用 `gawk`，不能暗示任意 `awk` 都支持。匹配后需要考虑 `break` 与贯穿执行。[gawk 手册：switch](https://www.gnu.org/software/gawk/manual/gawk.pdf#page=181)
- awk `printf` 不自动添加换行；其 `%c` 对数值输出对应字符，对字符串取首字符。`gawk 'BEGIN { printf "%c\n", 65 }'` 输出 `A`，这不能直接类推到 Bash 内建 `printf` 的数值转换规则。[gawk 手册：格式控制字母](https://www.gnu.org/software/gawk/manual/gawk.pdf#page=127)

## 文件、磁盘、进程与定时

- `wc -c` 计字节，`wc -m` 按当前 locale 计字符；`wc -l` 计换行符，所以末尾没有换行的最后一段不会多算一行。[GNU wc](https://www.gnu.org/software/coreutils/manual/html_node/wc-invocation.html)
- `ls -l` 通常显示 mtime；ctime 是状态变化时间，不能写成创建时间。创建时间是单独的 birthtime，是否可取得依赖文件系统及接口；时区和 locale 也影响显示。[Debian Reference 时间戳表](https://www.debian.org/doc/manuals/debian-reference/ch01)、[GNU 文件时间戳](https://www.gnu.org/s/coreutils/manual/coreutils.pdf#page=263)
- 相对符号链接的目标相对“链接所在目录”解析，不能相对执行命令时的当前目录理解；链接也可以指向尚不存在的目标。[GNU ln](https://www.gnu.org/software/coreutils/manual/html_node/ln-invocation.html)
- `du` 遍历文件与目录统计占用；`df` 查询文件系统总体使用和可用空间，二者不保证相同。已删除但仍被进程打开的文件是差异的典型原因；文件逻辑长度也不等于实际分配空间。[GNU Coreutils FAQ](https://www.gnu.org/software/coreutils/faq/coreutils-faq.html#df-and-du-report-different-information)
- 普通停止先考虑服务管理器或 TERM；TERM 可以被程序处理，KILL 无法捕获、阻塞或忽略，因此不能把 `kill -9` 写成总能正常清理并立即消失的日常停机方式。[signal(7)](https://man7.org/linux/man-pages/man7/signal.7.html)
- Linux load 的 1、5、15 分钟平均数计入运行队列 R 与等待磁盘 I/O 的 D 状态任务，不是 CPU 利用率百分比；解释时同时看可用 CPU 与等待情况。[proc_loadavg(5)](https://man7.org/linux/man-pages/man5/proc_loadavg.5.html)
- Cronie/Vixie 风格 crontab 的“日”和“星期”字段都受限时按 OR 匹配；`30 4 1,15 * 5` 在每月 1、15 日以及每周五 04:30 执行。用户 crontab 没有用户名列，系统 crontab 有；任务默认 shell 是 `/bin/sh`，不要假定会载入交互 Bash 配置。[crontab(5)](https://man7.org/linux/man-pages/man5/crontab.5.html)
- `/tmp` 用于临时文件，不能一概称为内存目录或保证其重启后保留；是否采用 tmpfs、何时清理取决于系统配置。`/usr` 主要放系统供应方的程序和静态资源，不是用户家目录；合并 `/usr` 的布局可让 `/bin`、`/sbin`、`/lib` 等成为指向 `/usr` 的兼容链接。[UAPI.9 文件层级](https://uapi-group.org/specifications/specs/linux_file_system_hierarchy/)

## 管理组件与版本前提

- `systemctl start` 改当前运行状态，`enable` 根据 unit 的 `[Install]` 建立启用关系，不会顺带启动；需要同时执行时才用 `enable --now`。也不能把 `disable` 等同于停止。服务 unit 名称由安装包和系统决定，先列出实际 unit，再替换示例名。[systemctl](https://www.freedesktop.org/software/systemd/man/latest/systemctl.html)
- APT 的 `update` 更新包索引，`upgrade` 升级已装包；`apt` 适合交互，脚本使用 `apt-get`。DNF 4 与 DNF 5 的参数、插件和输出有差异，不把所有 `yum`/`dnf` 命令当成完全相同；DNF 4 `check-update` 有更新时退出 100，不等于普通失败，也不安装更新。[Ubuntu 包管理](https://ubuntu.com/server/docs/package-management/)、[DNF 命令参考](https://dnf.readthedocs.io/en/stable/command_ref.html)、[DNF 5 差异](https://dnf5.readthedocs.io/en/latest/changes_from_dnf4.7.html)
- 日常检查可用 iproute2 的 `ip` 看链路、地址、路由，用 `ss` 看 socket。net-tools 的 `ifconfig` / `netstat` 可能未安装；netstat 上游手册给出 `ss`、`ip route` 等替代，不能把其缺失解释成网络坏了。[ip(8)](https://man7.org/linux/man-pages/man8/ip.8.html)、[ss(8)](https://man7.org/linux/man-pages/man8/ss.8.html)、[netstat(8)](https://man7.org/linux/man-pages/man8/netstat.8.html)
- `ip` 的运行时修改不等于持久配置。持久网络配置先识别实际管理者，再针对 NetworkManager connection profile 或 systemd-networkd `.network` 编写；不能让同一接口的不同管理方案同时互相覆盖。`nmcli connection modify` 修改 profile 与使当前连接重新应用配置也是两个步骤。[nmcli](https://www.networkmanager.dev/docs/api/latest/nmcli.html)、[systemd.network](https://www.freedesktop.org/software/systemd/man/latest/systemd.network.html)
- `/etc/resolv.conf` 可能是受管理文件或符号链接；NetworkManager 可交给 systemd-resolved、resolvconf 等组件，networkd 的 `DNS=` 由 resolved 消费。不要把直接覆盖该文件作为通用持久 DNS 配置。[NetworkManager DNS 管理](https://www.networkmanager.dev/docs/api/latest/NetworkManager.conf.html)、[systemd.network：DNS](https://www.freedesktop.org/software/systemd/man/latest/systemd.network.html#DNS=)
- firewalld 分运行时与永久配置；常规规则不带 `--permanent` 只改当前状态，带该参数的修改不会立即进入运行时。`--reload` 从永久配置重建运行时，可能丢掉未保存的临时规则；`--runtime-to-permanent` 会保存整个当前配置，不能误写成只保存上一条命令。[firewalld 配置生命周期](https://firewalld.org/documentation/configuration/runtime-versus-permanent.html)、[firewall-cmd](https://firewalld.org/documentation/man-pages/firewall-cmd)
- SELinux 与 AppArmor 是强制访问控制机制，区别于 Unix 用户/组/其他人的 mode 位；`chmod` 成功不保证策略允许访问。排查应先识别启用的组件、策略和拒绝日志，不把永久关闭机制当作通用修复。[selinux(8)](https://man7.org/linux/man-pages/man8/selinux.8.html)、[内核 AppArmor 文档](https://docs.kernel.org/admin-guide/LSM/apparmor.html)

## 尚未作出的断言

没有为各发行版逐一验证默认服务名、默认网络/DNS 管理者、firewalld/SELinux/AppArmor 默认启用状态、特定包名和仓库、上述工具的最低发行版本。正式示例若依赖这些条件，应在正文说明前提，并在对应环境复核；本笔记不据此选择默认发行版。Bash `$[...]` 的当前支持状态及 POSIX.1-2024 最终正文直接读取的限制见前文。
