---
title: "Vim：编辑并保存文本文件"
image: "./images/vim-cover.webp"
published: 2026-12-01
description: "从模式切换开始，完成移动、修改、搜索替换、撤销与保存退出。"
tags: ["Linux"]
category: "Linux"
slug: "linux/vim"
series: "Linux 日常操作"
seriesOrder: 7
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/vim/"
---

通过终端打开一个配置文件后，最容易卡住的问题是：为什么键盘打出的字没有进入文件，又该怎样保存退出？Vim 用不同模式区分“输入文字”和“操作文字”。先完成一次小修改，再学习更多快捷键。

## 打开自己的练习文件

确认已安装 Vim，然后运行：

```bash
mkdir -p "$HOME/linux-lab/vim"
cd "$HOME/linux-lab/vim"
printf 'first line\nsecond line\n' > notes.txt
vim notes.txt
```

名为 `vi` 的程序可能是 Vim，也可能是其他实现。本篇明确使用 Vim，界面与可选功能以实际版本为准；可以用 `vim --version` 查看。

## 完成输入、保存和退出

刚进入时通常处于普通模式。按 `i` 进入插入模式，输入文字；按 Esc 回到普通模式。

在普通模式按 `:` 进入命令行，输入以下命令并按回车：

| 命令 | 结果 |
| --- | --- |
| `:w` | 保存当前文件 |
| `:q` | 退出当前窗口；有未保存修改时会拒绝 |
| `:wq` | 保存并退出 |
| `:q!` | 放弃当前缓冲区修改并退出 |
| `:w other.txt` | 将内容写到另一个文件名 |

感到模式混乱时，先按 Esc，再输入命令。编辑系统文件之前，先在自己的文件上完成这一整套动作；保存失败时先阅读错误提示，权限不足不应该靠给所有人写权限来解决。

## 普通模式中的移动与修改

| 按键 | 作用 |
| --- | --- |
| `h j k l` | 左、下、上、右移动 |
| `w` / `b` | 向后 / 向前移动一个词 |
| `0` / `$` | 行首 / 行尾 |
| `gg` / `G` | 文件开头 / 结尾 |
| `x` | 删除光标处字符 |
| `dd` | 删除当前行 |
| `yy`、`p` | 复制当前行，在后面粘贴 |
| `u`、Ctrl+R | 撤销、重做 |

普通模式中的数字通常是次数：`3j` 向下三行，`2dd` 删除两行。操作通常可以组合，例如 `dw` 删除到下一个词边界，`ciw` 修改光标所在单词并进入插入模式。

按 `v` 进入字符可视模式，移动光标选择文本，再按 `y` 复制或 `d` 删除；Esc 取消选择。复制删除涉及 Vim 寄存器，不保证自动同步到桌面剪贴板，是否支持系统剪贴板取决于编译与运行环境。

## 搜索和替换

普通模式输入 `/second` 并回车，向后搜索 `second`；用 `n` 找下一个、`N` 反向查找。

在 Vim 命令行运行：

```vim
:%s/second/next/gc
```

`%` 表示整个文件，`s` 做替换，`g` 处理一行中的所有匹配，`c` 在每次替换前确认。输入 `y` 接受当前项、`n` 跳过；先确认范围，再处理大批替换。

Vim 的搜索模式不是 JavaScript 正则表达式，某些分组和量词写法不同。需要了解某项语法时，在 Vim 中查询：

```vim
:help pattern
:help :substitute
```

## 养成可以核对的编辑过程

在命令行用 `:set number` 显示行号；使用 `:set list` 查看制表符、行尾等不可见字符，有助于判断配置文件里的空白。需要看文件编码或换行格式时，可查询 `:set fileencoding?` 和 `:set fileformat?`。

完成练习后用 `:wq` 退出，再运行：

```bash
cat -n notes.txt
```

这样可以确认修改确实写入了文件。Vim 自带的 `vimtutor` 在已安装相应教程时提供交互练习，也可以在编辑器中运行 `:help` 继续查阅。

参考：[Vim 用户手册](https://vimhelp.org/usr_toc.txt.html)、[Vim 官方文档入口](https://www.vim.org/docs.php)。
