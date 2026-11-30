---
title: Git：把本地提交同步到远程仓库
image: ./images/remotes-cover.webp
published: 2026-11-30
description: 添加远程地址、推送第一批提交，再下载别人的更新，处理双方都有新提交时的同步。
tags: [Git]
category: Git
slug: git/remotes
series: Git 入门与分支
seriesOrder: 7
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Git/Git%20%E5%9F%BA%E7%A1%80/%E8%BF%9C%E7%A8%8B%E4%BB%93%E5%BA%93%E7%9A%84%E4%BD%BF%E7%94%A8/
---

在电脑上执行 `git commit` 后，版本保存在本地。想让同事拿到这些提交，或者把项目放到另一台电脑上继续写，需要把它们推送到共享的**远程仓库**。

下面假设本地 `notes` 项目已经有提交，当前分支叫 `main`。如果仓库使用 `master`，把命令中的分支名相应替换。

## 把远程地址记作 origin

先在 GitHub、GitLab 或团队服务上准备一个有写权限的仓库。对于已有本地历史的项目，下面的首次推送例子假设远端是空仓库，没有另外生成 README 或许可证提交。

复制服务提供的仓库地址，在本地项目中执行：

```bash
git remote add origin <仓库地址>
git remote -v
```

把 `<仓库地址>` 整段替换成实际 URL。检查结果类似：

```text
origin  https://example.com/team/notes.git (fetch)
origin  https://example.com/team/notes.git (push)
```

`origin` 是本地为地址起的简称，`fetch` 表示下载地址，`push` 表示上传地址。添加地址本身不会传输任何提交。

如果项目通过 `git clone` 得到，通常已经有 `origin`，直接检查即可。地址写错时，用 `git remote set-url origin <正确地址>` 修改。

## 第一次推送

```bash
git push -u origin main
```

Git 上传本地 `main` 所需的提交和文件数据，并在服务器上创建或更新 `main`。`-u` 同时记录本地分支与 `origin/main` 的对应关系，称为设置**上游**。

完成后，本地提交和远程仓库才有了同步过的版本。未提交的编辑和未跟踪文件不会随这条命令上传。

如果这里出现认证或权限错误，需要按远程服务的提示配置凭据；它与提交署名中的 `user.name`、`user.email` 是两回事。

## 下载更新，先看别人做了什么

假设同事推送了新提交 B，而自己的 `main` 还在 A。运行：

```bash
git fetch origin
git log --oneline HEAD..origin/main
```

`fetch` 下载新数据，并更新本地的 `origin/main` 记录。`HEAD..origin/main` 列出远程记录中有、当前提交历史中还没有的提交。

下载后的位置是：

```text
A --- B
↑     ↑
main  origin/main
```

**自己的 `main` 和工作区文件还没有更新。** 确认当前在 `main`，并提交或妥善保存手上的编辑后，再执行：

```bash
git merge --ff-only origin/main
```

本例中，B 直接延续 A，Git 只需让 `main` 前进到 B，叫作**快进（fast-forward）**。`--ff-only` 要求只能这样更新，双方已经分叉时就会停止。

如果不需要先检查日志，在同样的前提下，也可以用一条命令完成下载和快进：

```bash
git pull --ff-only origin main
```

## 推送被拒绝，先检查双方历史

你在 A 后面提交了 C，同事也在 A 后面提交了 B，并且先推到了服务器。此时普通推送可能报告 `rejected`、`fetch first` 或 `non-fast-forward`。

服务器上的 B 不在本地 C 的历史中，直接用 C 更新远端会绕开对方的提交，因此 Git 拒绝了这次更新。

先下载并查看：

```bash
git fetch origin
git log --graph --oneline --decorate main origin/main
```

确认这些都是需要保留的工作后，可以在工作区干净的 `main` 上合并：

```bash
git merge origin/main
```

不同位置的改动通常可以自动合起来；遇到冲突时，按[创建分支并合并改动](../branch-and-merge/)中的步骤处理。合并完成后检查文件、运行项目需要的验证，再推送：

```bash
git push origin main
```

合并后的提交包含双方历史，普通推送就能保留同事的工作。之后也可能在推送前又有人更新服务器，那就再次下载、核对并处理。

`git pull` 把下载和整合历史放在一起，整合方式由参数与配置决定；`--rebase` 会采用后文介绍的[变基](../rebasing/)。行为细节见 [Git pull 手册](https://git-scm.com/docs/git-pull)。

## 一个项目可以保存多个远程地址

例如 `origin` 是自己有写权限的仓库，还想下载原项目的更新，可以增加 `upstream`：

```bash
git remote add upstream <原项目仓库地址>
git fetch upstream
```

之后 `origin/main` 和 `upstream/main` 分别记录两个仓库的状态。这里的远程简称 `upstream`，与“某个本地分支设置了上游”是两个相关但不同的概念。

不再需要某个地址时，可以改名或移除：

```bash
git remote rename upstream source
git remote remove source
```

移除的是本地保存的远程配置及相关跟踪记录，服务器上的仓库仍然存在。
