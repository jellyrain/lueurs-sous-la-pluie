---
title: WSL：从错误信息定位故障
image: ./images/troubleshooting-cover.webp
published: 2026-12-29
description: 按安装、启动、登录和应用访问四个阶段收集证据，处理虚拟化错误、忘记密码、只读磁盘与端口冲突。
tags: [WSL, Windows, Ubuntu]
category: WSL
slug: wsl/troubleshooting
series: WSL 安装、开发与维护
seriesOrder: 15
showLicense: false
---

“WSL 打不开”可能指安装时下载不动、Ubuntu 无法启动、登录后立即退出，或者只是浏览器打不开开发页面。先找出最后一个成功的步骤。能执行 Linux 命令时，就可以把大部分安装问题排除在外。

[按问题查阅 WSL 系列](../../../wsl/)

## 做一次不改配置的检查

打开独立的 **PowerShell** 标签页，逐行运行。某一步失败就记下完整报错，不要只截最后一个错误码。

```powershell
wsl.exe --version
wsl.exe --status
wsl.exe --list --verbose
wsl.exe -d Ubuntu-24.04 --exec /bin/true
$LASTEXITCODE
wsl.exe -d Ubuntu-24.04 --exec id
```

第四行开始必须使用第三行实际列出的注册名。`/bin/true` 正常时没有输出，紧接着的退出码为 `0`。这条命令会按需启动发行版，绕开交互式 Bash 启动文件。

| 最后成功的一步 | 先查哪里 |
| --- | --- |
| Windows 能找到 `wsl.exe`，但提示尚未安装 | 安装 WSL 平台、重启是否完成 |
| 能列出在线发行版，本地列表却没有 Ubuntu | 下载、安装和首次初始化 |
| 本地列表有 Ubuntu，但执行 `/bin/true` 失败 | 注册名、虚拟化、虚拟磁盘和默认用户 |
| `id` 成功，打开交互终端却闪退 | 终端配置、启动目录、Shell 初始化脚本 |
| Bash 可用，只有某个应用失败 | 该应用的进程、文件权限、网络和环境变量 |

## 下载或启动阶段的报错

### 安装卡在 0%

先检查 `wsl.exe -l -v`。已有目标实例时尝试直接启动它。若尚未注册，在 **PowerShell** 用 `wsl.exe --list --online` 核对名称后，可以换下载渠道。

```powershell
wsl.exe --install --web-download -d Ubuntu-24.04
```

若连在线列表也取不到，先检查 Windows 的网络、代理与组织策略。此时 Ubuntu 尚未安装，修改 Linux 的 DNS 配置无法修复 Windows 下载失败。

### 0x80370102 或提示虚拟机无法启动

在任务管理器“性能 → CPU”查看虚拟化状态。然后在**管理员 PowerShell** 中只读查询虚拟机平台。

```powershell
Get-WindowsOptionalFeature -Online -FeatureName VirtualMachinePlatform |
    Select-Object FeatureName, State
```

`Disabled` 表示 Windows 功能没有开启。可按[平台安装步骤](../install/)完成配置并按提示重启。若功能开启但任务管理器显示虚拟化未启用，需要依据电脑厂商说明检查 UEFI 中的硬件虚拟化。对于虚拟机内的 Windows，还需确认外层允许嵌套虚拟化。不要通过删除 Ubuntu 来排查硬件条件。

### 提示找不到发行版或不识别新选项

