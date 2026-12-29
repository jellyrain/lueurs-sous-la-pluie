---
title: WSL：备份、恢复与迁移发行版
image: ./images/backup-cover.webp
published: 2026-12-29
description: 导出 Ubuntu，在另一块磁盘用新名称恢复，核对用户和文件，再判断是否需要移动或压缩虚拟磁盘。
tags: [WSL, Windows, Ubuntu]
category: WSL
slug: wsl/backup
series: WSL 安装、开发与维护
seriesOrder: 14
showLicense: false
---

Ubuntu 已经装了编译器，主目录里还有没提交的代码。现在想把它从 C 盘搬到 D 盘，同时收回删掉构建缓存后仍被占用的空间。先把备份、迁移和压缩分开处理，任何一步失败时，都应该还能回到原来的环境。

[按问题查阅 WSL 系列](../../../wsl/)

| 目的 | 可选做法 | 结果 |
| --- | --- | --- |
| 留一份可恢复的副本 | `--export` 到 tar，再用新名称 `--import` | 保留原实例，多一份独立的文件系统 |
| 同一台电脑上保留注册名换盘 | 本机支持时用 `--manage … --move` | 原实例改变存放目录 |
| Linux 已删文件，Windows 占用仍大 | 本机支持时用 `--manage … --compact` | 尝试释放虚拟磁盘中可回收的空间 |

下面假定源发行版叫 `Ubuntu-24.04`，Linux 账户叫 `lin`，备份放在 E 盘，恢复位置选 D 盘。先把这些值替换成自己的。备份与工作副本最好放在不同的物理设备上。

## 先确定哪些数据需要另存

在 **Ubuntu Bash** 中看根文件系统、主目录和外部挂载。再生成一个内容唯一的小文件，记下它的绝对路径和摘要，之后用来检验恢复结果。

```bash
whoami
df -hT /
findmnt -T "$HOME"
marker=$(mktemp "$HOME/restore-check.XXXXXX")
date -u +%FT%TZ > "$marker"
sha256sum "$marker"
```

普通 tar 导出保存发行版自身的文件系统。`/mnt/c`、`/mnt/d` 下的 Windows 文件、另行挂载的数据盘、Windows 用户目录中的 `.wslconfig` 与 Terminal 设置要单独保存。Docker Desktop 管理的命名卷也有各自的备份流程。

数据库要先按产品要求生成一致性备份，并正常停服。保存编辑器内容，结束写文件的进程，退出连接该发行版的窗口。导出文件可能包含 SSH 私钥、令牌和历史记录，应选择只有授权人员能访问的存储位置并妥善加密。

## 停止写入并导出

在同一个普通 **PowerShell** 窗口里执行本节和下一节。先查注册名和磁盘余量，确认 E 盘能够容纳导出文件，D 盘还能放下一套解包后的系统。

```powershell
wsl.exe --list --verbose
Get-PSDrive -Name D,E | Select-Object Name, Free
$source = 'Ubuntu-24.04'
$dir = 'E:\WSL-Backups'
New-Item -ItemType Directory -Path $dir -Force | Out-Null
$tar = Join-Path $dir "$source-$(Get-Date -Format yyyyMMdd-HHmmss).tar"
if (Test-Path -LiteralPath $tar) { throw '备份文件已存在' }
wsl.exe --terminate $source
wsl.exe --list --running
```

确认列表里没有源发行版。若它被自动拉起，先关掉相关工具。确认已停止后再运行导出。

```powershell
wsl.exe --export $source $tar
if ($LASTEXITCODE -ne 0) { throw '导出失败，请保留原系统并检查可用空间' }
Get-Item -LiteralPath $tar | Select-Object FullName, Length
Get-FileHash -LiteralPath $tar -Algorithm SHA256
```

把文件名和摘要保存在独立的备份记录中。将来复制到另一台电脑，可以重新算一遍摘要。相同的摘要只能说明拿到的归档内容相同，能否恢复还需要实际导入。

## 用新名字恢复，先不改默认值

导入的副本会带上源系统里的服务配置、凭据和定时任务。若它们会向外发送数据、处理队列或连接生产数据库，应先在隔离的测试环境安排恢复验证，避免启动副本触发真实业务。普通本地练习环境也应让原实例保持停止，防止端口冲突。

在 **PowerShell** 中确认 `Ubuntu-Restore` 未被占用，目标路径是全新的目录。换了窗口时先把 `$tar` 设为上一步得到的完整文件路径。

```powershell
wsl.exe --list --verbose
$copy = 'Ubuntu-Restore'
$target = 'D:\WSL\Ubuntu-Restore'
if (Test-Path -LiteralPath $target) { throw '请另选空闲路径' }
New-Item -ItemType Directory -Path 'D:\WSL' -Force | Out-Null
wsl.exe --import $copy $target $tar --version 2
if ($LASTEXITCODE -ne 0) { throw '导入失败，请勿继续切换' }
wsl.exe --list --verbose
wsl.exe -d $copy -u lin --cd '~'
```

