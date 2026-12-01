---
title: "Bash：用变量、引号与环境传递数据"
image: "./images/variables-cover.webp"
published: 2026-12-01
description: "用带空格的值比较单引号、双引号和未引用展开，分清变量作用域与 export。"
tags: ["Shell","Bash"]
category: "Shell"
slug: "shell/variables"
series: "Bash 脚本与自动化"
seriesOrder: 2
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Shell/%E5%8F%98%E9%87%8F/"
---

一个包含空格的文件名，为什么传给命令后变成了两个参数？Bash 的变量展开不是简单的字符串粘贴；是否引用，会影响后续的分词和文件名展开。

## 定义、读取与删除

```bash
name='reading notes.txt'
printf '%s\n' "$name"
printf '%s\n' "${name}.bak"
unset name
```

赋值时等号两边不加空格。`${name}` 明确变量名边界，后面的 `.bak` 是普通文本。变量名区分大小写，不能以数字开头；普通脚本变量常用小写，约定的环境变量通常大写。

`readonly name=value` 可以限制后续重新赋值和取消定义；“只读变量”与编译期常量、文件权限是不同概念。

## 三种引用方式

```bash
name=reader
printf '%s\n' 'hello $name'
printf '%s\n' "hello $name"
```

```text
hello $name
hello reader
```

单引号保留内部字面内容；双引号允许变量、命令替换和算术展开，同时保护展开结果的参数边界。单引号中不能靠反斜杠嵌入一个单引号。

反斜杠可用于转义下一字符，但在不同引用环境中的规则不同，不应笼统理解为“加上反斜杠就总能得到想要的字符串”。

## 观察未引用展开怎样拆分

以下例子中的未引用写法用于演示问题：

```bash
text='reading notes.txt'
printf '<%s>\n' $text
printf '<%s>\n' "$text"
```

```text
<reading>
<notes.txt>
<reading notes.txt>
```

未引用的 `$text` 在普通命令参数位置会再进行分词；其中若含 `*`、`?` 等，还可能参与文件名展开。作为一个完整值传递时，通常写 `"$text"`。这条经验针对普通参数上下文，不表示 Bash 的赋值右侧、`[[ ... ]]` 等所有语法位置都遵循完全相同的展开流程。

## Shell 变量与环境变量

```bash
unset DEMO
DEMO='visible later'
bash -c 'printf "before export: <%s>\n" "${DEMO-unset}"'
export DEMO
bash -c 'printf "after export: <%s>\n" "$DEMO"'
```

```text
before export: <unset>
after export: <visible later>
```

示例先 unset，避免练习前 DEMO 已有的导出属性影响结果。

`export` 给变量增加导出属性，让后续外部命令继承到环境中；它不是把函数局部变量“提升到所有进程共享的全局空间”。子进程中的修改不会自动回写父进程：

```bash
bash -c 'DEMO=changed; printf "child: %s\n" "$DEMO"'
printf 'parent: %s\n' "$DEMO"
```

```text
child: changed
parent: visible later
```

只给一次命令提供环境值时，可以写 `DEMO=temporary bash -c 'printf "%s\n" "$DEMO"'`，不必为后续全部命令持续设置这个值。

## 查询值时用与目标对应的接口

| 写法 | 关注对象 |
| --- | --- |
| `printf '%s\n' "$HOME"` | 当前 Shell 中一个已知变量的值 |
| `declare -p DEMO` | Bash 变量及其属性 |
| `printenv DEMO` | 当前进程环境中的指定变量 |
| `set`，不带参数 | Bash 的变量及函数等，不只是“局部变量列表” |

`$SHELL` 通常表示登录 Shell 的路径，不保证就是当前解释器；`$PWD` 是 Shell 维护的当前目录信息，逻辑与物理路径还可能不同。

## 全局与函数局部是另一条轴

Bash 函数中的 `local` 声明局部变量，其作用域规则与普通块级变量不同。是否 `local` 与是否 `export` 不是同一个分类：一个非局部 Shell 变量也可以完全不导出。

把参数传给函数、限制局部变量以及读取函数结果，见[函数组织](/lueurs-sous-la-pluie/posts/shell/functions/)。

参考：[Bash 引用](https://www.gnu.org/software/bash/manual/html_node/Quoting.html)、[Bash 展开](https://www.gnu.org/software/bash/manual/html_node/Shell-Expansions.html)、[Bash 环境](https://www.gnu.org/software/bash/manual/html_node/Environment.html)。
