---
title: "Bash：用函数组织步骤并返回结果"
image: "./images/functions-cover.webp"
published: 2026-12-01
description: "区分退出状态与标准输出，使用局部变量和路径工具组成可复用函数。"
tags: ["Shell","Bash"]
category: "Shell"
slug: "shell/functions"
series: "Bash 脚本与自动化"
seriesOrder: 6
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Shell/%E5%87%BD%E6%95%B0/"
---

脚本里重复出现“检查参数、计算、输出”时，可以把它们收进函数。但 Bash 函数的 `return` 返回的是状态，不是任意字符串；需要传回数据时，通常使用标准输出。

完整练习文件：[sum.sh](/lueurs-sous-la-pluie/examples/linux-shell/sum.sh)。

## 从一个有明确接口的函数开始

保存为 `sum.sh`：

```bash
#!/usr/bin/env bash
sum_nonnegative() {
    if (( $# != 2 )) || [[ ! $1 =~ ^[0-9]+$ || ! $2 =~ ^[0-9]+$ ]]; then
        printf 'expected two nonnegative decimal integers\n' >&2
        return 2
    fi
    local left=$1 right=$2
    printf '%d\n' "$((10#$left + 10#$right))"
}

if total=$(sum_nonnegative "$@"); then
    printf 'total=%s\n' "$total"
else
    status=$?
    printf 'calculation failed: %d\n' "$status" >&2
    exit "$status"
fi
```

运行：

```bash
bash sum.sh 08 2
```

```text
total=10
```

函数明确接受两个非负十进制整数，通过 `10#` 避免前导零触发八进制解释。它仍受 Bash 整数范围限制；这里不是任意精度计算器。

## 分开理解状态与数据

| 通道 | 本例用途 |
| --- | --- |
| 标准输出 | 只输出计算结果，供调用者捕获 |
| 标准错误 | 输出参数错误等诊断信息 |
| `return` 状态 | `0` 表示本步骤成功，非零表示约定的失败 |

`return` 的状态通常按 0–255 的范围处理，不能用 `return 1000` 传递普通计算值，也不能用它返回文本。未显式 return 时，函数状态来自最后执行的命令。

`$(...)` 捕获标准输出，并去掉末尾换行，不会自动捕获标准错误。诊断若混在标准输出中，调用者得到的就不再是单纯数据。

## 局部变量不是任意代码块变量

```bash
value=outside
show_value() {
    local value=inside
    printf 'in function: %s\n' "$value"
}
show_value
printf 'after function: %s\n' "$value"
```

```text
in function: inside
after function: outside
```

Bash 的 local 在函数中生效，还具有动态作用域特点：被该函数调用的其他函数可能看到这个局部值。它不是 JavaScript 或 C 中任意花括号块的局部变量规则。

声明与需要检查状态的赋值也最好分开：

```bash
local result
if result=$(some_command); then
    printf '%s\n' "$result"
else
    return 1
fi
```

这里的 `some_command` 需要换成真实操作。直接写 `local result=$(some_command)` 时，取得的可能是 local 命令的状态，掩盖原操作失败。

## 路径工具是命令，不是特殊返回机制

GNU Coreutils 的 basename、dirname 可以处理路径字符串：

```bash
basename -- '/home/alice/reading notes.txt' .txt
dirname -- 'notes/reading notes.txt'
```

```text
reading notes
notes
```

`dirname` 不保证返回绝对路径，也不验证对象存在；它按输入路径拆出目录部分，不是解析符号链接或规范化路径的工具。

## 将复用函数放进独立文件

可以把只有函数定义的内容保存到 `lib.sh`，在另一个 Bash 脚本中 `source ./lib.sh` 后调用。相对路径从运行时工作目录解释，和脚本文件所在目录不是同一个概念；项目应明确采用调用者目录、固定配置目录或脚本所在位置中的哪一种约定。

函数需要先完成定义再执行调用；一份脚本可以先定义全部函数，最后在入口处组织步骤。外部数据经参数传递，不需要拼接成代码再 `eval`。

参考：[Bash 函数](https://www.gnu.org/software/bash/manual/html_node/Shell-Functions.html)、[GNU basename](https://www.gnu.org/software/coreutils/manual/html_node/basename-invocation.html)、[GNU dirname](https://www.gnu.org/software/coreutils/manual/html_node/dirname-invocation.html)。
