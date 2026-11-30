---
title: Git：把功能分支接到新的起点
image: ./images/rebasing-cover.webp
published: 2026-11-30
description: 比较合并与变基得到的历史，处理变基冲突，用 --onto 选取提交，并恢复被上游改写影响的本地工作。
tags: [Git]
category: Git
slug: git/rebasing
series: Git 入门与分支
seriesOrder: 11
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Git/Git%20%E5%88%86%E6%94%AF/%E5%8F%98%E5%9F%BA/
---

你从 `main` 建了一个功能分支，自己提交了修改，主分支也有了新工作。想让功能用上最新的主分支，可以合并，也可以把功能提交重新接到新的起点之后，后者叫作**变基（rebase）**。

变基会把选中提交的改动依次重新应用，并生成新的提交。内容可能相同，提交编号却会改变，因此它适合整理自己尚未分享的工作。已经被多人依赖的公共历史，改写前需要协调，否则每个人都要处理自己的旧历史。

下面先比较两种结果。图中的 `master` 对应命令里的 `main`；`C1`、`C2` 等是图示编号，不能直接复制进终端。

## 合并保留分叉，变基重新安排功能提交

假设共同起点是 C2：`main` 新增了 C3，功能分支 `experiment` 新增了 C4。

如果在 `main` 上运行 `git merge experiment`，Git 通常会生成合并提交 C5，把两边接起来。原来的 C3、C4 都保留：

![合并提交 C5 同时连接 C3 和 C4，历史保留原来的分叉](./images/three-way-merge.png)

如果选择变基，先确认工作区干净，再在功能分支操作：

```bash
git switch experiment
git rebase main
```

Git 把 C4 的改动应用到 C3 后面，生成 C4′，让 `experiment` 指向新提交。它的父提交变了，所以编号也变了：

![C4 的改动重新应用为 C4′，接到主分支的 C3 后面](./images/replay-commit.png)

**此时 `main` 还在 C3，变基更新的是功能分支。** 检查结果并完成项目验证后，要让主分支包含这份工作，还需：

```bash
git switch main
git merge --ff-only experiment
```

在这个例子中，合并和变基最终可以得到相同的文件内容，区别在历史：前者保留两条开发路径，后者把功能改动重新排在主分支之后。

## 变基暂停时，处理当前这一次冲突

重新应用提交也可能产生冲突。Git 会停下来，先用 `git status` 查看哪些文件需要处理。

例如冲突位于 `README.md`，打开文件，决定最终内容，删掉冲突标记，保存后执行：

```bash
git add README.md
git rebase --continue
```

这会继续处理当前提交和后续提交。后面再次冲突，就重复这个过程；不需要照普通合并那样另外执行一次 `git commit`。

想放弃本次变基、回到开始前，用：

```bash
git rebase --abort
```

变基期间不要凭“上半段一定是我自己的修改”选择内容。它正在把提交应用到新基础上，最好结合文件目的和补丁判断。完成后查看 `git log --graph --oneline --all`，并检查实际功能。

## 用 `--onto` 只取功能分支的一部分历史

假设先从主分支开发 `server`，又从服务端的 C3 建立 `client`。客户端增加了 C8、C9，服务端后来继续增加 C4、C10：

![client 从 server 的 C3 分出，C8 和 C9 是客户端独有的提交](./images/nested-topics.png)

现在只想先发布客户端改动，且确认它可以脱离尚未发布的服务端功能运行。可以执行：

```bash
git log --oneline server..client
git rebase --onto main server client
```

第一条先核对将处理的提交，本例应只有 C8、C9。第二条的三个分支名分别表示：

| 参数 | 本例的意思 |
| --- | --- |
| `main` | 新的起点 |
| `server` | 排除已经属于服务端历史的提交 |
| `client` | 要改写的分支 |

也就是“取 `client` 有而 `server` 没有的提交，把改动接到 `main` 后面”。结果是 C8′、C9′，服务端分支没有跟着改写：

![客户端独有的两份改动变成新提交，接在主分支后面](./images/client-onto-main.png)

检查和测试完成后，再快进主分支：

```bash
git switch main
git merge --ff-only client
```

等服务端也准备好，可以把它接到更新后的主分支，再合入：

```bash
git rebase main server
git switch main
git merge --ff-only server
```

`git rebase main server` 相当于先切换到 `server` 再变基，命令结束后当前分支是 `server`，所以合入前要切回 `main`。

![服务端改动重新接到已经包含客户端工作的主线之后](./images/server-onto-main.png)

## 上游被改写后，只保留自己的新增提交

如果同事把已经共享的提交变基后强制推送，你本地仍保留旧提交。两份历史可能有相同改动，却用了不同编号。继续把它们合起来，可能同时保留新旧两套记录：

![上游出现改写后的提交，本地仍基于旧历史继续开发并可能合并出重复路径](./images/upstream-rewritten.png)

下面处理一种明确的情况：自己的 `feature` 从上次下载的 `origin/main` 开始，只新增了两次普通提交；同事改写了上游，而自己还没再次 `fetch`，也没把新旧历史合在一起。

先确认工作区干净，保存本地工作和旧上游的位置，再下载：

```bash
git switch feature
git status
git branch backup-before-rebase
git branch old-upstream origin/main
git fetch origin
```

`backup-before-rebase` 留住当前功能分支的原位置，`old-upstream` 留住下载前的旧上游；下载后的 `origin/main` 则指向新上游。

确认哪些提交是自己的：

```bash
git log --oneline old-upstream..feature
```

输出应当恰好是自己的两次新增提交。如果包含别人的工作，需要先重新核对边界。确认无误后再执行：

```bash
git rebase --onto origin/main old-upstream feature
```

这样只把旧上游之后、属于 `feature` 的工作接到新上游，避免把整段旧历史再次带过去。

![本地只重新应用自己的改动，接到上游的新历史之后](./images/upstream-recovered.png)

如果已经 `fetch`，现在的 `origin/main` 就不再是旧边界。可以用 `git reflog show origin/main` 查下载前的位置，核对后再建立 `old-upstream`，不能直接把新位置当作旧位置。

这个例子不覆盖已经产生额外合并、或无法确定哪些提交属于自己的情况。恢复时保留备份分支，先查清提交范围；更多情况见 [Git 手册的上游变基恢复说明](https://git-scm.com/docs/git-rebase#_recovering_from_upstream_rebase)。