`Ubuntu`、`Ubuntu-24.04` 与自定义导入名不能互换。用日常安装时的 Windows 账户重新运行 `wsl.exe --list --verbose`。若注册名正确而参数不受支持，用 `wsl.exe --help` 对照当前版本，必要时在允许更新的设备上执行 `wsl.exe --update`。微软的[故障排查页](https://learn.microsoft.com/en-us/windows/wsl/troubleshooting)列出了更多错误码及适用环境。

## 登录失败时分开测试用户与 Shell

先在 **PowerShell** 请求一个从主目录启动、跳过 Bash 个人配置的会话。

```powershell
wsl.exe -d Ubuntu-24.04 --cd '~' --exec /bin/bash --noprofile --norc -i
```

如果可以进入，在这个 **Ubuntu Bash** 中检查语法。某个文件不存在时直接跳过。

```bash
for file in ~/.bashrc ~/.bash_profile ~/.profile; do
    if [ -f "$file" ]; then
        printf 'checking %s\n' "$file"
        bash -n "$file"
    fi
done
```

只有检查提示，没有语法错误时，还要看最近加入的 `exit`、`exec`、失效的目录切换命令和自动激活环境的脚本。`bash -n` 不执行文件，发现不了所有运行时错误。先备份对应文件，再逐项撤回最近的修改，每次另开一个标签页验证，保留这个可用会话。

### 忘记了自己发行版的 sudo 密码

如果普通账户仍能进入，先运行 `whoami` 记下用户名。使用拥有该发行版的 Windows 账户，在 **PowerShell** 临时以 root 进入自己的 Ubuntu。

```powershell
wsl.exe -d Ubuntu-24.04 -u root --cd /
```

在 **Ubuntu 的 root Shell** 确认用户存在后再改密码。把 `lin` 换成自己的账户。若第一条没有结果，先核对名称和发行版。

```bash
getent passwd lin
passwd lin
exit
```

按提示输入两次新密码，输入过程没有回显。重新用普通用户登录，在 **Ubuntu Bash** 中清除本次 sudo 凭据缓存并验证。

```bash
whoami
sudo -k
sudo -v
```

若提示用户不在 sudoers 中，属于权限配置问题。若只有显式指定用户时才能进入，检查 [wsl.conf 的默认用户](../terminal/)。账户恢复可查微软的 [Linux 用户与密码说明](https://learn.microsoft.com/en-us/windows/wsl/setup/environment)。

## 文件写不进去，先看出错的是哪个盘

在 **Ubuntu Bash** 将 `path` 换成实际报错的父目录。不要先递归改权限。

```bash
path="$HOME"
id
ls -ld "$path"
findmnt -T "$path" -o TARGET,SOURCE,FSTYPE,OPTIONS
df -h "$path"
df -i "$path"
```

| 证据 | 处理方式 |
| --- | --- |
| `Permission denied`，挂载项可写 | 检查所有者、父目录的访问权限，Windows 盘还要查 Windows 权限 |
| `No space left on device` | 对照剩余容量和 inode，再确认 Windows 上承载 VHDX 的卷是否也满了 |
| 根目录挂载选项有独立的 `ro`，并出现 `Read-only file system` | 停止写入，保全数据，检查启动时的磁盘错误 |
| 只有 `/mnt/c` 下某个目录失败 | 检查 Windows 访问控制、文件占用和[挂载规则](../files/) |

根文件系统异常只读时，先尽可能保存可读数据和已有备份，核准目标 VHDX，再对照微软的[只读磁盘修复步骤](https://learn.microsoft.com/en-us/windows/wsl/disk-space)。设备名会变化，不能照搬别人的 `/dev/sdX`，也不要在已挂载读写的文件系统上直接跑修复。强制重新挂载后暂时能写，仍有可能在重启后丢失改动。

## 只有网页打不开

假设服务端口是 `8765`。在 **Ubuntu Bash** 先看监听者和响应，再从 Windows 请求同一地址。

```bash
sudo ss -ltnp 'sport = :8765'
curl --noproxy '*' -i --connect-timeout 3 http://127.0.0.1:8765/
```

在 **PowerShell** 中执行下面的对照请求。

```powershell
curl.exe --noproxy "*" -i --connect-timeout 3 http://127.0.0.1:8765/
```

两端都拒绝连接时先查服务进程。Ubuntu 有响应而 Windows 没有，转到[回环转发和网络模式](../network/)。如果已经收到 HTTP 404，记录请求路径和实际响应的程序。若 systemd 服务不断重启，按[单元日志](../systemd/)查第一条失败原因。

需要向别人求助时，提供 Windows 版本、WSL 版本、发行版名称、最短复现命令、退出码，以及最后一次正常使用后改过的设置。贴出日志前遮掉用户名、私有主机、令牌和代理凭据。不要把 `--unregister` 当成重启命令，它会删除发行版内部数据。
