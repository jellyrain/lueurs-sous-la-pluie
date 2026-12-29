---
title: WSL：用 systemd 管理后台服务
image: ./images/systemd-cover.webp
published: 2026-12-29
description: 检查 PID 1，编写一个只在本机提供页面的服务，验证启动、日志、开机启用与停用的区别。
tags: [WSL, Linux, systemd]
category: WSL
slug: wsl/systemd
series: WSL 安装、开发与维护
seriesOrder: 9
showLicense: false
---

在终端里启动一个预览服务，关掉窗口后又得重新敲命令。把它交给 systemd，可以给服务起一个固定的名字，统一查看状态、读取日志，并决定是否随 Ubuntu 启动。

[按问题查阅 WSL 系列](../../../wsl/)

下面在 Ubuntu 24.04 的 WSL 2 实例里做一个静态页面服务。页面只供本机测试，使用 `127.0.0.1:8766`，不需要让网页进程以 root 身份运行。

## 确认谁是 PID 1

在 **Ubuntu Bash** 中执行下面的命令。

```bash
ps -p 1 -o comm=
```

若输出 `systemd`，直接进入下一节。若显示 `init`，先在 **PowerShell** 用 `wsl.exe --version` 检查 WSL 软件包版本，微软要求至少 0.67.6。再用 `wsl.exe -l -v` 确认目标采用 WSL 2。必要时先执行 `wsl.exe --update`。

在 **Ubuntu Bash** 中确保组件已安装，再编辑发行版配置。

```bash
sudo apt update
sudo apt install systemd systemd-sysv
sudoedit /etc/wsl.conf
```

保留其他设置，在已有 `[boot]` 段合并 `systemd=true`，没有该段时加入下面两行。

```ini
[boot]
systemd=true
```

保存所有发行版的工作，退出依赖 WSL 的应用。在 **PowerShell** 执行 `wsl.exe --shutdown`，重新打开 Ubuntu，再检查 PID 1。只有看到 `systemd` 后才继续。配置细节见 [WSL 的 systemd 支持](https://learn.microsoft.com/en-us/windows/wsl/systemd)。

## 准备独立的页面目录

以下命令在 **Ubuntu Bash** 执行。先检查同名服务、目录和端口，避免覆盖已有内容。

```bash
systemctl cat wsl-notes.service
ls -ld /srv/wsl-notes
ss -ltn 'sport = :8766'
```

首次操作时，前两条提示未找到是预期结果，第三条应只有表头。如果发现已有资源，先查清来源，或给下面的示例另选名称和端口。

```bash
sudo apt update
sudo apt install python3 curl
sudo install -d -m 0755 /srv/wsl-notes
printf 'service is ready\n' | sudo tee /srv/wsl-notes/index.html
sudo chmod 0644 /srv/wsl-notes/index.html
sudoedit /etc/systemd/system/wsl-notes.service
```

将下面的完整内容保存为服务单元。`DynamicUser=yes` 让 systemd 在运行时分配低权限账户，所以上面的目录需要允许进入，页面需要可读。

```ini
[Unit]
Description=Preview local WSL notes

[Service]
Type=simple
DynamicUser=yes
WorkingDirectory=/srv/wsl-notes
ExecStart=/usr/bin/python3 -m http.server 8766 --bind 127.0.0.1
Restart=on-failure
RestartSec=3s
NoNewPrivileges=yes
ProtectSystem=strict
ProtectHome=yes

[Install]
WantedBy=multi-user.target
```

`WorkingDirectory` 决定 Python 提供哪个目录里的文件。`ExecStart` 直接写程序的绝对路径和参数。`ProtectHome=yes` 会挡住用户主目录，这也是示例把页面放在 `/srv` 的原因。不要在这里放密钥或其他私人文件。

## 先试运行，再决定是否自动启动

在 **Ubuntu Bash** 中检查文件、重新加载单元定义并启动服务。

```bash
sudo systemd-analyze verify /etc/systemd/system/wsl-notes.service
sudo systemctl daemon-reload
sudo systemctl start wsl-notes.service
systemctl is-active wsl-notes.service
curl --noproxy '*' -fsS http://127.0.0.1:8766/
```

如果检查器指出单元文件中的错误，先修正再加载。正常启动后，可以看到服务状态和页面正文。

```text
active
service is ready
```

`active` 描述进程当前的状态，HTTP 请求验证页面是否真的可用。若恰好在进程刚启动时请求失败，稍等片刻重试。确认服务工作正常后，再决定是否启用。

```bash
sudo systemctl enable wsl-notes.service
systemctl is-enabled wsl-notes.service
```

现在应该返回 `enabled`。保存其他工作，在 **PowerShell** 执行 `wsl.exe --terminate Ubuntu-24.04`，然后重新打开 Ubuntu，等启动完成后再发一次请求。无需手动执行 `start` 就能收到同样的页面。

这里的“启动”指 Ubuntu 实例启动。Windows 登录时未必有人启动它，systemd 服务本身也不会让 WSL 永久保持运行。微软对[实例生命周期的说明](https://devblogs.microsoft.com/commandline/systemd-support-is-now-available-in-wsl/)解释了这一限制。

## 定位失败和撤销试验

在 **Ubuntu Bash** 查最近一次启动的状态和日志。

```bash
systemctl status wsl-notes.service --no-pager
sudo journalctl -u wsl-notes.service -b -n 30 --no-pager
```

| 日志线索 | 处理方式 |
| --- | --- |
| `Address already in use` | 用 `sudo ss -ltnp 'sport = :8766'` 找到占用者，必要时改示例端口 |
| `status=200/CHDIR` | 检查工作目录存在且允许服务用户进入 |
| `status=203/EXEC` | 用 `command -v python3` 核对可执行文件的位置和权限 |

修改单元文件后执行 `sudo systemctl daemon-reload` 和 `sudo systemctl restart wsl-notes.service`。只改了 `index.html` 时直接重新请求即可。

试验结束，运行 `sudo systemctl disable --now wsl-notes.service`，同时取消自动启动并停止当前服务。再查 `is-enabled` 和 `is-active`，此时应分别显示 `disabled` 与 `inactive`。这会保留单元文件和网页，便于下次继续练习。
