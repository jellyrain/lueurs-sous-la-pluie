---
title: "Bash：展开字符串、数组与整数表达式"
image: "./images/expansions-cover.webp"
published: 2026-12-01
description: "通过具体结果理解参数替换、默认值、数组和整数运算。"
tags: ["Shell","Bash"]
category: "Shell"
slug: "shell/expansions"
series: "Bash 脚本与自动化"
seriesOrder: 4
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Shell/%E5%8F%98%E9%87%8F/"
---

从路径中取得文件名、为空值提供默认参数、计算整数总和，常常不需要启动额外程序。Bash 的参数展开和算术展开可以完成这些工作，但模式匹配、空值和数字格式需要分清。

## 变量名边界与默认值

```bash
unset target
printf '%s\n' "${target:-default.txt}"
target=''
printf '%s\n' "${target-default.txt}"
printf '%s\n' "${target:-default.txt}"
```

依次输出 `default.txt`、空行、`default.txt`。带冒号的形式同时检查“未设置”和“空字符串”，不带冒号只检查“未设置”。

| 形式 | 作用 |
| --- | --- |
| `${v:-word}` | 未设置或为空时使用替代值，不给 v 赋值 |
| `${v:=word}` | 未设置或为空时给 v 赋值，再使用结果 |
| `${v:+word}` | 已设置且非空时使用 word，否则为空 |
| `${v:?message}` | 未设置或为空时报告错误；非交互 Shell 中可能终止脚本 |

去掉冒号后，对“已设置但为空”的处理相应改变。只有需要的分支才会展开对应的替代文本，复杂默认值也应避免暗藏副作用。

## 从两端删除匹配模式

```bash
path='reports/2026/notes.txt'
printf '%s\n' "${path#*/}"
printf '%s\n' "${path##*/}"
printf '%s\n' "${path%/*}"
printf '%s\n' "${path%%/*}"
```

```text
2026/notes.txt
notes.txt
reports/2026
reports
```

`#`、`##` 从开头删除最短、最长匹配；`%`、`%%` 从结尾删除最短、最长匹配。这里用的是 Shell 模式，不是正则表达式；它们只删除相应一端匹配的内容，不是在任意位置寻找并切断字符串。

## 替换、长度与切片

```bash
text='one-two-two'
printf '%s\n' "${text/two/TWO}"
printf '%s\n' "${text//two/TWO}"
printf '%s\n' "${#text}"
printf '%s\n' "${text:4:3}"
printf '%s\n' "${text: -3}"
```

```text
one-TWO-two
one-TWO-TWO
11
two
two
```

`/` 替换第一个匹配，`//` 替换所有匹配；替换模式也按 Shell 模式解释。切片偏移从零开始，负偏移前留空格，避免和 `:-` 默认值运算符混淆。长度与切片的字符解释还受 locale 影响，不能直接当作字节位置处理二进制数据。

Bash 还支持负长度等切片形式，但不同旧版本和参数类型的边界不同，使用前核对目标 Bash。大小写转换也是 Bash 能力，例如 `word=Hello` 后，`${word^^}` 得到 `HELLO`，`${word,,}` 得到 `hello`；`^`、`,` 只处理相应的首字符转换。这些形式不要交给未确认的 sh 执行。

## 数组保留多个独立值

```bash
files=('first file.txt' second.txt)
printf 'count=%d\n' "${#files[@]}"
for file in "${files[@]}"; do
    printf '<%s>\n' "$file"
done
```

```text
count=2
<first file.txt>
<second.txt>
```

`"${files[@]}"` 保留每个数组元素的边界。索引数组可以有空洞，所以元素个数不等于最大索引加一；用 `${!files[@]}` 可以取得当前已设置的索引。

Bash 4 及以上还支持关联数组：

```bash
declare -A counts=([red]=2 [blue]=1)
printf '%s\n' "${counts[red]}"
```

遍历关联数组不要依赖插入顺序。间接展开则是另一件事：`key=target; target=note.txt` 后，`${!key}` 取得 `target` 的值；`${!LAB_@}` 是列举特定前缀的变量名，不等同于数组取值。

## 用现代算术形式计算整数

```bash
total=$(( (2 + 3) * 4 ))
printf '%d\n' "$total"
printf '%d\n' "$(( 7 / 2 ))"
```

```text
20
3
```

`$((...))` 产生一个整数展开结果；Bash 的 `((...))` 作为命令执行时，还会按表达式是否为零决定退出状态。比如 `n=0; ((n++))` 虽然完成自增，状态却为非零，因为表达式使用的是自增前的值。

前导零可能触发八进制解释。已验证为非负十进制数字的 `value=08`，可以用 `$((10#$value))` 明确按十进制处理。不要把任意外部字符串直接交给算术解析；除格式问题外，Bash 使用固定宽度整数，不能代替任意精度、小数或金融计算工具。

参考：[Bash 参数展开](https://www.gnu.org/software/bash/manual/html_node/Shell-Parameter-Expansion.html)、[Bash 数组](https://www.gnu.org/software/bash/manual/html_node/Arrays.html)、[Bash 算术](https://www.gnu.org/software/bash/manual/html_node/Shell-Arithmetic.html)。
