---
title: "Bash：检查失败并清理临时文件"
image: "./images/automation-cover.webp"
published: 2026-12-01
description: "用显式状态检查、trap 与临时目录写出能解释失败原因的脚本。"
tags: ["Shell","Bash"]
category: "Shell"
slug: "shell/automation"
series: "Bash 脚本与自动化"
seriesOrder: 8
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Shell/%E5%9F%BA%E7%A1%80/"
---

要把一个文本文件按整行统计次数，脚本应在输入错误时明确失败，在处理中途失败时清理临时文件，并在完整结果产生后才替换目标。这里用一个小工具串起参数检查、退出状态和清理逻辑。

完整练习文件：[count-lines.sh](/lueurs-sous-la-pluie/examples/linux-shell/count-lines.sh)、[colors.txt](/lueurs-sous-la-pluie/examples/linux-shell/colors.txt)。

## 定义输入、输出和失败行为

脚本接受两个参数：输入文本文件、结果文件路径。它使用 Bash 与 GNU Coreutils，结果按 `LC_ALL=C` 的比较规则排序。输出目录必须存在；目标若是符号链接或非普通文件，会拒绝处理，也拒绝把输入自身作为输出。为保持路径日志可按行阅读，这个小工具明确拒绝参数或解析后的输出目录含换行的情况。

保存为 `count-lines.sh`：

```bash
#!/usr/bin/env bash
if (( $# != 2 )); then
    printf 'usage: %s INPUT OUTPUT\n' "$0" >&2
    exit 2
fi
if [[ $1 == *$'\n'* || $2 == *$'\n'* ]]; then
    printf 'newline in path is unsupported\n' >&2
    exit 2
fi
input=$1
if [[ $input != /* ]]; then
    input=./$input
fi
if [[ ! -f "$input" || ! -r "$input" ]]; then
    printf 'input must be a readable regular file\n' >&2
    exit 2
fi
if ! out_dir=$(CDPATH= cd -P -- "$(dirname -- "$2")" >/dev/null && printf '%s/.' "$PWD"); then
    printf 'output directory is unavailable\n' >&2
    exit 2
fi
out_dir=${out_dir%/.}
if [[ $out_dir == *$'\n'* ]]; then
    printf 'newline in output directory is unsupported\n' >&2
    exit 2
fi
output="$out_dir/$(basename -- "$2")"
if [[ -L "$output" ]] || [[ -e "$output" && ! -f "$output" ]]; then
    printf 'output must be a regular file path\n' >&2
    exit 2
fi
if [[ "$input" -ef "$output" ]]; then
    printf 'input and output must differ\n' >&2
    exit 2
fi
if ! work=$(mktemp -d -- "$out_dir/.counts.XXXXXX"); then
    printf 'cannot create temporary directory\n' >&2
    exit 1
fi
cleanup() {
    local status=$?
    trap - EXIT
    rm -f -- "$work/sorted" "$work/counts"
    rmdir -- "$work"
    exit "$status"
}
trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

if ! LC_ALL=C sort -- "$input" > "$work/sorted"; then
    printf 'sort failed\n' >&2
    exit 1
fi
if ! uniq -c -- "$work/sorted" > "$work/counts"; then
    printf 'count failed\n' >&2
    exit 1
fi
if ! mv -T -- "$work/counts" "$output"; then
    printf 'install result failed\n' >&2
    exit 1
fi
printf 'written: %s\n' "$output"
```

## 在自己的目录运行

```bash
mkdir -p "$HOME/linux-lab/automation"
cd "$HOME/linux-lab/automation"
printf '%s\n' red blue red > colors.txt
bash /path/to/count-lines.sh colors.txt counts.txt
cat counts.txt
```

把 `/path/to/count-lines.sh` 换成保存脚本的实际路径，或将脚本放在当前目录后使用 `bash ./count-lines.sh`。结果计数的空格宽度由工具决定，数据为：

```text
      1 blue
      2 red
```

## 为什么分开检查步骤

输入验证失败返回 `2`，处理阶段失败返回 `1`，成功返回 `0`。用 if 检查具体命令，能够在失败处给出对应信息；`! command` 会反转条件，因此这个分支里的 `$?` 不再是原命令的原始失败码。本例采用自己的状态约定，不伪装为保留原错误码。

相对输入路径统一加上 `./`，使名为 `-` 的文件也按路径传给 sort。仅使用 `--` 结束选项，还不能阻止许多文本工具把单独的 `-` 解释成标准输入。

临时目录放在输出目录所在文件系统中，完整结果最后通过 GNU `mv -T` 安装。`-T` 按单个目标路径处理，避免目标被当作一个接收文件的目录。这个模式使常见同文件系统替换更容易保持完整，但不等于处理所有并发写入、权限策略或掉电持久性需求。

## trap 负责约定的清理

临时目录创建成功后才安装 EXIT trap。清理函数先保存进入时的状态，只删除自己创建的两个已知文件，再移除空临时目录，最后保留原状态退出。它不递归删除任意目录树。

INT、TERM 被转换为约定的退出状态，随后触发 EXIT 清理。KILL 无法被捕获，进程崩溃或机器断电也不保证执行清理；必要时应另行设计残留文件的回收策略。

## strict mode 不是自动证明

`set -e` 有条件、循环、AND/OR 列表、函数调用位置等例外；`set -u` 会改变未设置变量的行为；`pipefail` 改变管道状态。可以按明确需求采用，但不能用一句 `set -euo pipefail` 代替对输入、失败和清理的设计。

先执行 `bash -n count-lines.sh` 检查语法，再验证成功、输入不存在、输出目录不存在、目标指向输入及处理失败等情况。语法检查不会真正运行脚本，也不会验证文件权限或命令输出。

参考：[Bash trap 与内建命令](https://www.gnu.org/software/bash/manual/html_node/Bourne-Shell-Builtins.html)、[Bash set](https://www.gnu.org/software/bash/manual/html_node/The-Set-Builtin.html)、[GNU mktemp](https://www.gnu.org/software/coreutils/manual/html_node/mktemp-invocation.html)。
