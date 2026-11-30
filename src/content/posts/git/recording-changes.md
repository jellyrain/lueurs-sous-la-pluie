---
title: Git：检查修改并创建提交
image: ./images/recording-changes-cover.webp
published: 2026-11-30
description: 用同一个文件比较工作区和暂存区，检查真正会提交的内容，再处理忽略规则、删除和改名。
tags: [Git]
category: Git
slug: git/recording-changes
series: Git 入门与分支
seriesOrder: 4
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Git/Git%20%E5%9F%BA%E7%A1%80/%E8%AE%B0%E5%BD%95%E6%9B%B4%E5%8F%98/
---

在 `notes` 仓库中，`README.md` 已经提交过一版。现在你补写了使用方法，又新建了一份 `reading.md`。提交之前，要先决定这次准备保存哪一部分。

Git 的日常操作可以按这个顺序走：**查看状态 → 检查差异 → 暂存内容 → 再检查 → 提交**。

## 看清哪些文件发生了变化

```bash
git status --short
```

```text
 M README.md
?? reading.md
```

`README.md` 已被 Git 跟踪，这次修改还没暂存。`reading.md` 是新文件，尚未跟踪。

没有合并冲突时，文件名前有两列状态：左列比较暂存区与当前提交，右列比较工作区与暂存区。下面用 `·` 标出空格，实际终端里显示空格：

| 标记 | 含义 |
| --- | --- |
| `·M` | 有修改，还没暂存 |
| `M·` | 修改已暂存，工作区没有后续修改 |
| `MM` | 暂存了一版，之后又编辑过 |
| `A·` | 新文件已暂存 |
| `??` | 新文件尚未跟踪 |

不想辨认列位置时，直接运行 `git status`，它会按“待提交”“尚未暂存”“未跟踪”分组说明。

## 先检查，再选进暂存区

```bash
git diff -- README.md
```

例如你在文件末尾加了预览说明，会看到类似片段：

```diff
 # 学习笔记

 这里记录学习过程中的例子。
+
+在编辑器中打开 Markdown 预览。
```

`+` 表示增加的行，`-` 表示删除的行。确认这部分要提交，再暂存：

```bash
git add README.md
git diff --staged
```

`git diff --staged` 检查的是**下次提交相对当前提交会改变什么**。此时预览说明已经在这里，`reading.md` 仍然没有被选入。

`git diff` 默认只显示已跟踪文件的未暂存差异。未跟踪文件不会自动出现在里面，想检查它，先在编辑器中阅读，或暂存后用 `git diff --staged` 查看。

## 暂存后继续编辑，会提交哪一版

现在先不要提交，在 `README.md` 中再补一行：

```text
链接清单稍后补充。
```

再次检查：

```bash
git status --short
git diff -- README.md
git diff --staged -- README.md
```

状态会出现 `MM README.md`。两份差异各自包含不同内容：

| 命令 | 本例中显示什么 |
| --- | --- |
| `git diff` | 后来补写的“链接清单稍后补充” |
| `git diff --staged` | 前面已经暂存的预览说明 |

`git add` 保存了运行时的文件内容。现在直接提交，只会保存预览说明；想把新补的一行也放进去，就再次运行 `git add README.md`。

## 创建提交并检查结果

假设这次只提交已经暂存的预览说明：

```bash
git commit -m "Explain how to preview notes"
git status --short
```

提交后仍会看到：

```text
 M README.md
?? reading.md
```

后面补写的文字和新笔记都还在，只是没有进入刚才的提交。它们可以继续编辑，准备好再提交。

一次 `git commit` 会保存暂存区中所有选好的改动，所以提交前要检查整份 `git diff --staged`。说明最好写这次完成的事情，例如修正哪处错误、增加哪项用法。

`git commit -a -m "说明"` 可以自动暂存已跟踪文件的修改与删除，再提交；首次出现的新文件仍需要 `git add`。

## 忽略生成文件和本地配置

编译结果、缓存和只供本机使用的配置，通常不需要版本记录。可以在项目根目录创建 `.gitignore`：

```text title=".gitignore"
# 生成目录
dist/

# 本机环境配置
.env.local

# 所有层级的日志文件
*.log
```

`.gitignore` 本身也要提交，才能把约定分享给别人。常见规则的区别是：

| 写法 | 匹配什么 |
| --- | --- |
| `/TODO` | 这份 `.gitignore` 所在目录中的 `TODO` |
| `build/` | 各层级中名为 `build` 的目录 |
| `doc/*.txt` | 直接位于 `doc` 下的 `.txt` 文件 |
| `doc/**/*.pdf` | `doc` 及其子目录中的 PDF |
| `!keep.log` | 让先前被规则忽略的 `keep.log` 成为例外 |

规则按顺序处理。若整个目录已经被忽略，Git 不会继续寻找其中的例外。想忽略 `build` 的内容但保留 `keep.txt`，可以写：

```text
build/*
!build/keep.txt
```

忽略规则只作用于未跟踪文件。已经提交过的文件，需要显式停止跟踪，见下一节。

## 删除、停止跟踪和改名

下面是三种独立情况，按需要选择：

| 目的 | 命令 | 结果 |
| --- | --- | --- |
| 从项目中删除旧笔记 | `git rm old-notes.md` | 删除工作区文件，并暂存这次删除 |
| 本地保留配置，以后不再跟踪 | `git rm --cached .env.local` | 工作区文件保留，暂存区记录删除；同时应补上忽略规则 |
| 给笔记改名 | `git mv reading.md reading-list.md` | 改名，并暂存相关变化；原文件需要已被跟踪 |

这些操作还需要 `git commit` 才会成为历史记录。如果删除被 Git 拒绝，先检查文件是否有未保存到提交中的工作。

同一个文件一次改了几个互不相关的地方，还可以用 `git add -p -- README.md` 逐段选择。每段输入 `y` 暂存、`n` 跳过，输入 `?` 查看帮助；最后仍用 `git diff --staged` 确认结果。
