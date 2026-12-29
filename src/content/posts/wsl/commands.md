---
title: WSL：启动、切换与停止发行版
image: ./images/commands-cover.webp
published: 2026-12-29
description: 按名称进入 Ubuntu，临时切换用户，设置默认发行版，区分退出终端、停止实例和关闭 WSL。
tags: [WSL, Ubuntu, PowerShell]
category: WSL
slug: wsl/commands
series: WSL 安装、开发与维护
seriesOrder: 4
showLicense: false
---

电脑上装了 Ubuntu 和 Debian，平时在 Ubuntu 写代码，偶尔去 Debian 验证脚本。怎样保证命令跑在预期的系统里？先把发行版名称写进命令，验证后再考虑改默认值。

[按问题查阅 WSL 系列](../../../wsl/)

以下 Windows 命令都在 **PowerShell** 执行。`wsl.exe` 的管理参数也可以在 CMD 中使用。涉及 `$变量` 和 `$LASTEXITCODE` 的示例使用 PowerShell 语法。

## 找到要操作的名字

```powershell
wsl.exe --list --verbose
wsl.exe --list --running
```

第一条也可以写成 `wsl.exe -l -v`。假设电脑上有下面两行记录。

```text
  NAME             STATE           VERSION
* Debian           Stopped         2
  Ubuntu-24.04     Running         2
```

此时只输入 `wsl.exe` 会启动带星号的 Debian。第二条命令只列出正在运行的实例，本例只会看到 Ubuntu。`Stopped` 表示发行版已经注册、当前没有运行，可以随时再次启动。

## 进终端还是只执行一次

从 **PowerShell** 指定发行版并从 Linux 主目录开始。本例把波浪号加上单引号，让 WSL 处理这个参数。

```powershell
wsl.exe -d Ubuntu-24.04 --cd '~'
```

进入 **Ubuntu Bash**，依次确认发行版、用户和目录，再退出。

```bash
printf '%s\n' "$WSL_DISTRO_NAME"
whoami
pwd
exit
```

若只想知道目标环境能否运行 Python，可以在 **PowerShell** 一次完成。`--exec` 后先写程序，再写传给程序的参数。

```powershell
wsl.exe -d Ubuntu-24.04 --exec python3 --version
$LASTEXITCODE
```

程序存在且执行成功时，会看到 Python 版本号以及退出码 `0`。在脚本中，应紧跟命令读取退出码，避免下一条外部命令覆盖它。

### 让 Bash 处理变量和管道

要筛选 `/etc/os-release` 的一行，并顺手打印 Linux 用户目录，可以把整段脚本传给 Bash。

```powershell
wsl.exe -d Ubuntu-24.04 --exec bash -c 'echo "$HOME"; grep "^PRETTY_NAME=" /etc/os-release'
```

PowerShell 外层的单引号保留了 `$HOME`。Bash 收到这段文字后再展开变量，结果类似下面这样。

```text
/home/lin
PRETTY_NAME="Ubuntu 24.04.3 LTS"
```

补丁版本会随更新变化。若将 `|` 写在引号外面，例如 `wsl.exe -d Ubuntu-24.04 --exec printenv | Select-String '^HOME='`，管道右边就在 Windows 执行，因而可以用 PowerShell 的 `Select-String`。如果需要让管道两端都由 Bash 处理，可以把[整条管道](../../shell/streams/)放进传给 `bash -c` 的字符串。

## 临时选择和长期默认值

确认目标系统后，在 **PowerShell** 中把日常使用的 Ubuntu 设为默认，再用不带 `-d` 的命令检验。

```powershell
wsl.exe --set-default Ubuntu-24.04
wsl.exe --exec printenv WSL_DISTRO_NAME
```

预期输出 `Ubuntu-24.04`。想恢复原来的默认值，用原先带星号的注册名再执行一次 `--set-default`。

| 要改变的对象 | PowerShell 中的写法 | 影响 |
| --- | --- | --- |
| 这一次的用户 | `wsl.exe -d Ubuntu-24.04 -u lin --exec whoami` | 只对本次启动的命令生效，用户必须已存在 |
| 以后不写 `-d` 时进入的系统 | `wsl.exe --set-default Ubuntu-24.04` | 更改当前 Windows 用户的默认发行版 |
| 今后新装的发行版架构 | `wsl.exe --set-default-version 2` | 已安装的系统保留原架构 |
| 已有发行版的架构 | `wsl.exe --set-version Ubuntu-24.04 2` | 触发转换，耗时并占用空间，先[备份](../backup/) |

Windows Terminal 配置文件若固定指定了 `-d Debian`，即使改了默认发行版，这个标签页仍然会打开 Debian。需要修改它自己的[启动配置](../terminal/)。

## 只停止需要重启的部分

在某个 Bash 里输入 `exit` 只退出该 Shell。可以同时打开两个 Ubuntu 标签页，关掉一个，再在 PowerShell 运行 `wsl.exe --list --running`，另一个标签页仍在使用它。

保存工作、结束写入并关闭对应的远程编辑窗口后，按需要选择以下操作。

| 目的 | PowerShell 命令 |
| --- | --- |
| 重启 Ubuntu 的运行环境 | `wsl.exe --terminate Ubuntu-24.04`，然后重新启动它 |
| 让全局资源配置重新加载 | `wsl.exe --shutdown`，然后重新启动需要的发行版 |
| 查看是否已经停止 | `wsl.exe --list --running` |

`--shutdown` 会结束所有运行中的发行版以及 WSL 2 虚拟机，也会影响依赖它的开发工具。若停止后又看到系统启动，检查还开着的 VS Code 远程窗口、终端和 Docker Desktop。`--unregister` 会删除发行版及其内部数据，排查重启问题时不要用它。完整选项见 [WSL 命令参考](https://learn.microsoft.com/en-us/windows/wsl/basic-commands)。
