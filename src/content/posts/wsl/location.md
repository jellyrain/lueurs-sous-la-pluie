---
title: WSL：把 Ubuntu 安装到指定磁盘
image: ./images/location-cover.webp
published: 2026-12-29
description: 在首次安装时选择 D 盘目录，通过发行版注册信息核对虚拟磁盘位置，区分新装与迁移。
tags: [WSL, Windows, Ubuntu]
category: WSL
slug: wsl/location
series: WSL 安装、开发与维护
seriesOrder: 3
showLicense: false
---

C 盘空间不多，打算把 Ubuntu 连同以后安装的软件都放在 D 盘。这里要选的是 **发行版虚拟磁盘的存放目录**。把终端起始目录改成 `D:\Projects`，或者在 Linux 中执行 `cd /mnt/d`，都只改变你正在访问的位置。

[按问题查阅 WSL 系列](../../../wsl/)

## 先区分新装和搬家

在 **PowerShell** 中查看已安装的发行版和当前 WSL 支持的安装选项。

```powershell
wsl.exe --list --verbose
wsl.exe --help
```

如果系统提示 WSL 尚未安装，用管理员 PowerShell 运行 `wsl.exe --install --no-distribution`，按提示重启，再以日常账户检查上面两项。

- 列表中已有准备保留的 Ubuntu，想连同软件和文件一起带走，直接走[备份与迁移](../backup/)。
- 尚未安装目标发行版，帮助中 `--install` 下有 `--location`，可以在安装时选择位置。
- 看不到选项时先执行 `wsl.exe --update`，重新打开终端核对。旧版 WSL 或旧式发行版安装包可能不支持指定目录。受限于旧版本时，可以在默认位置装好后导出到另一块盘，再用新名称导入。

下面以在线列表里的 `Ubuntu-24.04` 为例。选用一块始终在线的本机固定磁盘，给每个发行版单独留一个目录。不要把正在使用的虚拟磁盘放在云盘同步目录中。

## 检查目标位置

在 **PowerShell** 运行以下命令，检查 D 盘类型、剩余空间和目录占用情况。

```powershell
Get-Volume -DriveLetter D |
    Select-Object DriveLetter, DriveType, FileSystem, SizeRemaining
$target = 'D:\WSL\Ubuntu-24.04'
Test-Path -LiteralPath $target
wsl.exe --list --online
```

本例使用本机 NTFS 卷。`SizeRemaining` 的单位是字节。考虑将来的软件包、编译产物和备份，预留的空间应大于初始下载量。最后一条列出的 `NAME` 要包含目标名称。

若 `Test-Path` 返回 `True`，先查看目录内容。已有 `ext4.vhdx` 时尤其要停下来查明归属。以下命令给全新安装使用，保留原有文件，遇到重名就停止。

```powershell
$target = 'D:\WSL\Ubuntu-24.04'
if (Test-Path -LiteralPath $target) {
    throw "目标已存在，请另选一个未占用的目录"
}
New-Item -ItemType Directory -Path 'D:\WSL' -Force | Out-Null
wsl.exe --install -d Ubuntu-24.04 --location $target --version 2
```

首次启动按提示创建 Linux 用户，例如 `lin`。输入密码时没有回显。进入 **Ubuntu Bash** 后，执行下面两行，确认主目录和根文件系统。

```bash
cd ~ && pwd
df -hT /
```

主目录仍然是 `/home/lin`，根文件系统通常显示 `ext4`。Linux 看到的是虚拟磁盘内部的目录，所以路径里不会多出一个 `D:`。

## 从 Windows 核对真正的落盘位置

另开一个 **PowerShell** 标签页。先确认注册名和架构，再按该名字只读查询当前用户的 WSL 注册信息。这里使用微软[磁盘管理指南](https://learn.microsoft.com/en-us/windows/wsl/disk-space)给出的 `BasePath` 查找方法。

```powershell
wsl.exe -l -v
$name = 'Ubuntu-24.04'
$entry = Get-ChildItem 'HKCU:\Software\Microsoft\Windows\CurrentVersion\Lxss' |
    Where-Object { $_.GetValue('DistributionName') -eq $name }
if (-not $entry) { throw "当前账户下未找到 $name" }
$base = $entry.GetValue('BasePath')
$base
Get-ChildItem -LiteralPath $base -Filter '*.vhdx' |
    Select-Object FullName, Length
```

标准安装下应看到类似的路径，有的系统会在盘符前显示 `\\?\` 前缀。

```text
D:\WSL\Ubuntu-24.04
D:\WSL\Ubuntu-24.04\ext4.vhdx
```

`Length` 是 Windows 看到的文件长度，和 `df` 显示的文件系统总容量含义不同。虚拟磁盘会随写入增长。不要从资源管理器剪切这个文件，也不要修改注册表来“补上”路径。

现在可以在 Ubuntu 里把项目建在 `~/projects`，这些文件随发行版存放在 D 盘。直接写入 `/mnt/d/projects` 的内容则属于 Windows 目录，日后导出发行版时需要另外备份。安装参数可对照 [WSL 基本命令](https://learn.microsoft.com/en-us/windows/wsl/basic-commands)。
