---
title: Git：撤销暂存、修改与提交
image: ./images/undoing-changes-cover.webp
published: 2026-11-30
description: 按修改所在的位置选择撤销方法：保留编辑、丢弃局部修改、补交文件，或新增一次提交抵消旧改动。
tags: [Git]
category: Git
slug: git/undoing-changes
series: Git 入门与分支
seriesOrder: 6
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Git/Git%20%E5%9F%BA%E7%A1%80/%E6%92%A4%E6%B6%88%E6%93%8D%E4%BD%9C/
---

“撤销”可能是把文件从下次提交里拿出来，也可能是丢掉刚写的文字，还可能是抵消已经分享出去的一次提交。先运行 `git status`，看清改动现在在哪一步，再选择操作。

下面的命令假设仓库已经有至少一次提交。示例一次只处理一个情况，不需要从头全部执行。

| 你想做什么 | 使用什么 | 工作区中的编辑会怎样 |
| --- | --- | --- |
| 已暂存，但想留到下次提交 | `git restore --staged -- 文件` | 保留 |
| 不想要尚未暂存的修改 | `git restore -- 文件` | 被暂存区里的内容覆盖 |
| 给最近一次本地提交补文件 | `git commit --amend` | 使用暂存区内容创建替代提交 |
| 抵消一次已经提交的改动 | `git revert 提交编号` | 应用反向改动，并创建新提交 |

## 取消暂存，保留文件内容

假设 `README.md` 和 `reading.md` 都已暂存，但这次只想交前者：

```bash
git restore --staged -- reading.md
git status --short
```

如果 `reading.md` 是已跟踪文件，它的修改会回到未暂存状态；如果是刚加入的新文件，它会重新显示为 `??`。两种情况下，磁盘上的内容都还在。

`--staged` 指定修改暂存区，默认从当前提交恢复这个路径。较早教程中常见的 `git reset HEAD -- reading.md` 也用于取消暂存。

## 丢弃未暂存的编辑

先看清要丢掉哪些文字：

```bash
git diff -- README.md
```

确认不要这部分编辑后，再执行：

```bash
git restore -- README.md
```

它把暂存区中的 `README.md` 覆盖到工作区，**尚未暂存的修改会被丢弃**。如果先暂存过一版，后来又继续写，只会丢掉后面的编辑；已经暂存的那版仍保留。

没有暂存修改时，暂存区通常与当前提交相同，因此文件看起来回到了提交时的样子。默认来源和作用位置可以查 [Git restore 手册](https://git-scm.com/docs/git-restore)。

## 从旧版本找回一个文件

假设一份笔记被误改了几次，希望找回更早的内容。先定位并预览：

```bash
git log --oneline -- README.md
git show <提交编号>:README.md
```

把 `<提交编号>` 替换成确认过的实际编号。内容正确后，再恢复到工作区：

```bash
git restore --source=<提交编号> -- README.md
git diff -- README.md
```

这里会覆盖当前工作区的这个文件，暂存区不变。如果恢复结果正是想要的，再 `git add README.md` 并创建一次新提交，就把“找回旧内容”也记录下来了。

## 给最后一次提交补上漏掉的文件

如果刚提交就发现忘了加入 `reading.md`，而这次提交还没有分享给别人，可以执行：

```bash
git add reading.md
git diff --staged
git commit --amend --no-edit
```

Git 会用暂存区的项目状态创建一个新提交，替换分支上最近的那次提交。`--no-edit` 沿用原说明；去掉它就能重新编辑说明。

**新提交的编号会改变。** 执行前要检查暂存区里的所有内容，避免补进无关修改。如果原提交已经推送给同事，直接另建一次补充提交通常更方便协作。

## 抵消已经提交的改动

假设最近一次普通提交把链接改错了，而且已经推送。工作区和暂存区都干净时，可以新增一条撤销记录：

```bash
git show HEAD
git revert --no-edit HEAD
git log --oneline -2
```

日志会类似这样：

```text
c13f6a1 Revert "Update reading link"
93b412c Update reading link
```

旧提交还在，新提交抵消它带来的修改。可以照常推送，协作者也能沿着原来的历史更新。

想抵消更早的普通提交，把 `HEAD` 换成对应编号。后续修改可能让反向补丁发生冲突；处理文件并 `git add` 后，用 `git revert --continue` 继续，想放弃则用 `git revert --abort`。合并提交涉及选择父提交，需要另外判断，不要直接套用这个单提交例子。

`restore` 处理文件内容，`amend` 替换最近一次提交，`revert` 新增一条抵消记录。选择之前，先确定自己要保留的是哪一部分。
