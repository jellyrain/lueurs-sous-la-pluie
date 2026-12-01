---
title: "grep：按模式筛选文本行"
image: "./images/grep-cover.webp"
published: 2026-12-01
description: "区分固定字符串、基本正则和扩展正则，用退出状态判断是否匹配。"
tags: ["Shell","文本处理"]
category: "Shell"
slug: "shell/grep"
series: "命令行文本处理"
seriesOrder: 2
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Shell/%E6%96%87%E6%9C%AC%E5%A4%84%E7%90%86/"
---

grep 适合回答“哪些文本行包含这个字符串或符合这个模式”。先决定按字面字符串还是按正则解释，再选择输出行、计数或只检查状态。

本篇以 GNU grep 为例；它的正则语法不是 JavaScript 正则，`/pattern/g` 也不是这里的模式写法。

## 准备一份可以核对的日志

```bash
mkdir -p "$HOME/linux-lab/grep"
cd "$HOME/linux-lab/grep"
printf '%s\n' 'INFO start' 'WARN retry' 'ERROR timeout' 'INFO done' > app.log
grep -nF 'INFO' app.log
```

```text
1:INFO start
4:INFO done
```

`-F` 按固定字符串匹配，适合路径片段、标识符等字面查询；点号、括号等不会突然变成正则操作符。

## BRE、ERE 与固定字符串

| 调用方式 | 模式解释 |
| --- | --- |
| `grep 模式 文件` | 默认基本正则 BRE |
| `grep -E 模式 文件` | 扩展正则 ERE |
| `grep -F 字符串 文件` | 固定字符串 |

使用 ERE 选择两种级别：

```bash
grep -nE '^(WARN|ERROR) ' app.log
```

```text
2:WARN retry
3:ERROR timeout
```

`^` 限定行首，括号分组，`|` 选择。GNU BRE 也能通过某些反斜杠写法表达扩展能力，但这些不应被误当作所有 BRE 实现的统一规则；新例子直接用 `-E` 表明意图。

模式用单引号包住，可以避免 Shell 先展开 `$`、`*`、括号等字符。需要把变量当字面字符串查询时，使用 `grep -F -- "$needle" 文件`；双引号保留参数边界，`-F` 决定它不再作为正则解释。

## 常用输出控制

| 选项 | 含义 |
| --- | --- |
| `-n` | 输出行号 |
| `-i` | 忽略大小写，受 locale 等影响 |
| `-v` | 输出不匹配的行 |
| `-c` | 统计匹配行数，不是行内匹配次数 |
| `-l` | 只输出有匹配的文件名 |
| `-q` | 只检查是否有匹配，通常不输出内容 |
| `-x` | 要求整行匹配 |
| `-w` | 按工具的词边界定义匹配完整词 |

`-w` 不是“匹配一个字符”；词边界与字母、数字、下划线及 locale 等有关。需要精确格式时，自己写明确的锚点与字符类。

GNU grep 的 `-o` 可以只输出匹配部分；输出条数因此可能超过匹配行数。`-r` 递归搜索目录，符号链接遍历等行为与 `-R` 不同，应按范围选择。

## 退出状态也是接口

在没有启用遇错立即退出的交互练习环境中比较：

```bash
grep -qF 'ERROR' app.log
printf 'found=%d\n' "$?"
grep -qF 'MISSING' app.log
printf 'missing=%d\n' "$?"
```

```text
found=0
missing=1
```

GNU grep 一般用 `0` 表示匹配，`1` 表示没有匹配，`2` 表示错误。`-q` 在已经发现匹配时有特殊的错误状态处理，因此若同时需要完整发现读取错误，应选择适合该要求的调用方式，而不是只看一个 quiet 状态。

在脚本中需要区分“没有记录”和“文件打不开”时，用分支保存状态，不能把所有非零都报告成“没有匹配”。

## 字符类与实现边界

`[[:digit:]]`、`[[:space:]]` 等表达字符类别；字符范围和大小写匹配会受 locale 影响。`grep -P` 请求 PCRE 风格支持，是否可用取决于构建与版本，不能默认所有 grep 都有它。

grep 面向行处理文本。对二进制、NUL 分隔数据和结构化 CSV 等问题，应先确认输入接口和工具选项，避免把一行看作天然完整的业务记录。

参考：[GNU grep 手册](https://www.gnu.org/software/grep/manual/grep.html)。
