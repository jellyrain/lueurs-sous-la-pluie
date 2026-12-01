---
title: "Linux：安排定时任务并核对运行环境"
image: "./images/scheduled-cover.webp"
published: 2026-12-01
description: "阅读 cron 时间表达式，为周期任务设置路径、日志与时区条件。"
tags: ["Linux"]
category: "Linux"
slug: "linux/scheduled"
series: "Linux 账户与系统管理"
seriesOrder: 5
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E5%91%BD%E4%BB%A4/"
---

脚本在终端里运行正常，交给定时任务后却没有结果，常见原因是工作目录、PATH、解释器或输出去向发生了变化。先做一个能手动执行、能留下日志的任务，再安排周期。

## 明确时间与输出格式

```bash
date '+%F %T %z'
TZ=UTC date '+%F %T %z'
```

第一条按当前时区输出日期、时间和偏移，第二条只为这次命令使用 UTC，不会修改系统时区。常用格式有 `%Y` 年、`%m` 月、`%d` 日、`%H` 时、`%M` 分、`%S` 秒、`%s` Unix 时间戳；具体支持以 date 实现为准。

GNU `date -d '2026-12-01 +1 day' '+%F'` 可以计算相对日期，`-d` 的这种用法不是所有同名 date 的通用选项。设置系统时钟则是另一个管理任务，还会涉及时间同步服务，不能只把 `date -s` 当作普通日期查看命令。

安装了 `cal` 时，可以在安排任务前查看月历：

```bash
cal 12 2026
```

两个数字依次表示月份和年份，这里显示 2026 年 12 月。无参数时显示当月；星期列的起点和显示语言可能受实现及 locale 影响。月历只帮助核对日期，不会修改系统时间或创建定时任务。

## 先写一个可独立执行的脚本

先准备目录，再创建 `"$HOME/linux-lab/scheduled/report.sh"`：

```bash
mkdir -p "$HOME/linux-lab/scheduled"
```

```bash
#!/usr/bin/env bash
printf 'report at %s\n' "$(date '+%F %T %z')"
```

先确认 Bash 的实际路径，然后手动执行：

```bash
command -v bash
bash "$HOME/linux-lab/scheduled/report.sh"
```

应看到一行带时间的 `report at ...`。脚本中的 shebang 供直接执行时使用；定时任务也可以显式调用已确认路径的 Bash。

## 读懂用户 crontab

系统需要安装并运行 cron 实现；服务名可能是 `cron`、`crond` 或其他名称，不能照搬某个发行版的 unit 名。用户条目的基本结构是：

```text
分 时 日 月 星期 命令
```

| 字段 | 常见范围 |
| --- | --- |
| 分 | 0–59 |
| 时 | 0–23 |
| 日 | 1–31 |
| 月 | 1–12 |
| 星期 | 0–7，0 与 7 常都表示周日 |

`*` 表示任意值，`,` 枚举，`-` 表示范围，`*/10` 在所在字段范围内每隔十个值选择一次。`*/10` 放在分钟字段，表示每小时的第 0、10、20、30、40、50 分钟，不是从安装任务时刻起精确间隔十分钟。

## 编辑与核对实际任务

假定当前账户是 `alice`，主目录是 `/home/alice`，Bash 路径已确认为 `/bin/bash`，并已经创建日志目录。通过 `crontab -e` 添加：

```text
PATH=/usr/local/bin:/usr/bin:/bin
*/10 * * * * /bin/bash /home/alice/linux-lab/scheduled/report.sh >> /home/alice/linux-lab/scheduled/report.log 2>&1
```

把示例路径换成本机确认过的绝对路径，再用 `crontab -l` 查看保存结果。用户 crontab 没有用户名列；系统 `/etc/crontab` 等格式通常还多一列用户名，两者不能直接复制互换。

`crontab -r` 会删除当前用户整份 crontab，不是只删除最近添加的一条；修改单条任务应回到编辑界面处理。

## 日期与星期的组合尤其要核对

在常见 Cronie/Vixie 风格实现中：

```text
30 4 1,15 * 5 /path/to/job
```

它表示每月 1 日、15 日，以及每周五的 04:30，**不是只有“恰好在周五的 1 日或 15 日”才运行**。当日与星期都受限时，任一字段匹配即可；需要交集条件时，应在脚本里显式判断。

## 定时环境与交互终端不同

cron 不保证读取交互 Bash 的配置，默认解释命令的 Shell 也不一定是 Bash。因此需要明确路径、解释器、工作目录、依赖环境变量和日志位置。不要依赖在终端中定义过的别名。

crontab 命令中的 `%` 还可能被解释为换行和标准输入分界，即使它出现在引号中；把 `date` 格式化逻辑放入脚本可以避免这层混淆。任务时区、夏令时跳变的处理及 `CRON_TZ` 支持需核对具体 cron 实现。

在 systemd 环境中也可以考虑 timer unit；它的依赖和补运行机制需要按 systemd 语义配置，不能把 cron 表达式直接当作 timer 配置。

参考：[crontab 格式](https://man7.org/linux/man-pages/man5/crontab.5.html)、[GNU date](https://www.gnu.org/software/coreutils/manual/html_node/date-invocation.html)、[cal](https://man7.org/linux/man-pages/man1/cal.1.html)、[systemd.timer](https://www.freedesktop.org/software/systemd/man/latest/systemd.timer.html)。
