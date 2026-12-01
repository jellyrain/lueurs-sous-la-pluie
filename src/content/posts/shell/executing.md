---
title: "Bash：选择解释器并运行脚本"
image: "./images/executing-cover.webp"
published: 2026-12-01
description: "比较显式执行、可执行脚本和 source，理解解释器、权限与当前环境。"
tags: ["Shell","Bash"]
category: "Shell"
slug: "shell/executing"
series: "Bash 脚本与自动化"
seriesOrder: 1
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Shell/Shell%E6%A6%82%E8%BF%B0/"
---

同一份脚本用 `bash demo.sh` 可以运行，换成 `sh demo.sh` 就报错；有时运行后变量没有留下，有时当前目录却被改变。区别在于谁解释脚本，以及它在哪个执行环境中运行。

完整练习文件：[hello.sh](/lueurs-sous-la-pluie/examples/linux-shell/hello.sh)、[environment.sh](/lueurs-sous-la-pluie/examples/linux-shell/environment.sh)。

## 先确认解释器

```bash
command -v bash
bash --version
```

本系列明确使用 Bash。`sh` 是一种调用接口，系统可能用 dash、Bash 或其他实现提供它；即使某台机器的 `/bin/sh` 指向 Bash，以 `sh` 名称启动也会改变部分行为，不能把两者混用。

遇到 `[[ ... ]]`、数组或 `source` 等 Bash 用法时，应使用 Bash 执行。需要可移植的 POSIX sh 脚本时，另按目标接口编写并验证，不能只把文件第一行改成 `#!/bin/sh`。

## 写出第一份脚本

创建个人练习目录：

```bash
mkdir -p "$HOME/linux-lab/bash"
cd "$HOME/linux-lab/bash"
```

保存为 `hello.sh`：

```bash
#!/usr/bin/env bash
printf 'hello, %s\n' "${1:-reader}"
```

第一行是 shebang，独占一行。`/usr/bin/env bash` 让 `env` 从 PATH 查找 Bash，前提是该 env 路径存在且 PATH 中能找到合适的 Bash；固定解释器路径则应先确认本机位置。

```bash
bash hello.sh 'new reader'
```

```text
hello, new reader
```

显式调用 Bash 时，文件需要能被读取，但不要求自身具有执行位；命令行中指定的解释器负责解析它，不由 shebang 再挑一次解释器。

## 直接执行与执行权限

```bash
chmod u+x hello.sh
./hello.sh
```

```text
hello, reader
```

直接执行时，系统根据可执行文件格式和 shebang 等规则启动相应解释器。`./` 明确表示当前目录中的路径；当前目录不一定包含在 PATH 中，所以只输入 `hello.sh` 不保证能找到文件。

文件以 Windows 换行保存时，shebang 中可能混入回车并导致解释器路径错误。出现 `bad interpreter` 时，除路径外也应检查换行格式，而不是先改成用另一个 Shell 执行。

## 子环境执行与当前环境加载

保存 `environment.sh`：

```bash
state=inside
printf 'in script: %s\n' "$state"
```

在 Bash 中比较：

```bash
state=outside
bash environment.sh
printf 'after bash: %s\n' "$state"
source ./environment.sh
printf 'after source: %s\n' "$state"
```

```text
in script: inside
after bash: outside
in script: inside
after source: inside
```

`bash environment.sh` 在新的 Bash 中运行，子进程不能直接改写父 Shell 的变量。`source` 在当前 Bash 中执行文件；`.` 是相应的另一种写法，例如 `. ./environment.sh`。

这也意味着加载文件中的 `cd`、函数定义、选项修改和 `exit` 都会作用于当前环境。加载配置和运行一个独立程序是不同目的，不能为了“变量留下来”就对任意脚本改用 source。

## 配置文件也有启动条件

Bash 登录 Shell、交互非登录 Shell和普通非交互脚本读取的配置不同。不能假定脚本会自动读取 `~/.bashrc`，也不能认为修改 `/etc/profile` 后 source 一次就会同步所有既有终端和服务。

脚本应显式接收参数、读取需要的配置，并声明必要环境；需要将值交给后续程序时，使用[环境变量](/lueurs-sous-la-pluie/posts/shell/variables/)。

参考：[Bash 启动文件](https://www.gnu.org/software/bash/manual/html_node/Bash-Startup-Files.html)、[Bash 执行环境](https://www.gnu.org/software/bash/manual/html_node/Command-Execution-Environment.html)。
