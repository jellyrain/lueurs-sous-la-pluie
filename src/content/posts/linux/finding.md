---
title: "Linux：按名称、内容与属性查找文件"
image: "./images/finding-cover.webp"
published: 2026-12-01
description: "用 find、grep 和可选的 locate 缩小查找范围，处理带空格的文件名。"
tags: ["Linux"]
category: "Linux"
slug: "linux/finding"
series: "Linux 日常操作"
seriesOrder: 5
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E5%91%BD%E4%BB%A4/"
---

知道文件名的一部分，和知道文件里的一句话，是两种查找问题。`find` 按路径及文件属性遍历，`grep` 搜索文本内容；先选对对象，才能缩小结果范围。

## 准备三个文件

```bash
mkdir -p "$HOME/linux-lab/finding/notes"
cd "$HOME/linux-lab/finding"
printf 'meeting at noon\n' > notes/meeting.txt
printf 'review the chapter\n' > 'notes/reading plan.txt'
printf 'ready\n' > status.log
```

## 按名字、类型和大小查找

```bash
find . -type f -name '*.txt'
```

```text
./notes/meeting.txt
./notes/reading plan.txt
```

遍历顺序不保证固定。`'*.txt'` 必须引用，否则通配符可能先被 Shell 按当前目录展开，`find` 收到的就不是预期模式了。

组合条件：

```bash
find notes -type f -name '*.txt' -size +10c
```

相邻条件通常按“且”组合。这里 `c` 表示字节；GNU `find` 的 `k`、`M` 等单位会涉及向上取整，不能把 `-size -1M` 简单当作任意“小于一兆”的字节比较。精确比较时明确使用字节单位。

常用条件还包括 `-type d` 查目录、`-user 用户名` 查所有者、`-mtime` 按修改时间筛选。GNU 的 `-maxdepth`、`-iname` 等便利选项使用前应核对目标实现。

## 区分普通文件与符号链接

```bash
ln -s notes/meeting.txt current.txt
find . -type l -print
```

GNU `find` 默认不跟随符号链接遍历，`-type l` 可以找到链接本身。使用 `-L` 改变跟随行为后，遍历范围与类型判断都会受到影响，不能为了“多找一点”随意添加。

## 按内容查找

```bash
grep -nF 'chapter' 'notes/reading plan.txt'
```

```text
1:review the chapter
```

`-n` 显示行号，`-F` 把搜索词当作固定字符串。搜索多个指定文件时：

```bash
grep -nF 'meeting' notes/*.txt
```

Shell 的文件名展开会把每个匹配文件作为一个参数；文件名中的空格不会因此再次拆分。递归搜索在 GNU grep 中可用 `-r`，但大型目录里先用 `find` 选定类型，通常更容易控制范围。

## 把找到的文件安全地传给下一个命令

不要用 `for file in $(find ...)`：命令替换后的分词会破坏含空格、制表符或换行的名称。使用 `-exec` 直接传参数：

```bash
find notes -type f -name '*.txt' -exec wc -l -- {} +
```

`{}` 是找到的路径，`+` 让 `find` 分批构造调用。想通过管道传递路径时，可以考虑双方都支持的 NUL 分隔接口，例如 GNU `find -print0` 与 `xargs -0`；不能用普通换行完整表示任意文件名。

## locate 查询的是索引

安装了相应工具和数据库时，`locate` 可以快速按名称查询，但它不实时遍历文件系统：新文件可能还没进入索引，已删除文件也可能暂时留在结果中。`updatedb` 的运行方式、排除目录与可见性策略由本机配置决定，不把立即全盘建索引作为普通用户的必做步骤。

查不到结果时，依次确认起点目录、模式是否引用、文件类型、访问权限和索引是否过期；不要先放宽到整个系统再从海量结果里猜。

参考：[GNU Findutils](https://www.gnu.org/software/findutils/manual/html_mono/find.html)、[GNU grep](https://www.gnu.org/software/grep/manual/grep.html)。
