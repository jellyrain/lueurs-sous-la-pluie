---
title: "awk：按记录与字段统计文本"
image: "./images/awk-cover.webp"
published: 2026-12-01
description: "用字段、条件、累加与格式化输出统计一份完整的数据文件。"
tags: ["Shell","文本处理"]
category: "Shell"
slug: "shell/awk"
series: "命令行文本处理"
seriesOrder: 4
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Shell/%E6%96%87%E6%9C%AC%E5%A4%84%E7%90%86/"
---

要统计成功记录的数量和字节总和，反复切列、再调用多个命令会越来越难读。awk 把输入分成记录和字段，适合在一次扫描里完成筛选、累加和格式化输出。

本篇使用常见 awk 语言能力，命令在 Bash 中调用；GNU 扩展会在[进阶脚本](/lueurs-sous-la-pluie/posts/shell/awk-programs/)中另行标注。数值格式示例按 C locale 展示，需要固定小数点时可以在命令前设置 `LC_ALL=C`。

## 先准备五条记录

```bash
mkdir -p "$HOME/linux-lab/awk"
cd "$HOME/linux-lab/awk"
printf '%s\t%s\t%d\n' \
    alice ok 120 \
    bob fail 0 \
    alice ok 80 \
    carol ok 200 \
    bob ok 50 > visits.tsv
```

每行依次为用户名、状态、字节数，字段用真正的 Tab 分隔。

## 模式决定何时执行动作

```bash
awk -F '\t' '$2 == "ok" { print $1, $3 }' visits.tsv
```

```text
alice 120
alice 80
carol 200
bob 50
```

`-F` 设置输入字段分隔符。`$0` 是整条记录，`$1`、`$2` 等是字段，`NF` 是字段数，`$NF` 是最后一个字段，`$(NF-1)` 是倒数第二个字段。

awk 程序用单引号包住，避免 Shell 提前展开其中的 `$1` 等。省略模式时对每条记录执行动作；省略动作时，匹配记录通常执行默认打印。刚入门时把条件与 `{ ... }` 写完整，更容易看清发生了什么。

## 默认分隔与明确分隔

默认 `FS=" "` 有特殊含义：连续空白按一组处理，并忽略相关边界空白。它不等同于“仅一个普通空格字符”。有空字段的 Tab 数据应明确使用 `-F '\t'`，复杂 CSV 则需要支持其引号、转义规则的解析器。

输出分隔由 OFS 控制：

```bash
awk -F '\t' -v OFS=' | ' '{ print $1, $3 }' visits.tsv
```

例如第一条输出 `alice | 120`。`print $1, $3` 在表达式之间添加 OFS，`print $1 $3` 则直接连接字符串，两者不同。

## 一次扫描完成筛选与统计

```bash
awk -F '\t' '
    $2 == "ok" { count++; bytes += $3 }
    END {
        printf "count=%d bytes=%d average=%.2f\n", \
            count, bytes, count ? bytes / count : 0
    }
' visits.tsv
```

```text
count=4 bytes=450 average=112.50
```

`BEGIN` 在常规输入处理前运行，`END` 在输入结束后运行。空文件也可能执行 END，因此除法先判断分母。真实数据应验证字段格式，不能把任意字符串强制加零就当作完成了数值校验。

## 理解常用内建变量

| 变量 | 作用 |
| --- | --- |
| FS / OFS | 输入 / 输出字段分隔符 |
| RS / ORS | 输入 / 输出记录分隔符 |
| NF | 当前记录字段数 |
| NR | 本次处理累计记录数 |
| FNR | 当前文件内的记录数，切换文件时重新计数 |
| FILENAME | 当前输入文件名 |
| ARGC / ARGV | 命令行参数相关数量与数组 |

例如 `awk '{print FILENAME, FNR, NR}' visits.tsv visits.tsv` 第二次读入文件时，FNR 回到 1，NR 继续累计。默认 RS 是换行；改变 RS 后，原换行不保证仍是记录边界，不能将它理解为“又加了一种额外分隔”。

## printf 显式控制格式

```bash
awk 'BEGIN { printf "%c %s %.2f\n", 65, "ok", 3 / 2 }'
```

```text
A ok 1.50
```

awk 的 `%c` 对数值输出对应字符，对字符串使用首字符，不是“打印字符的 ASCII 编号”。`printf` 不自动添加换行，`print` 则按 ORS 结束输出。

`%d` 表示整数，`%f` 表示小数，`%s` 表示字符串，`%%` 输出字面百分号。宽度是最小显示宽度，不会自动截断更长字符串；`%-12s` 左对齐，`%8.2f` 设置宽度和小数位。

## 把 Shell 数据作为变量传入

```bash
minimum=100
awk -F '\t' -v minimum="$minimum" '$3 >= minimum { print $1, $3 }' visits.tsv
```

`-v` 在 BEGIN 之前建立变量。写成 `awk '程序' minimum=100 文件` 时，赋值发生在对应文件处理位置，不能假定 BEGIN 已经看到相同值。

比较条件可以用 `&&`、`||`、`!`，模式匹配用 `~` 和 `!~`，例如 `$1 ~ /^a/`。awk 的表达式和 Shell 条件语法不同，不在里面套用 `[ ... ]`。

参考：[GNU awk 用户指南](https://www.gnu.org/software/gawk/manual/gawk.html)、[awk POSIX 规范](https://pubs.opengroup.org/onlinepubs/9799919799/utilities/awk.html)。
