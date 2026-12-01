---
title: "sed：选取行并替换文本"
image: "./images/sed-cover.webp"
published: 2026-12-01
description: "理解默认输出、地址范围和替换命令，先预览结果，再保存修改。"
tags: ["Shell","文本处理"]
category: "Shell"
slug: "shell/sed"
series: "命令行文本处理"
seriesOrder: 3
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Shell/%E6%96%87%E6%9C%AC%E5%A4%84%E7%90%86/"
---

需要删除几行、替换某个字段，又不想手动打开每个文件时，可以先用 sed 生成变换后的文本，检查结果，再决定怎样保存。本篇使用 GNU sed，并就近标出扩展能力。

## 准备输入，先观察默认输出

```bash
mkdir -p "$HOME/linux-lab/sed"
cd "$HOME/linux-lab/sed"
printf '%s\n' 'alpha=1' 'beta=2' 'beta=3' 'gamma=4' > settings.txt
sed 's/beta/BETA/' settings.txt
```

```text
alpha=1
BETA=2
BETA=3
gamma=4
```

sed 按周期读入文本，在模式空间中执行命令，默认把结果输出到 stdout。此时原文件没有改变。替换命令中的 `g` 表示一行中替换所有匹配；没有 `g` 时，每个相关行仍会处理，但只替换该行第一个匹配。

## -n 与 p 配合选行

```bash
sed -n '2,3p' settings.txt
```

```text
beta=2
beta=3
```

`-n` 取消默认打印，`p` 显式打印选中的内容。`sed '2p'` 则保留默认打印，又额外打印第二行，不能拿它当“只显示第二行”。

| 地址 | 选择范围 |
| --- | --- |
| `2` | 第二行 |
| `$` | 最后一行 |
| `2,4` | 第二到第四行 |
| `/pattern/` | 匹配模式的行 |
| `/start/,/end/` | 从起始匹配到结束匹配的一段范围 |

范围开始后，如果后续结束匹配一直没有出现，通常处理到输入结尾。两地址范围的精确匹配规则应按 sed 语义判断，而不是看作任意编程语言的切片。

## 多条命令按周期执行

```bash
sed -e '2d' -e 's/^beta=/BETA=/' settings.txt
```

```text
alpha=1
BETA=3
gamma=4
```

`d` 删除当前模式空间并立即开始下一个周期，所以第二行不会再执行后面的替换。`-e` 可以提供多段脚本，`-f 文件` 可以读取保存好的 sed 脚本。

## 正则与替换文本是两种语法

```bash
sed -E 's/^([a-z]+)=([0-9]+)$/\1: \2/' settings.txt
```

```text
alpha: 1
beta: 2
beta: 3
gamma: 4
```

`-E` 选择扩展正则，替换部分用 `\1`、`\2` 引用捕获组。它不是 JavaScript 的 `$1` 写法。`-E` 已进入现行 POSIX 标准，但旧工具是否支持仍需核对；不能因此断言任何旧系统都接受。

替换部分的 `&` 表示完整匹配，`\&` 才是字面与号。例如 `sed 's/beta/[&]/' settings.txt` 会把匹配到的 `beta` 包在方括号中。分隔符也可以换成 `#` 等，便于替换含斜线的路径。

## 常见编辑命令

| 命令 | 主要作用 |
| --- | --- |
| `d` / `p` | 删除当前模式空间 / 打印 |
| `a` / `i` | 在选中位置之后 / 之前追加文本 |
| `c` | 以指定文本替换选中内容 |
| `=` | 打印当前输入行号 |
| `w 文件` | 将选中内容写到文件 |
| `r 文件` | 读入文件内容加入输出 |
| 地址后加 `!` | 对未被该地址选中的行执行命令 |

追加或插入多行时，换行和反斜杠写法需要按具体 sed 实现书写，复杂脚本保存成文件通常更容易检查。

## GNU 扩展明确使用范围

```bash
sed -n '1~2p' settings.txt
sed 's/[a-z]/\U&/g' settings.txt
```

`1~2` 从第一行起每隔两行选择一次；替换中的 `\U`、`\L` 及 `\u`、`\l`、`\E` 提供大小写转换与结束转换。这些按 **GNU sed 扩展**讲解，不能默认其他 sed 实现也支持。

## 检查结果后再保存

先写新文件并比较：

```bash
sed 's/^beta=/BETA=/' settings.txt > settings.new
diff -u settings.txt settings.new
```

`diff` 发现差异时返回非零属于正常接口行为，不表示比较程序坏了。GNU sed 也提供备份式原地编辑：

```bash
sed -i.bak 's/^beta=/BETA=/' settings.txt
```

这会写入新结果并把本次修改前的内容保存在备份路径；已有同名备份的处理应提前安排。不同实现的 `-i` 参数形式可能不同，且原地编辑与链接、权限元数据有关，重要文件应先明确备份和还原流程。

不要使用 `sed ... settings.txt > settings.txt`，因为 Shell 在 sed 读取前就可能截断原文件。

参考：[GNU sed 手册](https://www.gnu.org/software/sed/manual/sed.html)、[GNU sed 选项](https://www.gnu.org/software/sed/manual/html_node/Command_002dLine-Options.html)。
