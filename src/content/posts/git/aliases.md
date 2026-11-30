---
title: Git：给常用命令设置别名
image: ./images/aliases-cover.webp
published: 2026-11-30
description: 把常用状态查询、提交检查和日志命令保存成短写法，并查看、修改或移除已有别名。
tags: [Git]
category: Git
slug: git/aliases
series: Git 入门与分支
seriesOrder: 13
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Git/Git%20%E5%9F%BA%E7%A1%80/%E5%91%BD%E4%BB%A4%E5%88%AB%E5%90%8D/
---

每次查看提交图都输入 `git log --graph --oneline --decorate --all`，确实有点长。可以把它保存成 `git lg`，以后少敲几个参数。

Git 的**别名**只是命令的短写法，使用时仍然以 `git` 开头。先熟悉完整命令，再为自己经常使用的组合设置简称，比较容易看懂它会做什么。

## 先保存两个查看命令

```bash
git config --global alias.st "status --short"
git config --global alias.lg "log --graph --oneline --decorate --all"
```

设置后可以在仓库里运行：

```bash
git st
git lg
```

它们分别展开为 `git status --short` 和上面的提交图命令。`--global` 让当前用户的各个仓库都可使用；只想为一个项目设置，就在仓库内换成 `--local`。

## 参数可以接在别名后面

例如把查看最近一次提交设为 `last`：

```bash
git config --global alias.last "log -1"
git last --stat
```

最后一条相当于 `git log -1 --stat`，会展示最近一次提交和文件改动统计。

提交也可以缩写：

```bash
git config --global alias.ci commit
git ci -m "Add reading links"
```

这仍然只提交暂存区准备好的内容。短写法不会改变 `commit` 的行为。

## 把取消暂存写成 unstage

在已经有提交的仓库中，可以设置：

```bash
git config --global alias.unstage "restore --staged --"
```

之后运行：

```bash
git unstage README.md
```

展开后是 `git restore --staged -- README.md`，取消这个文件的暂存，保留工作区编辑。这里的 `--` 用来明确后面的参数是路径。

如果想丢弃文件编辑，仍需要另选对应操作，不要因为别名短就忽略它原本的作用范围。

## 查看、修改和移除别名

列出所有别名及来源：

```bash
git config --show-origin --get-regexp "^alias\."
```

例如会看到类似记录：

```text
file:C:/Users/Rain/.gitconfig  alias.st status --short
file:C:/Users/Rain/.gitconfig  alias.lg log --graph --oneline --decorate --all
```

同一个别名想换写法，重新设置即可。例如希望状态输出包含分支信息：

```bash
git config --global alias.st "status --short --branch"
```

不再使用时，删除对应范围内的配置：

```bash
git config --global --unset alias.st
```

如果仓库还单独配置过同名别名，它仍可能生效，查看来源后再处理。分享命令给别人、写项目文档时，使用完整 Git 命令，对方就不需要先安装你的个人别名。
