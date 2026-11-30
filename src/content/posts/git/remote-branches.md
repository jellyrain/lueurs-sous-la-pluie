---
title: Git：分清本地分支、远程分支与上游
image: ./images/remote-branches-cover.webp
published: 2026-11-30
description: 看懂 main 与 origin/main 为什么不同步，接手同事的分支，设置上游并清理远端分支。
tags: [Git]
category: Git
slug: git/remote-branches
series: Git 入门与分支
seriesOrder: 10
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Git/Git%20%E5%88%86%E6%94%AF/%E8%BF%9C%E7%A8%8B%E5%88%86%E6%94%AF/
---

同事已经推送了新版本，你执行 `git fetch origin` 后，文件却没变。原因是下载只更新了本地保存的远程记录，还没把它合到自己的分支。

先分清三个位置：

| 名称 | 在哪里、做什么 | 何时变化 |
| --- | --- | --- |
| 本地 `main` | 自己开发使用的分支 | 在这里提交、合并或变基时 |
| 本地 `origin/main` | 记录上次同步时远端 `main` 的位置，称为远程跟踪分支 | 与远程同步时，例如 `fetch` |
| 服务器上的 `main` | 远程仓库实际保存的分支 | 有人推送，或服务端更新它时 |

`origin/main` 是本地数据，断网也能查看。它不会实时显示服务器状态。

## 从克隆到再次下载，发生了什么

下面三张图的主分支叫 `master`，对应本文命令中的 `main`；`origin` 都表示克隆时配置的远程仓库。

刚克隆时，本地分支和远程跟踪分支通常指向服务器当时的同一次提交：

![克隆完成时，本地 master 与 origin/master 指向刚下载的提交](./images/remote-after-clone.png)

随后自己在本地提交，同事也向服务器提交。还没再次下载时，`origin/master` 仍停在旧位置：

![本地和服务器各自出现新提交，远程跟踪记录仍保留上次同步的位置](./images/remote-before-fetch.png)

执行 `git fetch origin` 后，远程跟踪记录更新了，本地开发分支仍在自己的提交上：

![fetch 更新 origin/master，本地 master 保留自己的工作](./images/remote-after-fetch.png)

可以先比较双方有哪些独有提交：

```bash
git log --oneline main..origin/main
git log --oneline origin/main..main
```

第一条看远程记录里多了什么，第二条看本地多了什么。需要整合时再选择合并或[变基](../rebasing/)。

## 发布自己的功能分支

假设当前已经在 `add-links` 上完成并提交了修改：

```bash
git push -u origin add-links
```

它把本地 `add-links` 发布到服务器，并设置上游为 `origin/add-links`。以后 Git 可以显示它们相差几次提交。

如果远端必须使用另一个名字，可以显式指定：

```bash
git push -u origin add-links:reading-links
```

冒号前是本地分支，后面是远端目标分支。这个例子会让本地 `add-links` 跟踪 `origin/reading-links`。上面是两种可选写法，不必都执行。

同名且设置了上游时，常见默认配置下直接 `git push` 就能推送。名字不同时，默认的 `push.default=simple` 通常会拒绝不带分支参数的推送；继续明确写出来源和目标即可。具体规则见 [Git push 手册](https://git-scm.com/docs/git-push)。

## 接手同事已经发布的分支

先下载，再查看远程跟踪分支：

```bash
git fetch origin
git branch -r
```

如果能看到 `origin/add-links`，而本地还没有 `add-links`，创建本地分支并设置上游：

```bash
git switch --track origin/add-links
```

你随后编辑和提交的是本地 `add-links`。服务器上的分支仍需要通过推送更新。

希望本地使用不同名字时，可以改用 `git switch -c reading-links --track origin/add-links`。如果本地分支已经存在，切换过去后设置对应关系：

```bash
git switch add-links
git branch --set-upstream-to=origin/add-links
```

设置上游只记录对应关系，不会下载、合并或上传任何内容。

## ahead 和 behind 具体表示什么

```bash
git fetch origin
git branch -vv
```

可能看到：

```text
* add-links 93b412c [origin/add-links: ahead 2, behind 1] Add reading links
```

`ahead 2` 表示本地有两次提交尚未包含在上游记录中，`behind 1` 表示上游记录有一次提交本地尚未包含。两边都非零，通常意味着已经分叉。

这些数字根据本地数据计算。先 `fetch`，再查看，才能反映刚下载到的服务器状态。

## 分别清理远端与本地分支

功能已合入主分支，团队也不再需要远端 `add-links` 时，可以删除：

```bash
git push origin --delete add-links
```

这条命令操作的是服务器。自己的本地分支仍在，需要时在其他分支上用 `git branch -d add-links` 删除。

其他协作者本地可能还显示已经不存在的远程分支。执行下面的命令，下载更新并清理这些过期记录：

```bash
git fetch --prune origin
```

它清理的是 `origin/...` 这样的远程跟踪记录，不会删除你的本地功能分支。

如果还连接了第二个仓库，例如 `upstream`，执行 `git fetch upstream` 后会有独立的 `upstream/main`。每个远程简称都维护自己的记录，不会互相代替。
