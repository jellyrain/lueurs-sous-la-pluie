---
title: Git：设置姓名、邮箱和默认分支
image: ./images/configuration-cover.webp
published: 2026-11-30
description: 完成第一次提交前的配置，检查实际使用的姓名和邮箱，再为单个项目覆盖默认设置。
tags: [Git]
category: Git
slug: git/configuration
series: Git 入门与分支
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Git/Git%20%E9%85%8D%E7%BD%AE/
---

在新电脑上提交前，Git 需要知道这条记录应该署谁的名字。先打开终端，确认能运行 Git：

```bash
git --version
```

如果提示找不到命令，先从 [Git 安装页面](https://git-scm.com/install/)选择对应系统的安装方式，安装后重新打开终端。能看到版本号，再继续下面的设置。

## 设置默认署名

把下面的姓名和邮箱换成自己的：

```bash
git config --global user.name "Rain"
git config --global user.email "rain@example.com"
```

`--global` 表示当前电脑用户的默认设置。之后创建提交时，这组姓名和邮箱会写入记录；已经创建的提交不会自动修改。

它们用于提交署名。连接 GitHub、GitLab 等服务时使用的登录凭据，需要按对应服务另行设置。

查看实际生效的值：

```bash
git config user.name
git config user.email
```

按上面的配置，输出分别是 `Rain` 和 `rain@example.com`。

## 让新仓库使用 main 作为初始分支

```bash
git config --global init.defaultBranch main
```

以后运行 `git init` 建立新仓库时，初始分支会叫 `main`。本系列的练习也使用这个名字。

这条设置只影响之后初始化的仓库，不会重命名已有分支。克隆别人的仓库时，仍然以那个仓库的默认分支为准。

## 选择填写提交说明的编辑器

运行 `git commit -m "说明"` 时，说明直接写在命令中。只运行 `git commit`，Git 就会打开编辑器供你填写。

如果平时使用 VS Code，并且终端能运行 `code`，可以设置：

```bash
git config --global core.editor "code --wait"
```

`--wait` 让 Git 等待你保存并关闭说明文件。否则图形编辑器可能刚打开，Git 就继续执行了。

使用其他编辑器时，换成它对应的启动命令。例如 Emacs 可以设置为 `git config --global core.editor emacs`。只设置自己使用的一种即可。

## 给工作项目单独设置邮箱

假设个人项目用私人邮箱，公司项目需要工作邮箱。进入公司项目的仓库目录后，执行：

```bash
git config --local user.email "rain@work.example"
```

这个仓库会优先使用工作邮箱，其他项目仍使用个人默认邮箱。常见的配置范围如下：

| 范围 | 选项 | 作用 |
| --- | --- | --- |
| 当前仓库 | `--local` | 只对这个仓库生效，通常存放在 `.git/config` |
| 当前用户 | `--global` | 为该用户的仓库提供默认值，常见位置是 `~/.gitconfig` |
| 整台电脑 | `--system` | 为所有用户提供设置，位置随安装方式而异 |

对于姓名、邮箱这样的单值设置，通常是仓库设置覆盖用户设置，用户设置覆盖系统设置。`~` 表示用户主目录。

## 配置不对时，查它从哪里来

如果明明改过默认邮箱，当前项目还是显示另一个值，查看来源：

```bash
git config --show-origin --get user.email
```

可能看到：

```text
file:.git/config    rain@work.example
```

这说明当前仓库单独设置过邮箱，应检查这里的配置。想取消这个覆盖，让它重新使用用户默认值，可以在仓库中执行：

```bash
git config --local --unset user.email
git config user.email
```

需要查看所有配置和来源时，用 `git config --list --show-origin`。不必记住所有选项，遇到具体问题再查 [Git 配置手册](https://git-scm.com/docs/git-config)。
