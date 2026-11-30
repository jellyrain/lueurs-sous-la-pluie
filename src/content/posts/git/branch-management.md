---
title: Git：查看、重命名和删除分支
image: ./images/branch-management-cover.webp
published: 2026-11-30
description: 找到当前分支，比较各分支的提交范围，重命名本地分支，并判断哪些工作已经可以清理。
tags: [Git]
category: Git
slug: git/branch-management
series: Git 入门与分支
seriesOrder: 9
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Git/Git%20%E5%88%86%E6%94%AF/%E5%88%86%E6%94%AF%E7%AE%A1%E7%90%86/
---

几个功能做完以后，本地可能留下 `add-links`、`fix-typo`、`try-layout`。清理前，需要知道每条分支停在哪里，还有没有未合入主分支的提交。

下面的主分支叫 `main`，各示例按自己的实际分支名选择使用。

## 先找到自己在哪条分支

```bash
git branch
```

```text
  add-links
* main
  try-layout
```

星号表示当前分支。这里下一次提交会更新 `main`，其他分支不会跟着移动。

只想打印当前分支名，用 `git branch --show-current`。查看每条分支最新的提交，加 `-v`：

```bash
git branch -v
```

```text
  add-links  93b412c Add reading links
* main       c13f6a1 Merge contact address update
  try-layout 6aa92df Try a compact layout
```

每行依次是分支名、最新提交编号和提交标题。想看完整关系，用 `git log --graph --oneline --decorate --all`。

## 判断哪些提交还没进入 main

```bash
git branch --merged main
git branch --no-merged main
```

第一条列出提交已全部包含在 `main` 历史中的本地分支，第二条列出仍有提交不属于 `main` 历史的分支。显式写出 `main`，就不会因为当前切到了别处而换了比较对象。

例如想检查 `try-layout` 还留下什么工作：

```bash
git log --oneline main..try-layout
git diff main try-layout
```

日志列出 `try-layout` 有而 `main` 没有的提交；差异比较两个分支当前的文件内容。两者回答的问题不同：**内容一样，不一定表示提交历史已经合并。**

例如通过压缩合并（squash）把多个功能提交变成一个新提交后，主分支可能已有相同改动，但不包含原来的提交编号。此时需要结合团队的合并记录判断。

## 删除已完成的本地分支

确认 `add-links` 已合入 `main`，切换到别的分支后删除：

```bash
git switch main
git branch -d add-links
```

不能删除自己当前正在使用的分支；其他工作区正在使用它时，也不能直接删除。

`-d` 会做历史检查：有上游时检查是否合入上游，没有上游时检查是否合入当前提交。因此，准备清理主分支上的已完成工作时，仍应先用 `git branch --merged main` 核对。

如果 Git 拒绝删除，先看 `main..分支名` 中有什么提交。只有确认这些独有提交已经不需要保留，才考虑 `git branch -D 分支名`；`-D` 会绕过合并检查。删除本地分支不会顺便删除服务器上的同名分支。

## 给分支换个更清楚的名字

假设 `try-layout` 已确定用于调整目录结构，可以重命名：

```bash
git branch -m try-layout reorganize-notes
git branch
```

历史和文件不变，只是本地分支名改了。正在那条分支上时，也可以只写新名字：`git branch -m reorganize-notes`。

这个操作不会替服务器上的分支改名。已经公开的分支需要另行推送新名字、调整上游，并与协作者确认旧名字如何清理；相关操作见[本地分支、远程分支与上游](../remote-branches/)。
