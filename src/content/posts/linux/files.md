---
title: "Linux：创建、复制与整理文件"
image: "./images/files-cover.webp"
published: 2026-12-01
description: "在自己的练习目录中创建、复制、移动和删除文件，并理解符号链接。"
tags: ["Linux"]
category: "Linux"
slug: "linux/files"
series: "Linux 日常操作"
seriesOrder: 3
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E5%91%BD%E4%BB%A4/"
---

准备整理一批笔记时，先在自己的练习目录中确认复制、移动和链接分别改变了什么。下面使用常见 GNU Coreutils 命令，不需要管理员权限。

## 创建目录与一个真正有内容的文件

```bash
mkdir -p "$HOME/linux-lab/files/inbox" "$HOME/linux-lab/files/archive"
cd "$HOME/linux-lab/files"
printf 'read chapter one\n' > 'inbox/reading notes.txt'
touch inbox/empty.txt
ls -l inbox
```

`mkdir -p` 创建缺少的父目录。`touch` 在文件不存在时创建空文件，文件已存在时主要用于更新时间戳，**不会把原有内容清空**。

`ls -l` 的大小列可以帮助区分刚创建的空文件和有内容的文件。这里显示的时间通常是内容修改时间，不是统一意义上的文件创建时间。

## 复制保留源，移动改变名字或位置

```bash
cp -i -- 'inbox/reading notes.txt' 'archive/reading notes.txt'
mv -i -- inbox/empty.txt inbox/draft.txt
cat 'archive/reading notes.txt'
```

```text
read chapter one
```

`cp` 创建另一份文件；之后修改副本，通常不会改变源文件的内容。`mv` 用于改名或移动；跨文件系统时，它可能需要复制再删除，不能保证所有移动都只是瞬间修改目录项。

`-i` 在覆盖已存在的目标前询问；`--` 表示选项结束，后面的名称即使以 `-` 开头，也按路径处理。这些写法按 GNU 工具演示。引号保证带空格的文件名仍是一个参数。

复制整个目录时：

```bash
cp -R -- inbox archive/inbox-copy
```

首次执行前，目标 `archive/inbox-copy` 应不存在；已存在目标目录时，复制结果的层级可能与预想不同。需要尽量保留权限、链接和时间等属性时，可以研究 GNU `cp -a`，但普通用户不一定有权保留所有者等全部属性。

交互提示也可能来自别名，例如个人配置中的 `alias cp='cp -i'`。`\cp` 只是绕过同名别名，不能解释为一个独立的“强制覆盖参数”。用 `type cp` 查看当前解析结果。

## 用符号链接提供另一个入口

```bash
ln -s 'inbox/reading notes.txt' latest.txt
ls -l latest.txt
cat latest.txt
```

链接 `latest.txt` 位于 `files` 目录，所以相对目标从这个目录开始解释。把链接搬到别的目录后，这个相对路径可能失效。

删除链接本身：

```bash
rm -- latest.txt
test -f 'inbox/reading notes.txt' && printf 'source still exists\n'
```

```text
source still exists
```

这里不需要递归删除，也不要在链接名后追加 `/`。链接不存在和目标不存在是两回事：悬空链接仍然可以存在，`test -L` 检查链接本身，`test -e` 则通常跟随链接检查目标。

## 删除文件和空目录

```bash
rm -i -- inbox/draft.txt
mkdir empty-dir
rmdir empty-dir
```

`rm` 删除文件；`rmdir` 只删除空目录。需要删除整个目录树时，先确认目标路径和内容，再使用递归选项。`-f` 主要取消部分提示并容忍某些不存在的路径，不能理解为“解除所有权限限制”。

同样，文件能否删除主要取决于父目录的权限及其他约束，不只是文件自身的写权限，详见[权限与目录访问](/lueurs-sous-la-pluie/posts/linux/permissions/)。

## 操作后检查结果

```bash
find . -maxdepth 3 -type f -print
```

首次练习后，应能找到源笔记、归档副本和目录副本中的文件。`find` 的 `-maxdepth` 是 GNU 等实现提供的选项；本例用它控制显示范围。复制前、操作后都检查路径，比依赖一长串默认选项更容易判断结果。

参考：[GNU cp](https://www.gnu.org/software/coreutils/manual/html_node/cp-invocation.html)、[GNU mv](https://www.gnu.org/software/coreutils/manual/html_node/mv-invocation.html)、[GNU ln](https://www.gnu.org/software/coreutils/manual/html_node/ln-invocation.html)。
