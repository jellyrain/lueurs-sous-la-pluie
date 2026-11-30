---
title: Git：查提交、看差异与定位改动
image: ./images/history-cover.webp
published: 2026-11-30
description: 从提交列表找到具体文件，用日志、补丁和内容搜索查清一处修改是什么时候发生的。
tags: [Git]
category: Git
slug: git/commit-history
series: Git 入门与分支
seriesOrder: 5
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Git/Git%20%E5%9F%BA%E7%A1%80/%E6%9F%A5%E7%9C%8B%E6%8F%90%E4%BA%A4%E5%8E%86%E5%8F%B2/
---

一份笔记的链接突然打不开了，你想知道地址是什么时候改的。可以先找到相关提交，再看那次具体替换了哪些文字。

下面继续使用 `notes` 项目。示例中的编号只用于展示格式，运行命令时以自己的日志为准。

## 先看最近做过什么

```bash
git log --oneline -5
```

```text
93b412c Add reading links
782fd34 Explain how to preview notes
24b9da6 Add initial notes
```

一行是一条提交，左边是短编号，右边是说明。`-5` 最多显示五条；不足五条时就列出已有记录。

直接运行 `git log` 还会显示作者、日期和完整说明。输出进入分页器后，通常可以按空格翻页，按 `q` 退出。

## 找到提交后，看它改了什么

查看最近一次提交：

```bash
git show HEAD
```

`HEAD` 表示当前检出的提交。想查看日志中的其他提交，把 `HEAD` 换成实际编号，例如 `git show 782fd34`。

补丁中的主要部分长这样：

```diff
--- a/README.md
+++ b/README.md
@@ -1,3 +1,5 @@
 # 学习笔记

 这里记录学习过程中的例子。
+
+在编辑器中打开 Markdown 预览。
```

`---`、`+++` 分别标识旧文件和新文件，`@@` 表示这一段的行号范围。正文中 `+` 开头的行是新增，`-` 开头的行是删除，前面带空格的是周围未改动的内容。

如果只是想知道涉及哪些文件，用 `git show --stat HEAD`。想连续看最近两次的补丁，用 `git log -p -2`。

## 只查一个文件的历史

```bash
git log --oneline -- README.md
git log -p -- README.md
```

第一条列出影响 `README.md` 的提交，第二条同时展示补丁。`--` 表示后面是文件路径，避免和分支名、选项混淆。

文件曾经改名时，可以针对一个文件加 `--follow`，让 Git 尝试继续追查旧名字：

```bash
git log --follow -p -- reading-list.md
```

想直接看某个版本的完整文件，而非改动片段，用 `git show HEAD:README.md`。这只在终端显示内容，不覆盖本地编辑。

## 按提交说明、作者或文件内容查找

| 你记得什么 | 命令示例 | 查找范围 |
| --- | --- | --- |
| 提交说明里提过链接 | `git log --oneline --grep="links"` | 提交说明 |
| 是 Rain 写的 | `git log --oneline --author="Rain"` | 作者信息 |
| 大约在最近两周 | `git log --oneline --since="2 weeks ago"` | 提交时间筛选 |
| 文件里曾出现某个地址 | `git log -p -S "old.example" -- README.md` | 该字符串出现次数发生变化的提交 |

`--grep` 查说明，`-S` 查文件内容的变化。例如旧链接被删除后，最新文件里已经找不到它，但仍可以用 `-S "old.example"` 找到删除它的提交。

如果一行仍然存在，只想知道它最近由谁修改，可以运行：

```bash
git blame -- README.md
```

输出会在每行前显示提交、作者和时间。复制对应的提交编号，再用 `git show` 查看上下文。这里找到的是该行的最近修改记录，理解改动原因仍要读提交说明和补丁。

## 比较两个版本

```bash
git diff HEAD~1 HEAD -- README.md
```

`HEAD~1` 是当前提交沿第一个父提交向前一步的位置。这条命令比较上一个版本与当前版本中的 `README.md`，需要仓库至少已有两次提交。

两个编号也可以换成实际哈希，顺序是“旧版本 新版本”。与不带版本参数的 `git diff` 不同，这里比较两份历史内容，不是在检查未提交的编辑。

学到分支后，可以用 `git log --graph --oneline --decorate --all` 查看分叉和合并。平时先掌握列表、单次补丁和按文件查找，就能解决大部分查历史的问题。

需要自定义输出时，`git log --format="%h %an %s"` 会依次显示短编号、作者和标题。更多字段可以按需查 [Git 日志手册](https://git-scm.com/docs/git-log)。