现在进入的是恢复副本。在 **Ubuntu Bash** 中运行下面的命令。若有多个校验文件，只将之前记下的文件名和摘要作为本次依据。

```bash
echo "$WSL_DISTRO_NAME"
whoami
pwd
sha256sum ~/restore-check.*
grep '^VERSION_ID=' /etc/os-release
```

应该看到 `Ubuntu-Restore`、`lin`、`/home/lin`，同名文件的摘要与源系统一致。还要检查自己关心的仓库，例如在项目目录执行 `git status --short`，对照未提交文件，并实际跑一次常用的构建或查询。

输入 `exit` 回到 **PowerShell**，再执行 `wsl.exe -d Ubuntu-Restore --exec whoami`。如果默认进入 root，根据[默认用户设置](../terminal/)修正副本里的 `/etc/wsl.conf`。通过 `-u lin` 能进入普通账户，并不能证明默认登录用户已经设对。

### 打算长期使用副本

确认数据和工具正常后，用 `wsl.exe --set-default Ubuntu-Restore` 切换默认值，同时调整 Terminal、VS Code 和 Docker Desktop 中固定指定的发行版名称。此后两份系统各自写入，别在两边同时维护同一项目。要退回原系统，先保存新增数据，再将默认值改回 `Ubuntu-24.04`。

保留原实例期间它仍占用原盘空间。`wsl.exe --unregister` 会永久删除指定实例的文件系统，**不能用它测试备份是否成功**。只有已经验证恢复、另有可靠备份并确定不再需要原数据时，才考虑清理旧实例。

### 希望保留原来的注册名

这是另一条迁移路线。原系统已经备份，且希望仍使用 `Ubuntu-24.04` 时，在 **PowerShell** 查 `wsl.exe --help`。只有 `--manage` 明确列出 `--move` 才使用以下命令。移动前保存工作并停止试恢复副本，目标目录不要与试恢复目录重合。

```powershell
$dest = 'D:\WSL\Ubuntu-24.04'
if (Test-Path -LiteralPath $dest) { throw '迁移目标已存在' }
wsl.exe --terminate Ubuntu-24.04
wsl.exe --manage Ubuntu-24.04 --move $dest
if ($LASTEXITCODE -ne 0) { throw '迁移未完成，请先核对原路径和注册信息' }
wsl.exe -d Ubuntu-24.04 --exec whoami
```

完成后按[核对虚拟磁盘位置](../location/)读取 `BasePath`，再检查校验文件。不要自行剪切 `ext4.vhdx`。

## 删掉文件后 Windows 空间没回来

Linux 在虚拟磁盘里面管理 ext4 的空闲块。删掉 10 GiB 文件后，`df -h /` 可能立刻多出 10 GiB 可用空间，Windows 上动态扩展的 VHDX 却没有立即变小。

先在 **Ubuntu Bash** 用 `df -h /` 和 `du -xhd1 "$HOME" | sort -h` 检查实际占用。若根文件系统本身还满着，应先清理确认不再需要的数据。虚拟磁盘压缩无法替你删除仍在使用的文件。

已有可恢复的备份，且本机 `wsl.exe --help` 在 `--manage` 下提供 `--compact` 时，可以进行离线回收。退出 Docker Desktop、编辑器和所有发行版，保存工作后在 **PowerShell** 操作。示例假设目标仍叫 `Ubuntu-24.04` 且在 D 盘。

```powershell
wsl.exe --shutdown
$before = (Get-PSDrive -Name D).Free
wsl.exe --manage Ubuntu-24.04 --compact
if ($LASTEXITCODE -ne 0) { throw '压缩失败，先检查工具版本与磁盘状态' }
$after = (Get-PSDrive -Name D).Free
[math]::Round(($after - $before) / 1GB, 2)
wsl.exe -d Ubuntu-24.04 --exec df -h /
```

输出的数字是 Windows 卷空闲空间的变化量，单位为 GiB。其他程序也可能写入同一块盘，回收量没有固定保证。旧版缺少该选项时，可以采用前面的导出、新目录导入和验证流程，在评估旧实例去留后再回收空间。`--resize` 用于调整容量，不要把缩小容量当成日常压缩办法。

导出和导入可查 [WSL 基本命令](https://learn.microsoft.com/en-us/windows/wsl/basic-commands)，磁盘结构见[微软磁盘管理指南](https://learn.microsoft.com/en-us/windows/wsl/disk-space)。不同版本的管理选项有差异，可对照 [WSL 项目命令帮助](https://github.com/microsoft/WSL/blob/master/localization/strings/en-US/Resources.resw)与本机输出。
