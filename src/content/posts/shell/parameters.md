---
title: "Bash：读取参数与交互输入"
image: "./images/parameters-cover.webp"
published: 2026-12-01
description: "保留每个参数的边界，用 read 读取完整一行，再检查参数与输入状态。"
tags: ["Shell","Bash"]
category: "Shell"
slug: "shell/parameters"
series: "Bash 脚本与自动化"
seriesOrder: 3
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Shell/%E5%8F%98%E9%87%8F/"
---

脚本需要接收两个文件名，其中一个含空格；另一个参数又恰好是 `*.txt`。要保留调用者传入的原始参数边界，先理解位置参数，再决定怎样读取交互输入。

完整练习文件：[args.sh](/lueurs-sous-la-pluie/examples/linux-shell/args.sh)、[require-one.sh](/lueurs-sous-la-pluie/examples/linux-shell/require-one.sh)。

## 用完整脚本观察参数

保存为 `args.sh`：

```bash
#!/usr/bin/env bash
printf 'script=%s\n' "$0"
printf 'count=%d\n' "$#"
for item in "$@"; do
    printf 'item=<%s>\n' "$item"
done
```

运行：

```bash
bash args.sh 'reading notes.txt' '*.txt'
```

```text
script=args.sh
count=2
item=<reading notes.txt>
item=<*.txt>
```

| 参数 | 含义 |
| --- | --- |
| `$0` | 脚本或调用环境提供的名称，不保证是规范化绝对路径 |
| `$1` 到 `$9` | 前九个位置参数 |
| `${10}` | 第十个参数，花括号不能省略 |
| `$#` | 位置参数个数 |
| `"$@"` | 每个原参数各自形成一个参数 |
| `"$*"` | 将全部参数按 IFS 的首字符连接成一个字符串 |

`$10` 是 `$1` 后面加字符 `0`，不是第十个参数。函数内部的位置参数来自函数调用，和外层脚本的参数区分。

## 转发参数与 shift

```bash
show() {
    printf '<%s>\n' "$@"
}
show 'one item' two
```

函数转发时保留 `"$@"`；无位置参数时，它产生零个参数，而不是一个空字符串。若被调用的命令在零参数时仍有自己的默认行为，要按该命令语义判断。

`shift` 移除最前面的一个位置参数，后面的参数向前移动，`$0` 不变。执行前先检查 `$#`；超过当前个数的 shift 会失败。

## 在入口验证参数

保存为 `require-one.sh`：

```bash
#!/usr/bin/env bash
if (( $# != 1 )); then
    printf 'usage: %s FILE\n' "$0" >&2
    exit 2
fi
printf 'selected: %s\n' "$1"
```

```bash
bash require-one.sh 'reading notes.txt'
```

```text
selected: reading notes.txt
```

没有参数或给了多个参数时，脚本把用法写入标准错误并返回 `2`。先检查数量，也能避免启用未定义变量检查后，直接读取不存在的 `$1`。

## 读取完整一行

交互 Bash 中可以写：

```bash
if IFS= read -r -t 7 -p 'Name within 7 seconds: ' name; then
    printf 'name=<%s>\n' "$name"
else
    printf 'no complete input before EOF or timeout\n' >&2
fi
```

`IFS=` 避免按默认空白规则裁去首尾空白；`-r` 保留反斜杠本身。`-p` 和 `-t` 按 Bash 的 read 语义使用，不作为任意 sh 都支持的接口。

正常读到完整一行时状态为零；输入结束、超时等会返回非零。输入若没有末尾换行，变量中可能已有内容但 read 仍返回非零，处理文本文件时需要考虑这个边界，见[循环读取](/lueurs-sous-la-pluie/posts/shell/control/)。

## 输入数据与脚本代码分别传递

参数和 read 的结果是数据，不应拼成一条字符串再交给 `eval`。例如文件名只需作为 `command -- "$file"` 的参数传入，不需要重新让 Shell 解析一遍。

复杂命令行可以再按需求设计短选项、长选项和默认值；在此之前，先把数量、空值、参数边界与失败状态处理清楚。

参考：[Bash 特殊参数](https://www.gnu.org/software/bash/manual/html_node/Special-Parameters.html)、[Bash 内建命令](https://www.gnu.org/software/bash/manual/html_node/Bash-Builtins.html)。
