---
title: "文本处理：提取字段、排序与去重"
image: "./images/columns-cover.webp"
published: 2026-12-01
description: "用 cut、sort、uniq 与 wc 从固定分隔的数据生成可核对的结果。"
tags: ["Shell","文本处理"]
category: "Shell"
slug: "shell/columns"
series: "命令行文本处理"
seriesOrder: 1
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Shell/%E6%96%87%E6%9C%AC%E5%A4%84%E7%90%86/"
---

一份记录包含用户名、状态和字节数，想知道有哪些用户、出现了几次、哪条记录最大，可以把问题拆成字段提取、排序、相邻去重和计数。

以下在 Bash 中使用常见 GNU 文本工具演示，输入是以真正的 Tab 分隔的简单文本，不是带引号、转义和嵌入换行的通用 CSV。

## 建立同一份样例

```bash
mkdir -p "$HOME/linux-lab/text"
cd "$HOME/linux-lab/text"
printf '%s\t%s\t%d\n' \
    alice ok 120 \
    bob fail 0 \
    alice ok 80 \
    carol ok 200 \
    bob ok 50 > visits.tsv
```

```text
alice   ok      120
bob     fail    0
alice   ok      80
carol   ok      200
bob     ok      50
```

展示中的间距用于阅读，文件实际由 printf 写入 Tab。

## cut 按字段或位置提取

```bash
cut -f 1 visits.tsv
cut -f 1,3 visits.tsv
```

`-f` 默认按 Tab 分隔。使用单字符分隔符时，例如冒号，可以写 `cut -d ':' -f 1 文件`。`cut -s` 可以跳过不含分隔符的行；默认情况下，这类行可能原样输出，不能认为它一定是空字段。

| 选项 | 含义 |
| --- | --- |
| `-f 1,3` | 第 1、3 个字段 |
| `-f 2-` | 从第 2 个字段到结尾 |
| `-b 1-4` | 按字节位置选择 |
| `-c 1-4` | 字符选择接口，实际多字节行为需核对实现和版本 |

GNU cut 的字符与多字节支持随版本可能不同；处理 UTF-8 字符切片时，不要未经验证就把字节位置当作字符位置。连续空格、可变分隔符或复杂 CSV 也不适合硬套单字符 cut 分隔。

## 先排序，再统计相邻重复

```bash
cut -f 1 visits.tsv | LC_ALL=C sort | uniq -c
```

```text
      2 alice
      2 bob
      1 carol
```

`uniq` 只合并相邻的相同行。直接对原用户列运行 uniq，会保留被其他用户隔开的重复项。需要全局去重时，可以用 `sort -u`，但它也会改变排列顺序；若必须保留首次出现顺序，则可使用[awk 关联数组](/lueurs-sous-la-pluie/posts/shell/awk-programs/)。

`uniq -d` 只显示重复组，`uniq -u` 只显示出现一次的组，`-c` 输出各组计数。先明确想要的是组、次数还是原始记录。

## 数值排序与文本排序不同

```bash
tab=$'\t'
LC_ALL=C sort -t "$tab" -k 3,3n visits.tsv
```

第三列按数值从 0、50、80、120 到 200 排列。`-t` 指定分隔字符，`-k 3,3` 把排序键限制到第三列，`n` 按数值比较；按文本比较时，`120` 和 `80` 的顺序可能与数值大小不同。

需要降序时可以用 `-k 3,3nr`。相同键的记录是否保持原顺序，应按实际要求使用 GNU sort 的 `-s` 等能力；不要把偶然的结果当作稳定排序保证。

locale 会影响字符排序与分类。示例在 sort 上设置 `LC_ALL=C`，用于取得容易核对的比较顺序，不代表人名、中文标题等业务数据都应该采用这个排序规则。

## 最后明确统计的单位

```bash
wc -l < visits.tsv
cut -f 1 visits.tsv | LC_ALL=C sort -u | wc -l
```

分别得到 `5` 条换行记录、`3` 个不同用户名。`wc -l` 计换行符，不是通用的数据库记录计数；对于有嵌入换行的结构化格式，需要真正理解该格式的解析器。

参考：[GNU cut](https://www.gnu.org/software/coreutils/manual/html_node/cut-invocation.html)、[GNU sort](https://www.gnu.org/software/coreutils/manual/html_node/sort-invocation.html)、[GNU uniq](https://www.gnu.org/software/coreutils/manual/html_node/uniq-invocation.html)。
