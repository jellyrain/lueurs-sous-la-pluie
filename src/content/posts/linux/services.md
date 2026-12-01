---
title: "Linux：用 systemd 管理服务与日志"
image: "./images/services-cover.webp"
published: 2026-12-01
description: "区分运行状态与开机启用，使用用户服务和 journalctl 追踪一次运行。"
tags: ["Linux"]
category: "Linux"
slug: "linux/services"
series: "Linux 网络、服务与软件"
seriesOrder: 2
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E7%BD%91%E7%BB%9C%E9%85%8D%E7%BD%AE%E5%92%8C%E7%B3%BB%E7%BB%9F%E9%85%8D%E7%BD%AE/"
---

服务“已经启用”却没有运行，或者刚刚启动却在重启后消失，通常是把运行状态与启用关系混在了一起。本篇明确面向 **使用 systemd 的 Linux 环境**，不以某个发行版名称判断是否适用。

## 先看实际存在的 unit

```bash
systemctl list-unit-files --type=service
systemctl list-units --type=service
```

前者主要看已安装 unit 文件及启用状态，后者主要看当前加载的 unit。服务名称由软件包和系统配置决定，例如同一类服务可能使用不同的 unit 名，先查询再操作。

| 操作 | 改变什么 |
| --- | --- |
| `start` / `stop` | 当前运行状态 |
| `restart` | 停止后重新启动 |
| `reload` | 请求服务重读配置，前提是该服务支持 |
| `enable` / `disable` | 安装或移除启动依赖等启用关系 |
| `enable --now` | 启用并请求立即启动 |
| `disable --now` | 禁用并请求立即停止 |

`enable` 本身不等于 `start`，`disable` 本身也不等于 `stop`。即使没有启用，一个 unit 仍可能被依赖、socket、timer 或手动操作启动。

## 用自己的用户服务练习

下面需要可用的 systemd 用户管理器和会话连接，普通容器中未必具备。先确认外部 `printf` 的路径：

```bash
type -P printf
mkdir -p "$HOME/.config/systemd/user"
```

假定查询结果是 `/usr/bin/printf`，创建 `~/.config/systemd/user/lab-demo.service`；若路径不同，替换 `ExecStart` 中的绝对路径：

```ini
[Unit]
Description=Personal service exercise

[Service]
Type=oneshot
ExecStart=/usr/bin/printf 'hello from lab\n'
RemainAfterExit=yes

[Install]
WantedBy=default.target
```

`ExecStart` 默认不是一段 Shell 命令，不能直接塞入管道、重定向或 `&&` 并期待它们按 Bash 语法执行。本例直接启动一个程序。

## 载入、启动并检查结果

```bash
systemctl --user daemon-reload
systemctl --user start lab-demo.service
systemctl --user status lab-demo.service --no-pager
journalctl --user -u lab-demo.service -n 20 --no-pager
```

日志应能找到 `hello from lab`。因为配置了 `RemainAfterExit=yes`，oneshot 命令结束后 unit 仍可保持 `active (exited)`；这不表示后台还持续运行着一个 printf 进程。

修改 unit 文件后用 `daemon-reload` 让管理器重读定义；它不自动重启服务。`reload` 则是让服务自身重读应用配置，两个动作不能互换。

## 分别核对启用与运行

```bash
systemctl --user enable lab-demo.service
systemctl --user is-enabled lab-demo.service
systemctl --user is-active lab-demo.service
```

用户服务的生命周期还取决于用户管理器什么时候运行，不能把 `enable` 直接解释为“无需登录就一定从开机开始运行”。需要长期后台用户服务时，应另行理解登录会话和 lingering 的策略。

查询 `status` 的退出码也不是一个万能健康检查：unit 不活动时可能返回非零。自动化中可用 `is-active --quiet` 做明确的状态判断，应用是否真正可用还需核对端口或业务响应。

## 查看失败与清理练习

```bash
systemctl --user show lab-demo.service -p Result -p ExecMainStatus
systemctl --user disable --now lab-demo.service
rm -- "$HOME/.config/systemd/user/lab-demo.service"
systemctl --user daemon-reload
```

仅删除自己创建的练习 unit。系统级服务通常需要管理权限，操作时使用确认过的真实 unit 名。`journalctl -u 服务名` 可按 unit 过滤日志，`-b` 只看本次启动；日志权限、保留时间和持久化设置以系统配置为准。

参考：[systemctl](https://www.freedesktop.org/software/systemd/man/latest/systemctl.html)、[systemd.service](https://www.freedesktop.org/software/systemd/man/latest/systemd.service.html)、[journalctl](https://www.freedesktop.org/software/systemd/man/latest/journalctl.html)。
