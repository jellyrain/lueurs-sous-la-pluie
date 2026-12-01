---
title: "Linux：查看进程并发送信号"
image: "./images/processes-cover.webp"
published: 2026-12-01
description: "观察进程、资源和负载，理解 TERM 与 KILL 的区别并等待程序退出。"
tags: ["Linux"]
category: "Linux"
slug: "linux/processes"
series: "Linux 账户与系统管理"
seriesOrder: 3
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E5%91%BD%E4%BB%A4/"
---

一个程序没有响应时，先找到对应进程、看清运行状态，再决定怎样停止它。下面先用自己启动的 `sleep` 练习信号；系统整体观察命令按常见 Linux 的 procps 等工具说明。

## 找到自己刚启动的进程

在 Bash 中运行：

```bash
sleep 120 &
pid=$!
printf 'pid=%s\n' "$pid"
ps -p "$pid" -o pid,ppid,stat,etime,args
```

`$!` 是最近一个异步任务的 PID。`ps` 输出中的 PID 是进程编号，PPID 是父进程编号；`etime` 是已经过时间，`args` 是命令行。PID 会重复使用，因此不能长期保存一个数字后就假定它仍代表原来的程序。

## 比较几种查询方式

```bash
ps -ef
ps aux
```

`ps -ef` 常用于看父子关系和完整格式；`ps aux` 常用于看用户、CPU 与内存等信息。这两种选项风格不同，不要随意混合成 `ps -aux` 来解释。

如果已安装 `pstree`，可以用 `pstree -p` 展示进程树。`pgrep -af 模式` 则用于匹配命令行，匹配前要考虑表达式和范围；仅靠 `ps | grep` 可能把 grep 自身也列出来。

| 常见状态 | 含义 |
| --- | --- |
| R | 正在运行或等待获得 CPU |
| S | 可中断睡眠 |
| D | 不可中断等待，常与 I/O 等待有关 |
| T | 被停止或跟踪 |
| Z | 已结束但尚未被父进程回收的僵尸 |

后续字母是附加信息，例如 `+` 可能表示属于终端前台进程组。具体状态说明以本机 `ps` 手册为准。

## 请求停止，并取得退出状态

对前面自己创建的 `sleep` 运行：

```bash
kill -TERM "$pid"
wait "$pid"
status=$?
printf 'status=%s\n' "$status"
```

在 Bash 中，被 SIGTERM 终止的任务常以 `143` 表示，即 `128 + 15`。Shell 也可能显示任务结束通知。

默认 `kill PID` 通常发送 TERM，程序有机会处理它并清理资源。KILL 不能被捕获、阻塞或忽略；它不是“更彻底的正常退出”，也不能保证处于内核等待中的进程立即消失。管理服务时，优先通过它的[服务管理器](/lueurs-sous-la-pluie/posts/linux/services/)请求停止。

僵尸进程已经没有可以再次杀死的运行代码，需要理解并处理父进程的回收问题。按名称使用 `killall` 等工具还可能匹配多个程序，范围应先核对。

## 看资源时区分几种指标

```bash
top
```

在常见 procps `top` 中，P 按 CPU 排序、M 按内存排序、q 退出。其他实现或配置可能不同。

`%CPU` 是 CPU 使用指标；RSS 是常驻内存，VSZ 是虚拟地址空间相关指标，不能把 VSZ 全部看成真实物理内存占用。`TIME` 是累计 CPU 时间，也不是从启动到现在经过了多久。

Linux load average 的三个数描述约 1、5、15 分钟内的负载，包含可运行任务及不可中断等待任务。它不是 CPU 百分比，也不存在“超过 1 就必定超载”的通用阈值。需要结合可用 CPU、容器限制、I/O 等待和具体响应时间判断。

## 进程与端口联系起来

Linux 上安装了 iproute2 时，可以用：

```bash
ss -lntp
```

它显示监听的 TCP socket 及可见的进程信息；查看其他用户进程的详细归属可能需要额外权限。端口是否可访问，还要同时核对监听地址、路由和防火墙，不能仅凭进程存在下结论。

参考：[signal](https://man7.org/linux/man-pages/man7/signal.7.html)、[proc_loadavg](https://man7.org/linux/man-pages/man5/proc_loadavg.5.html)、[ps](https://man7.org/linux/man-pages/man1/ps.1.html)。
