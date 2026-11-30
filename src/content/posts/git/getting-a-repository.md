---
title: Git：从本地目录或已有项目开始
image: ./images/repository-cover.webp
published: 2026-11-30
description: 新建一个笔记仓库并保存第一版文件，或克隆已有项目，检查本地历史与远程地址。
tags: [Git]
category: Git
slug: git/getting-a-repository
series: Git 入门与分支
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Git/Git%20%E5%9F%BA%E7%A1%80/%E8%8E%B7%E5%8F%96%20Git%20%E4%BB%93%E5%BA%93/
---

如果手上已经有文件，想从今天开始记录版本，用 `git init`。如果项目已经有仓库，想接着工作，用 `git clone`。

下面是两种独立的开始方式，选择符合自己情况的一种即可。后续文章都用一个叫 `notes` 的笔记项目举例。

## 新建自己的练习仓库

在准备存放项目的位置打开终端：

```bash
mkdir notes
cd notes
git init -b main
```

`git init -b main` 初始化仓库，并把初始分支命名为 `main`。目录中会出现隐藏的 `.git`，Git 用它保存历史和配置。如果已有 `notes` 目录，直接进入它再初始化即可。

接着用编辑器在项目中创建 `README.md`，保存以下内容：

```markdown title="README.md"
# 学习笔记

这里记录学习过程中的例子。
```

检查状态：

```bash
git status --short
```

```text
?? README.md
```

`??` 表示这是未跟踪的新文件。**初始化仓库还没有保存任何文件版本**，需要选择内容并创建第一次提交：

```bash
git add README.md
git commit -m "Add initial notes"
```

如果 Git 提示不知道作者身份，先完成[姓名和邮箱配置](../configuration/)，再重新提交。

## 确认第一版已经保存

```bash
git log --oneline -1
git status
```

第一条应显示一条说明为 `Add initial notes` 的记录，编号由你的仓库实际生成。第二条会显示当前分支是 `main`；没有其他编辑时，还会显示：

```text
nothing to commit, working tree clean
```

这表示当前没有待提交的变化。以后继续编辑文件，Git 也不会自动提交；每保存一个有意义的版本，都要再次选择内容并提交。

## 克隆已有项目

如果要接手一个已有仓库，在项目父目录执行下面的命令。把 `<仓库地址>` 整段替换成实际 URL，例如团队提供的 HTTPS 地址：

```bash
git clone <仓库地址> notes
cd notes
```

命令会创建 `notes` 目录。它应当尚不存在，或者是一个空目录；不要在上面已经建好仓库的目录中重复操作。

普通克隆会下载项目历史，准备远端默认分支的工作区文件，并把这个远程仓库记作 `origin`。`notes` 是你指定的本地目录名，省略时由仓库地址决定。

进入后检查：

```bash
git branch --show-current
git remote -v
git log --oneline -3
```

这三条分别回答：当前在哪个分支、远程地址是什么、最近有哪些提交。如果克隆的是空仓库，就还没有日志可看，需要先创建文件并提交。

| 结果 | 初始化 `git init` | 普通克隆 `git clone` |
| --- | --- | --- |
| 项目文件 | 使用当前目录的文件 | 从仓库准备默认分支文件 |
| 历史 | 从自己的第一次提交开始 | 已有历史可在本地查看 |
| 远程地址 | 需要时再添加 | 默认配置为 `origin` |

仓库建立好以后，下一步是[检查修改并创建提交](../recording-changes/)。
