---
title: "awk：用数组、函数与脚本处理数据"
image: "./images/awk-programs-cover.webp"
published: 2026-12-01
description: "使用关联数组、循环和函数组织统计程序，分清通用 awk 与 GNU 扩展。"
tags: ["Shell","文本处理"]
category: "Shell"
slug: "shell/awk-programs"
series: "命令行文本处理"
seriesOrder: 5
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Shell/%E6%96%87%E6%9C%AC%E5%A4%84%E7%90%86/"
---

当统计需要按用户分组、记录错误行、复用计算逻辑时，可以把 awk 程序保存成独立脚本。先写清输入格式，再决定数组、函数和 GNU 扩展分别用在哪里。

完整练习文件：[summary.awk](/lueurs-sous-la-pluie/examples/linux-shell/summary.awk)、[visits.tsv](/lueurs-sous-la-pluie/examples/linux-shell/visits.tsv)。

## 准备可以复现的数据

```bash
mkdir -p "$HOME/linux-lab/awk-programs"
cd "$HOME/linux-lab/awk-programs"
printf '%s\t%s\t%d\n' \
    alice ok 120 \
    bob fail 0 \
    alice ok 80 \
    carol ok 200 \
    bob ok 50 > visits.tsv
```

每条记录正好三列：非空用户名、ok 或 fail、非负十进制字节数。本例统计全部记录，不因为状态 fail 就丢掉该次请求。

## 把完整程序保存到文件

保存为 `summary.awk`。本脚本在提供 `/dev/stderr` 的 Linux 等环境中通过该路径输出诊断；这里是运行环境约定，不是任意 awk 平台都必须存在的普通文件：

```awk
function mean(total, count) {
    return count ? total / count : 0
}
BEGIN {
    FS = "\t"
}
NF != 3 || $1 == "" || ($2 != "ok" && $2 != "fail") || $3 !~ /^[0-9]+$/ {
    printf "invalid record at %s:%d\n", FILENAME, FNR > "/dev/stderr"
    bad = 1
    next
}
{
    requests[$1]++
    bytes[$1] += $3
}
END {
    if (bad)
        exit 2
    for (user in requests) {
        printf "%s\t%d\t%d\t%.2f\n", user, requests[user], \
            bytes[user], mean(bytes[user], requests[user])
    }
}
```

运行并检查 awk 自身状态后再排序：

```bash
if LC_ALL=C awk -f summary.awk visits.tsv > summary.unsorted; then
    LC_ALL=C sort summary.unsorted
else
    printf 'summary failed\n' >&2
fi
```

```text
alice   2   200   100.00
bob     2   50    25.00
carol   1   200   200.00
```

字段依次为用户、记录数、字节总和、平均每条字节数，实际以 Tab 分隔。直接用 `awk ... | sort` 时，默认管道状态可能掩盖 awk 的失败；分步骤检查更清楚。

## 关联数组按键积累

awk 数组的键可以是字符串。`requests[$1]++` 按用户名累加次数，首次使用的数值通常从零参与运算。查询一个不存在的元素还可能创建该元素，需要判断成员是否存在时使用：

```awk
if ("alice" in requests)
    print requests["alice"]
```

`for (key in array)` 遍历顺序没有数值或插入顺序保证。本例交给 sort 生成固定报告顺序；不要把某次碰巧有序的输出当作 awk 语言保证。`delete array[key]` 可以删除指定元素。

## 函数、循环和控制流

awk 的函数在括号中声明参数，用 `return expression` 返回语言中的值；这与 Bash 函数用 return 传递退出状态不同。数组参数与普通标量参数的传递规则也不同，设计函数时应明确哪些数组会被修改。

| 结构 | 用途 |
| --- | --- |
| `if (...) ... else ...` | 条件分支 |
| `while (...) { ... }` | 先判断，再重复执行 |
| `do { ... } while (...)` | 至少执行一次后再判断 |
| `for (i=1; i<=NF; i++)` | 按索引处理每个字段 |
| `break` / `continue` | 结束当前循环 / 进入下一轮 |
| `next` | 结束当前记录处理，读取下一条记录 |
| `exit` | 停止常规输入处理，通常仍执行 END |

所以本例遇到坏行后记下 bad 并 next，最后在 END 中先检查 bad，再决定是否生成报告。单纯在主动作里 exit，不意味着 END 中的输出也被自动取消。

## 字符串处理函数

```bash
awk 'BEGIN {
    text = "red:blue:red"
    n = split(text, parts, ":")
    print n, parts[1], length(parts[2])
    sub(/red/, "RED", text)
    print text
    gsub(/red/, "R", text)
    print text
}'
```

```text
3 red 4
RED:blue:red
RED:blue:R
```

`split` 把结果放入数组并返回元素数；`sub` 只替换第一个匹配，`gsub` 替换全部。`substr`、`index` 等可以进一步处理字符串，但不要把位置、字节长度和多字节字符规则混为一谈。

## 记录分隔与 GNU 扩展

默认 RS 为换行。使用另一个记录分隔符后，原换行可以成为记录内部的字符；FS 若仍按空白分字段，可能造成“换行好像仍在分隔”的错觉。

GNU awk 的多字符 RS 可以作为正则处理，RT 保存实际匹配到的记录分隔文本；这些不能概括为任何 awk 都支持。`RS=""` 的段落模式又有单独规则，不等于任意正则分隔。

`switch` 也是明确的 gawk 特性，本例因此显式调用 gawk：

```bash
gawk 'BEGIN {
    state = "ok"
    switch (state) {
        case "ok": print "accepted"; break
        default: print "other"
    }
}'
```

输出 `accepted`。case 分支之间是否贯穿执行取决于 break 等控制，不能省略后再假定只执行一段。

## 随机数与外部命令各有边界

`rand()` 产生从零到小于一的伪随机值，`srand()` 设置种子。`1 + int(rand() * 50)` 对应 1 到 50；默认序列不保证在不同实现中是同一个固定数字，短时间反复按时间播种也可能重复。

`system("date")` 可以启动外部命令，但参数是会被命令解释器处理的字符串。不要把未处理的记录字段拼进去当作代码；能由 awk 自身完成的处理优先留在 awk 中，需要复杂外部步骤时在 Shell 层按参数组织。

参考：[GNU awk 用户指南](https://www.gnu.org/software/gawk/manual/gawk.html)、[gawk switch](https://www.gnu.org/software/gawk/manual/html_node/Switch-Statement.html)、[awk 数组](https://www.gnu.org/software/gawk/manual/html_node/Arrays.html)。
