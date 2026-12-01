---
title: "Bash：用判断与循环处理一组文件"
image: "./images/control-cover.webp"
published: 2026-12-01
description: "用 if、case、for 和逐行读取构造清楚的分支与循环，保留文件名边界。"
tags: ["Shell","Bash"]
category: "Shell"
slug: "shell/control"
series: "Bash 脚本与自动化"
seriesOrder: 5
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Shell/%E6%B5%81%E7%A8%8B%E6%8E%A7%E5%88%B6/"
---

批量处理文件时，判断决定处理哪一类，循环决定重复多少次。最重要的不是缩短语句，而是保留文件名和输入数据的边界，并为“没有结果”安排清楚的行为。

完整练习文件：[list-notes.sh](/lueurs-sous-la-pluie/examples/linux-shell/list-notes.sh)。

## if 判断的是命令的退出状态

```bash
file='notes.txt'
if [[ -f "$file" ]]; then
    printf 'regular file exists\n'
else
    printf 'not a regular file\n'
fi
```

Bash 的 `[[ ... ]]` 提供条件语法，不对普通变量展开再做分词和文件名展开。`[ ... ]` 则是另一种命令形式，需要按参数规则引用变量，并在 `[`、条件、`]` 之间保留空格。

| 条件 | 判断对象 |
| --- | --- |
| `[[ -e "$path" ]]` | 路径指向的对象是否存在 |
| `[[ -f "$path" ]]` | 是否为普通文件，通常跟随符号链接 |
| `[[ -d "$path" ]]` | 是否为目录 |
| `[[ -L "$path" ]]` | 是否为符号链接本身，包括悬空链接 |
| `[[ -r "$path" ]]` | 按当前条件测试可读性，不保证之后打开一定成功 |
| `[[ -n "$text" ]]` | 字符串是否非空 |

数值比较可用 `(( count > 0 ))`，或 `[ "$count" -gt 0 ]`。先验证外部输入再参与数值运算；不要把 `[ "$count" > 0 ]` 当作同一种整数比较。

## case 按模式选择分支

```bash
mode=preview
case "$mode" in
    preview|check) printf 'inspect only\n' ;;
    apply) printf 'apply requested\n' ;;
    *) printf 'unknown mode\n' >&2 ;;
esac
```

这里的 `|` 分隔候选模式，`;;` 结束该分支。模式是 Shell 模式，不是正则；括号和分号均使用 ASCII 字符。

## 用 for 处理文件名列表

保存为 `list-notes.sh`：

```bash
#!/usr/bin/env bash
if (( $# != 1 )) || [[ ! -d "$1" ]]; then
    printf 'usage: %s DIRECTORY\n' "$0" >&2
    exit 2
fi
shopt -s nullglob
count=0
for file in "$1"/*.txt; do
    [[ -f "$file" ]] || continue
    printf 'file=<%s>\n' "$file"
    count=$((count + 1))
done
printf 'count=%d\n' "$count"
```

准备并运行：

```bash
mkdir -p sample-notes
printf 'one\n' > 'sample-notes/first note.txt'
printf 'two\n' > sample-notes/second.txt
bash list-notes.sh sample-notes
```

预期列出两个完整路径，最后输出 `count=2`。`nullglob` 让没有匹配的模式展开为空列表；它在脚本子进程中设置，不会修改调用者的交互 Shell。

不要使用 `for file in $(ls ...)` 来解析文件名。通配符展开可以直接形成参数列表；需要递归选择时，考虑 `find -exec` 或经过明确分隔设计的接口。

## while 读取每一行，包括没有换行的末行

```bash
while IFS= read -r line || [[ -n "$line" ]]; do
    printf '<%s>\n' "$line"
done < input.txt
```

`IFS=` 保留首尾空白，`-r` 保留反斜杠。`read` 在末尾没有换行时可能已经取得内容，却返回非零；右侧条件让这最后一段仍被处理。

重定向直接接到 while，循环在当前 Bash 环境中运行。`cat input.txt | while ...` 则在 Bash 默认管道行为下常让循环进入子环境，循环中累计的变量未必留到管道之后。

## 数值循环与提前结束

```bash
sum=0
for ((i = 1; i <= 100; i++)); do
    sum=$((sum + i))
done
printf '%d\n' "$sum"
```

```text
5050
```

`break` 结束当前循环，`continue` 跳到下一轮。`{1..100}` 是 Bash 等 Shell 的花括号展开，发生在变量展开之前，不能用 `{1..$limit}` 生成动态整数范围；动态边界用算术循环更清楚。

`a && b || c` 也不总等价于 if/else：当 a 成功、b 失败时，c 仍会执行。遇到需要区分步骤失败原因的逻辑，直接写清楚分支。

参考：[Bash 条件与循环](https://www.gnu.org/software/bash/manual/html_node/Conditional-Constructs.html)、[Bash 循环结构](https://www.gnu.org/software/bash/manual/html_node/Looping-Constructs.html)。
