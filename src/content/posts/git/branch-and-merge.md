---
title: Git：创建分支并合并改动
image: ./images/branch-and-merge-cover.webp
published: 2026-11-30
description: 在独立分支上修改笔记，观察快进与合并提交的区别，再完整处理一次同一行冲突。
tags: [Git]
category: Git
slug: git/branch-and-merge
series: Git 入门与分支
seriesOrder: 8
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Git/Git%20%E5%88%86%E6%94%AF/%E5%88%86%E6%94%AF%E7%9A%84%E5%88%9B%E5%BB%BA%E4%B8%8E%E5%90%88%E5%B9%B6/
---

你想调整笔记的组织方式，但还没确定最终方案。可以先在一个分支上试，主分支继续保留已经确认的版本；完成后，再把改动合回来。

**分支是一个会随提交移动的名字。** 新建分支时，它指向当前提交；在新分支上继续提交，只会更新这条分支。Git 用 `HEAD` 记录当前检出的位置，正常开发时它指向当前分支。

下面假设 `notes` 仓库已有提交，主分支叫 `main`，工作区和暂存区都干净。

## 创建分支，在里面完成一次修改

```bash
git switch -c add-links
git branch --show-current
```

第一条创建并切换到 `add-links`，第二条应输出 `add-links`。此后修改 `README.md`，补上“参考资料”一节，再提交：

```bash
git add README.md
git commit -m "Add reading links"
```

现在 `add-links` 包含新提交，`main` 还在原来的位置：

```text
A --- B   add-links ← HEAD
↑
main
```

图中的 A、B 是示意编号。可以用 `git log --graph --oneline --decorate --all` 查看自己仓库的实际位置。

几个命令的区别是：

| 目的 | 命令 |
| --- | --- |
| 创建分支，仍留在当前分支 | `git branch add-links` |
| 切换到已存在的分支 | `git switch add-links` |
| 创建并切换 | `git switch -c add-links` |

`git checkout -b add-links` 也能创建并切换，本系列用专门处理分支切换的 `switch`。相关选项见 [Git switch 手册](https://git-scm.com/docs/git-switch)。

## 把改动合回主分支

```bash
git switch main
git merge --ff-only add-links
```

`merge` 总是把指定分支合入**当前分支**，因此先切回 `main`。本例中 `main` 没有额外提交，可以直接从 A 前进到 B：

```text
A --- B   main ← HEAD
          add-links
```

这叫快进，不会额外生成一次合并提交。切回 `main` 后，刚才的参考资料也出现在它的文件中。

如果两条分支各自都有新提交，`--ff-only` 会停止。需要保留双方工作时，确认历史后使用 `git merge add-links`；Git 通常会创建一个连接两边历史的合并提交。

## 让两条分支修改同一行

下面单独做一次冲突练习。从干净的 `main` 开始，在编辑器中新建 `contact.txt`：

```text title="contact.txt"
联系邮箱：old@example.com
```

先提交这份共同起点：

```bash
git add contact.txt
git commit -m "Add contact address"
git switch -c update-contact
```

在 `update-contact` 上把文件唯一一行改成 `联系邮箱：support@example.com`，然后提交：

```bash
git add contact.txt
git commit -m "Use support address"
git switch main
```

切回 `main` 后，文件又是旧邮箱。在这里把同一行改成 `联系邮箱：team@example.com`，再提交并合并：

```bash
git add contact.txt
git commit -m "Use team address"
git merge update-contact
```

两边都修改了同一行，Git 无法替你决定最终邮箱，会报告冲突并暂停。运行 `git status` 能看到需要处理的文件。

## 修改文件，完成这次合并

默认冲突标记下，`contact.txt` 会出现：

```text
<<<<<<< HEAD
联系邮箱：team@example.com
=======
联系邮箱：support@example.com
>>>>>>> update-contact
```

上半部分来自当前分支 `main`，下半部分来自正在合入的 `update-contact`。假设最终决定用支持邮箱，就把整段改为：

```text
联系邮箱：support@example.com
```

删掉所有冲突标记，保存文件，再执行：

```bash
git add contact.txt
git status
git commit -m "Merge contact address update"
```

`git add` 表示这个文件的冲突已经处理好。有多个冲突文件时，需要全部处理并暂存后再提交。最后检查文件内容，确认合并结果符合预期。

想放弃尚未完成的合并，用 `git merge --abort`。练习从干净状态开始，放弃后会回到这次合并前；有未提交编辑时，开始合并前应先妥善保存它们。

## 切换前先处理未提交的编辑

尚未提交的编辑不会自动绑定在某条分支上。切换分支时，如果不会覆盖这些内容，Git 可能把它们带到另一条分支；如果会覆盖，通常会拒绝切换。

因此，准备切换任务时，先用 `git status` 检查。完成的工作可以提交，临时写到一半的内容可以先收起来：

```bash
git stash push -u -m "WIP reading links"
```

`-u` 也包含未跟踪文件，但不包含被忽略的文件。完成其他任务、回到原来的分支后，再恢复：

```bash
git stash pop
```

如果原先区分了已暂存与未暂存的部分，希望也恢复暂存状态，可以改用 `git stash pop --index`。恢复时也可能冲突；这时暂存记录通常会保留，先处理冲突并检查内容，再决定是否删除记录。

## 已合并的分支可以清理

确认结果已进入 `main` 后，在 `main` 上执行：

```bash
git branch -d add-links
git branch -d update-contact
```

删除的是两个本地分支名，已合入 `main` 的提交仍在历史中。后面会继续介绍[怎样检查哪些分支可以删除](../branch-management/)。
