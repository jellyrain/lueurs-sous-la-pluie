---
title: WSL：用 VS Code 打开 Linux 项目
image: ./images/vscode-cover.webp
published: 2026-12-29
description: 从 Ubuntu 打开工作区，在集成终端和任务中核对解释器、工作目录与扩展运行位置。
tags: [WSL, VS Code, Ubuntu]
category: WSL
slug: wsl/vscode
series: WSL 安装、开发与维护
seriesOrder: 11
showLicense: false
---

VS Code 窗口在 Windows 桌面上，项目在 `/home/lin`，点一次运行却提示找不到 Python。先让程序亲自打印运行平台、解释器路径和当前目录，再比较终端、任务和运行按钮的结果。

[按问题查阅 WSL 系列](../../../wsl/)

## 在 Windows 安装界面，在 Ubuntu 准备工具

在 **Windows** 安装桌面版 [Visual Studio Code](https://code.visualstudio.com/)，安装时允许将程序加入 PATH。在扩展面板搜索并安装 Microsoft 发布的 **WSL** 扩展，标识为 `ms-vscode-remote.remote-wsl`。随后关闭旧终端，重新打开 Ubuntu。

在 **Ubuntu Bash** 中检查命令，并安装示例需要的 Python。`code` 应能从 Ubuntu 启动 Windows 端的编辑器，`python3` 则应位于 Linux 环境中。

```bash
sudo apt update
sudo apt install python3
type -a code
command -v python3
```

接下来建立一个全新的练习目录。若已有同名目录，请换一个名字，避免改动自己的项目。

```bash
mkdir -p ~/projects
mkdir ~/projects/wsl-window && cd ~/projects/wsl-window
pwd
```

确认结果类似 `/home/lin/projects/wsl-window`。在这个目录中创建 `where.py`，并让 VS Code 打开当前目录。

```bash
cat > where.py <<'PY'
import platform
import sys
from pathlib import Path

print("system:", platform.system())
print("python:", sys.executable)
print("cwd:", Path.cwd())
print("file:", Path(__file__).resolve())
PY
code .
```

首次连接时，WSL 扩展会在目标发行版准备 VS Code Server。等窗口左下角的远程标识显示 `WSL: Ubuntu-24.04`。若已经在 Windows 窗口打开过目录，可以按 `Ctrl+Shift+P`，执行 `WSL: Reopen Folder in WSL`。有多个发行版时也可通过 `WSL: Connect to WSL using Distro...` 先指定目标，再打开 Linux 路径。

## 用集成终端确认项目位置

选择“终端 → 新建终端”，在新开的 **Ubuntu Bash** 运行以下命令。

```bash
echo "$WSL_DISTRO_NAME"
python3 where.py
```

使用系统自带的 Python 时，示例输出如下。

```text
Ubuntu-24.04
system: Linux
python: /usr/bin/python3
cwd: /home/lin/projects/wsl-window
file: /home/lin/projects/wsl-window/where.py
```

`cwd` 是进程的工作目录，`file` 是脚本自身的位置。从上层目录执行 `python3 wsl-window/where.py` 时，文件没换，工作目录却变了。程序如果要读脚本旁边的文件，可以从 `Path(__file__).resolve().parent` 拼接路径。

## 给工作区添加可重复的运行任务

在 VS Code 的资源管理器里新建 `.vscode/tasks.json`。下面是这个练习目录的完整配置。应用到已有项目时，将任务对象加到现有 `tasks` 数组即可。

```json
{
  "version": "2.0.0",
  "tasks": [
    {
      "label": "检查 Python 运行位置",
      "type": "process",
      "command": "/usr/bin/python3",
      "args": ["${workspaceFolder}/where.py"],
      "options": {
        "cwd": "${workspaceFolder}"
      },
      "problemMatcher": []
    }
  ]
}
```

打开命令面板，执行 `Tasks: Run Task`，选择“检查 Python 运行位置”。`process` 任务直接启动程序，`cwd` 明确指定打开的工作区根目录。任务输出应与上面的 Python 四行输出一致。若脚本需要虚拟环境，任务里的 `command` 也要对应改为 `${workspaceFolder}/.venv/bin/python`，并先确认该解释器存在。

## 为什么运行按钮还会用错环境

任务使用了明确的可执行文件，编辑器右上角的运行按钮可能由语言扩展提供。打开扩展面板，在 WSL 分组检查 Microsoft Python 扩展是否已装到当前发行版。再执行 `Python: Select Interpreter`，选择目标解释器，重新运行 `where.py`，核对 `sys.executable`。

| 症状 | 可以验证的原因 |
| --- | --- |
| `code: command not found` | 在 PowerShell 用 `Get-Command code` 检查 PATH，再查 Ubuntu 的 `[interop]` 是否禁用了 Windows 路径追加 |
| 能看见 Linux 文件，远程标识却为空 | 窗口可能只是通过共享路径打开了文件，用命令面板重新连接 |
| 集成终端正常，任务找不到脚本 | 对照 `cwd`、工作区根目录和实际文件名，检查大小写 |
| 首次连接一直停在下载阶段 | 在“输出”面板查看 WSL 日志，检查代理、证书和磁盘空间 |

界面主题通常保留在 Windows 侧。需要读取项目依赖、启动语言服务器或调试器的扩展，应按提示安装到目标 WSL 环境。详细说明见 [VS Code 的 WSL 开发指南](https://code.visualstudio.com/docs/remote/wsl)和[任务配置](https://code.visualstudio.com/docs/debugtest/tasks)。
