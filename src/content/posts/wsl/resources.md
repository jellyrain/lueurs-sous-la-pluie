---
title: WSL：调整内存、处理器与交换空间
image: ./images/resources-cover.webp
published: 2026-12-29
description: 记录 Windows 和 Linux 的资源用量，给 WSL 2 设置上限，复核可用内存、逻辑处理器和交换空间。
tags: [WSL, Windows, Linux]
category: WSL
slug: wsl/resources
series: WSL 安装、开发与维护
seriesOrder: 10
showLicense: false
---

项目一编译，Windows 上的视频会议就开始卡顿。打开任务管理器，`VmmemWSL` 又占了不少内存。要判断该调什么，先记录空闲时和编译时的数据，看看是并行任务过多、内存不足，还是 Linux 在利用空闲内存缓存文件。

[按问题查阅 WSL 系列](../../../wsl/)

## 先量一下机器有多少资源

在 **PowerShell** 中查看逻辑处理器数和 Windows 可见的物理内存。

```powershell
$os = Get-CimInstance Win32_OperatingSystem
[pscustomobject]@{
    LogicalProcessors = [Environment]::ProcessorCount
    TotalGiB = [math]::Round($os.TotalVisibleMemorySize / 1MB, 1)
    FreeGiB = [math]::Round($os.FreePhysicalMemory / 1MB, 1)
}
wsl.exe --list --verbose
```

这两个 CIM 内存字段以 KiB 为单位，所以除以 `1MB` 所代表的数值 1048576 后得到 GiB。例子假设电脑大约有 16 GiB 内存、8 个逻辑处理器，Ubuntu 采用 WSL 2。

打开 **Ubuntu Bash**，在编译前后各运行一次下面的命令。用第二个窗口可以在编译期间观察。

```bash
getconf _NPROCESSORS_ONLN
free -h
swapon --show
ps -eo pid,comm,rss --sort=-rss | head
vmstat 1 5
```

| 观察项 | 怎么看 |
| --- | --- |
| `free` 的 `available` | 估计在不发生交换的情况下还能供新程序使用的内存，包含可回收部分 |
| `buff/cache` | Linux 用于缓冲和缓存的空间，这一列很大时也可能仍有不少可用内存 |
| `ps` 的 `RSS` | 每个进程的驻留内存，单位为 KiB，进程共享的页面可能重复计数 |
| `vmstat` 的 `si`、`so` | 忽略第一行累计统计，观察接下来几秒是否持续从交换区读入或写出 |
| `vmstat` 的 `r`、`id` | 等待运行的任务多且 CPU 空闲比例长期很低时，考虑减少并行任务 |

例如 `free` 只剩几百 MiB，但 `available` 仍有 3 GiB，交换活动也很少，可以先观察构建耗时。若 `available` 接近耗尽、交换持续繁忙，继续压低内存上限可能会让构建更慢。

## 给 Windows 留出余量

`.wslconfig` 的配置由当前用户的 WSL 2 发行版共享。Ubuntu 和 Debian 同时运行时，两者一起使用这个额度。使用 WSL 2 后端的 Docker Desktop 也要计入预算。

在 **PowerShell** 检查原文件并保留一份副本。

```powershell
$path = Join-Path $env:USERPROFILE '.wslconfig'
if (Test-Path -LiteralPath $path) {
    Get-Content -LiteralPath $path
    Copy-Item -LiteralPath $path -Destination "$path.$(Get-Date -Format yyyyMMdd-HHmmss).bak"
} else {
    New-Item -ItemType File -Path $path | Out-Null
}
notepad.exe $path
```

给上述示例机器设置一个试验值。已有 `[wsl2]` 段时只修改其中的键，其他选项原样保留。

```ini
[wsl2]
memory=6GB
processors=4
swap=2GB
```

- `memory` 限制虚拟机可用内存的上限。启动时按需要使用，Windows 端看到的进程占用也会包含虚拟化开销。
- `processors` 是提供给虚拟机的逻辑处理器数量。Windows 仍由调度器分配 CPU 时间，并没有独占保留下来的四个物理核心。
- `swap` 使用磁盘容纳换出的页面。`swap=0` 可禁用这块交换空间，内存紧张时进程被终止的风险会增加。

微软列出的默认内存上限为 Windows 内存的 50%，处理器默认为全部逻辑处理器。对只有 8 GiB 内存的机器，照抄 `6GB` 反而可能放宽原有限制。各设置的默认值与单位见 [WSL 全局配置](https://learn.microsoft.com/en-us/windows/wsl/wsl-config)。

## 重启后复核

先结束构建，保存所有发行版的工作，关闭远程编辑器和 Docker Desktop。在 **PowerShell** 中执行以下命令。

```powershell
wsl.exe --shutdown
wsl.exe -d Ubuntu-24.04 --exec getconf _NPROCESSORS_ONLN
wsl.exe -d Ubuntu-24.04 --exec free -h
wsl.exe -d Ubuntu-24.04 --exec swapon --show
```

正常情况下第一项显示 `4`，`Mem` 总量略低于 6 GiB，`Swap` 总量在没有额外交换设备时约为 2 GiB。若完全没变化，回到[配置文件的生效范围](../configuration/)检查文件名、段落和架构。

### 用同一项工作比较前后结果

在相同的项目状态下重跑构建，记录总时长、Windows 操作是否流畅、`available` 最低值和交换活动。使用 Make 的项目还可以先用 `make -j2` 试一次，观察降低单个任务的并行度是否已经足够。

若构建突然只留下 `Killed`，在 **Ubuntu Bash** 查看内核记录。

```bash
sudo dmesg | grep -iE 'out of memory|oom-kill|killed process' | tail -n 10
```

根据时间和进程名确认是否发生了内存不足。没有匹配记录时还要查应用退出码、容器限额和构建日志。需要撤销试验时，恢复三个键的旧值，原先没有的键可以删除，保留其他配置并再次完整关闭 WSL。
