---
title: WSL：分清 .wslconfig 和 wsl.conf 的作用范围
image: ./images/configuration-cover.webp
published: 2026-12-29
description: 用主机名与处理器数量验证两层配置的生效范围，检查文件路径、重新加载和恢复原值。
tags: [WSL, Windows, Linux]
category: WSL
slug: wsl/configuration
series: WSL 安装、开发与维护
seriesOrder: 7
showLicense: false
---

想把 Ubuntu 的主机名改成 `rain-lab`，又希望编译时给 Windows 留几个处理器。两个设置都和 WSL 有关，放错文件却可能完全看不到变化。可以分别改一次，再从 Linux 里观察结果。

[按问题查阅 WSL 系列](../../../wsl/)

## 先确定配置影响谁

| 项目 | `.wslconfig` | `wsl.conf` |
| --- | --- | --- |
| 文件位置 | Windows 用户目录下的 `%UserProfile%\.wslconfig` | 每个发行版内部的 `/etc/wsl.conf` |
| 作用范围 | 当前 Windows 用户的 WSL 2 虚拟机 | 保存该文件的发行版 |
| 常见设置 | 内存、处理器、交换空间、网络模式 | 默认用户、主机名、自动挂载、互操作、systemd |
| 重新读取 | 完全关闭再启动 WSL 2 虚拟机 | 目标发行版彻底停止后再启动 |

两处都采用 INI 格式。全局文件名开头有点，中间没有点。Linux 文件名开头没有点，`wsl` 和 `conf` 中间有点。两份文件都可能还不存在。

## 只改 Ubuntu 的主机名

在 **Ubuntu Bash** 中记录原值。文件存在时把现有配置复制到带时间戳的备份，记下输出的备份路径。

```bash
hostname
if [ -f /etc/wsl.conf ]; then
    sudo cat /etc/wsl.conf
    sudo cp -av /etc/wsl.conf "/etc/wsl.conf.bak.$(date +%Y%m%d-%H%M%S)"
fi
sudoedit /etc/wsl.conf
```

在已有 `[network]` 段中修改或补上 `hostname`。如果找不到这个段落，追加下面两行。保留已有的 `[boot]` 和 `[user]` 等内容。

```ini
[network]
hostname=rain-lab
```

保存并退出编辑器。若此前手工关闭了 `generateHosts`，还要自行维护 `/etc/hosts` 中的本机名称解析，避免 `sudo` 报无法解析本机名。

关掉 Ubuntu 中的工作，保存其他窗口里的文件。在 **PowerShell** 运行以下命令。

```powershell
wsl.exe --terminate Ubuntu-24.04
wsl.exe -d Ubuntu-24.04 --exec hostname
```

预期输出 `rain-lab`。其他发行版仍使用自己的配置。若想恢复，改回记下的主机名，或者删除刚刚新增的 `hostname` 这一行，然后再停止、启动 Ubuntu。

## 改动所有 WSL 2 发行版共享的设置

下面假设 Windows 有至少 4 个逻辑处理器，先让 WSL 2 使用其中 2 个。在 **PowerShell** 检查硬件与文件位置。已存在的配置会备份，新安装则建立空文件。

```powershell
[Environment]::ProcessorCount
$config = Join-Path $env:USERPROFILE '.wslconfig'
if (Test-Path -LiteralPath $config) {
    $backup = "$config.bak-$(Get-Date -Format yyyyMMdd-HHmmss)"
    Copy-Item -LiteralPath $config -Destination $backup -PassThru
} else {
    New-Item -ItemType File -Path $config | Out-Null
}
notepad.exe $config
```

在 `[wsl2]` 下合并以下设置。同名键只保留一份。若原本已有 `processors`，先记下原值。

```ini
[wsl2]
processors=2
```

保存为 UTF-8 纯文本，关闭记事本。此时只关掉一个 Ubuntu 标签页可能还有后台进程。先保存所有发行版的工作，退出依赖 WSL 的应用，再在 **PowerShell** 检查文件名并重启。

```powershell
Get-ChildItem -LiteralPath $env:USERPROFILE -Force -Filter '.wslconfig*'
Get-Content -LiteralPath $config
wsl.exe --shutdown
wsl.exe -d Ubuntu-24.04 --exec getconf _NPROCESSORS_ONLN
```

最后一条通常返回 `2`。有第二个 WSL 2 发行版时，用它的名字再查一次，也会看到相同的虚拟处理器配置。如果只为试验，恢复原来的 `processors` 行或移除新增行，再执行 `wsl.exe --shutdown`。其他资源选项见[内存与交换空间](../resources/)。

## 设置没生效时先查哪一项

| 现象 | 先检查 |
| --- | --- |
| 记事本里有设置，读取的文件却为空 | 目录中是否另存了一份 `.wslconfig.txt` |
| 关闭窗口再打开仍是旧值 | 在重新启动前用 `wsl.exe --list --running` 查是否还在运行 |
| CPU 设置生效，主机名没变 | 是否编辑了另一个发行版的 `/etc/wsl.conf` |
| 改了 `[interop]` 以后找不到 `code` 或 `explorer.exe` | `appendWindowsPath=false` 会阻止自动加入 Windows 路径，`enabled=false` 会关闭启动 Windows 进程的能力 |
| 某个网络键始终不生效 | 核对 Windows 版本、`wsl.exe --version` 和该键所属段落 |

直接关闭最后一个 Shell 后，WSL 通常还需约 8 秒才完全停止。需要立即验证时，用与配置范围相符的停止命令更容易判断。完整的键、默认值和版本要求见微软的 [WSL 高级配置](https://learn.microsoft.com/en-us/windows/wsl/wsl-config)。
