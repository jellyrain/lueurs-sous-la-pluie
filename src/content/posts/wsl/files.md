---
title: WSL：在 Windows 和 Linux 之间读写文件
image: ./images/files-cover.webp
published: 2026-12-29
description: 从两边读写同一份文本，处理带空格的路径、文件权限和换行符，选择项目目录。
tags: [WSL, Windows, Linux]
category: WSL
slug: wsl/files
series: WSL 安装、开发与维护
seriesOrder: 6
showLicense: false
---

从 Windows 下载了一份带空格的文件，想在 Ubuntu 里处理，处理完还要交给 Windows 应用打开。先弄清文件在哪个文件系统，再决定是两端直接访问，还是给 Linux 项目留一份独立副本。

[按问题查阅 WSL 系列](../../../wsl/)

## 在 Windows 创建文件，从 Linux 读出来

下面用一个新的临时工作目录，避免覆盖已有笔记。在 **PowerShell** 中执行，记下最后两行输出。

```powershell
$folder = Join-Path $env:USERPROFILE ('WSL Notes ' + [guid]::NewGuid().ToString('N').Substring(0,6))
New-Item -ItemType Directory -Path $folder | Out-Null
$file = Join-Path $folder 'daily log.txt'
[IO.File]::WriteAllText($file, "morning" + [char]10)
$file
wsl.exe -d Ubuntu-24.04 --exec wslpath -u "$file"
```

假设 Windows 用户目录是 `C:\Users\Lin`，可能得到下面一对路径。

```text
C:\Users\Lin\WSL Notes 8cb735\daily log.txt
/mnt/c/Users/Lin/WSL Notes 8cb735/daily log.txt
```

`wslpath -u` 将 Windows 路径换算成 Linux 路径。若 Windows 用户目录改到了其他盘，或配置过自动挂载根目录，以实际输出为准。

打开 **Ubuntu Bash**，将第一行引号里的内容换成刚得到的第二条路径。变量展开时也要保留双引号，否则空格会把路径拆成多个参数。

```bash
file='/mnt/c/Users/Lin/WSL Notes 8cb735/daily log.txt'
cat "$file"
printf 'evening\n' >> "$file"
wslpath -w "$file"
```

第一次 `cat` 应输出 `morning`，最后一条则把名字换回 Windows 格式。回到刚才保留了变量的 **PowerShell** 窗口，执行 `Get-Content -LiteralPath $file`。

```text
morning
evening
```

两个系统看到同一份内容。重复运行追加命令会多出一行 `evening`。如果 Windows 应用正打开文件，保存之前先让它重新加载，避免用旧内容覆盖更新。

## 从资源管理器进入 Linux 主目录

在刚才的 **Ubuntu Bash** 中，保留 `$file` 变量，把这份笔记复制到一个新建的 Linux 目录。

```bash
mkdir -p ~/projects
work=$(mktemp -d "$HOME/projects/notes.XXXXXX")
cp -- "$file" "$work/notes.txt"
cd "$work" && pwd
explorer.exe .
```

最后的点表示当前目录。资源管理器会打开对应的 Linux 文件夹。也可以在地址栏直接输入下面的路径，把注册名和用户名换成自己的。

```text
\\wsl.localhost\Ubuntu-24.04\home\lin\projects
```

现在修改 `notes.txt` 不会再改变 Windows 原件。需要长期协作时，先约定哪份文件是工作副本。不要到发行版的应用数据目录里寻找并编辑内部文件，使用 WSL 提供的共享路径即可。

## 项目应该放在哪边

| 主要操作 | 推荐位置 | 原因 |
| --- | --- | --- |
| Ubuntu 中运行 Git、包管理器、编译器 | `~/projects` | 大量小文件读写留在 Linux 文件系统，权限和软链接按 Linux 规则处理 |
| Windows 程序主导编辑和构建 | `C:\Projects` 等 Windows 目录 | Windows 工具可以直接访问，Linux 可用 `/mnt/c/Projects` 读取 |
| 只需要偶尔交换报表、截图或日志 | 指定一个 Windows 共享目录 | 只交换输入和最终结果，避免两端共用依赖目录 |

例如 VS Code 界面在 Windows，终端与构建任务运行在 WSL，主要读写仍来自 Linux。可以把项目放在 `~/projects`，再按 [VS Code 远程开发](../vscode/)打开。

## 能看到文件却执行不了

先在 **Ubuntu Bash** 做一个可重复的换行实验。下面的文件留在单独的临时目录中。

```bash
testdir=$(mktemp -d)
printf '#!/bin/sh\r\necho ready\r\n' > "$testdir/check.sh"
sed -n '1,2l' "$testdir/check.sh"
```

行尾出现的 `\r` 是回车字符，`$` 是 `sed` 用来标记行尾的符号。

```text
#!/bin/sh\r$
echo ready\r$
```

内核直接执行脚本时，第一行多出的回车可能被读成解释器路径的一部分。对这份已确认的文本脚本去掉行尾回车，再给所有者执行权限。

```bash
sed -i 's/\r$//' "$testdir/check.sh"
chmod u+x "$testdir/check.sh"
"$testdir/check.sh"
```

输出应为 `ready`。换行、执行位和文件访问权限是三件事。若出问题的是 `/mnt/c` 上的文件，用 `ls -l` 和 `findmnt -T "$file"` 看挂载情况，再检查 Windows 账户有没有写权限。DrvFS 默认不启用 Linux 权限元数据，即使启用也不能越过 Windows 访问控制。详见微软的[文件系统互操作](https://learn.microsoft.com/en-us/windows/wsl/filesystems)和[文件权限说明](https://learn.microsoft.com/en-us/windows/wsl/file-permissions)。
