---
title: "Bash：连接输入输出、重定向与管道"
image: "./images/streams-cover.webp"
published: 2026-12-01
description: "分清标准输出和错误输出，解释重定向顺序、管道退出状态和命令替换。"
tags: ["Shell","Bash"]
category: "Shell"
slug: "shell/streams"
series: "Bash 脚本与自动化"
seriesOrder: 7
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E5%91%BD%E4%BB%A4/"
---

命令的结果想存到文件，错误信息却希望保留在终端；两个命令还需要通过管道串起来。先分清三个标准通道，再讨论重定向顺序和失败状态。

## 标准输入、输出和错误

| 文件描述符 | 名称 | 常见用途 |
| --- | --- | --- |
| 0 | 标准输入 stdin | 接收数据 |
| 1 | 标准输出 stdout | 输出正常结果 |
| 2 | 标准错误 stderr | 输出诊断信息 |

在自己的练习目录运行：

```bash
mkdir -p "$HOME/linux-lab/streams"
cd "$HOME/linux-lab/streams"
{
    printf 'result\n'
    printf 'warning\n' >&2
} > result.txt 2> error.txt
cat result.txt
cat error.txt
```

依次看到 `result`、`warning`。`>` 创建或截断文件，`>>` 追加；`<` 从文件接入标准输入。`2>` 只处理标准错误。

重定向通常先由 Shell 打开文件，再启动命令。不要用 `sed ... file > file` 试图原地修改：读取之前文件就可能已被截断。需要保存转换结果时，先写临时文件，再按明确策略替换。

## 顺序决定描述符指向哪里

```bash
emit() {
    printf 'normal\n'
    printf 'problem\n' >&2
}
emit > combined.txt 2>&1
emit 2>&1 > normal.txt
```

第一条先让 stdout 指向文件，再让 stderr 复制该指向，两类输出都进入 `combined.txt`。第二条先让 stderr 指向当时的 stdout，再把 stdout 改到文件，错误输出仍去原来的输出位置。

`2>&1` 是复制描述符当前指向，不是把两个通道永久“绑在一起”。`/dev/null` 可以丢弃不需要的输出，但不要在排错时把错误全部丢掉再猜失败原因。

## 管道默认只连接标准输出

```bash
printf '%s\n' red blue red | sort | uniq -c
```

每一段把 stdout 交给后一段的 stdin。默认情况下，某段写到 stderr 的诊断不会自动进入下一段；Bash 的 `|&` 可合并相应输出，但它不是任意 sh 的通用语法，合并后还可能破坏下游预期的数据格式。

## 明确检查管道状态

在子环境中比较，避免改变交互 Shell 的选项：

```bash
(
    set +e
    set +o pipefail
    false | true
    printf 'default=%d\n' "$?"
    set -o pipefail
    false | true
    printf 'pipefail=%d\n' "$?"
)
```

```text
default=0
pipefail=1
```

Bash 默认取最后一段命令的状态；启用 `pipefail` 后，取从右往左第一个非零状态，全部成功才为零。不能把它概括为“返回第一条失败命令的状态”，也不要把该能力称为 Bash 独有；目标解释器是否支持仍须确认。

Bash 的 `PIPESTATUS` 数组还能提供刚刚结束的各段状态，但任何后续简单命令都可能覆盖它。需要保留时，紧接着执行 `statuses=("${PIPESTATUS[@]}")`，再读取保存的数组。

## 命令替换接收数据，不传回全部执行环境

```bash
value=$(printf 'one\n\n')
printf '<%s>\n' "$value"
```

```text
<one>
```

命令替换捕获 stdout，并删除末尾换行；stderr 不会自动加入结果。Bash 变量不能保存 NUL 字节，需要处理二进制或 NUL 分隔路径时，应通过文件或管道传递，而不是塞进变量。

管道里的循环还可能处于子环境，累计变量不一定回到外层。需要保留循环状态时，将文件直接重定向给循环，或在明确使用 Bash 时采用进程替换；不要把结果是否留下交给偶然的 Shell 配置。

## 用 here-document 提供固定输入

```bash
cat <<'EOF'
name=$USER
pattern=*.txt
EOF
```

引用分界符后，正文里的变量和命令替换等不会再展开，适合生成固定样例或配置片段。未引用分界符则允许相应展开，生成文件前应明确选择哪种行为。

参考：[Bash 重定向](https://www.gnu.org/software/bash/manual/html_node/Redirections.html)、[Bash 管道](https://www.gnu.org/software/bash/manual/html_node/Pipelines.html)、[Bash 命令替换](https://www.gnu.org/software/bash/manual/html_node/Command-Substitution.html)。
