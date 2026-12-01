---
title: "Linux：打包、压缩与还原文件"
image: "./images/archives-cover.webp"
published: 2026-12-01
description: "区分 tar 归档与 gzip 压缩，检查归档目录再还原到独立位置。"
tags: ["Linux"]
category: "Linux"
slug: "linux/archives"
series: "Linux 日常操作"
seriesOrder: 6
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E5%91%BD%E4%BB%A4/"
---

把一组目录发给别人时，通常需要两件事：先把多个文件归到一个容器里，再用压缩算法减少体积。`tar` 主要负责归档；`gzip` 负责压缩，`.tar.gz` 是两者组合的常见结果。

## 准备一份小目录

```bash
mkdir -p "$HOME/linux-lab/archives/project/notes"
cd "$HOME/linux-lab/archives"
printf 'project guide\n' > project/README.txt
printf 'first note\n' > project/notes/one.txt
```

## 创建并检查 tar 归档

```bash
tar -cf project.tar project
tar -tf project.tar
```

```text
project/
project/notes/
project/notes/one.txt
project/README.txt
```

实际顺序可能不同。`-c` 创建归档，`-t` 列出目录，`-f` 后面跟归档文件名。`-v` 只是显示处理过程，不是创建归档所必需的选项。

## 加上 gzip 压缩并还原到独立目录

```bash
tar -czf project.tar.gz project
tar -tzf project.tar.gz
mkdir restored
tar -xzf project.tar.gz -C restored
cmp project/README.txt restored/project/README.txt
```

`cmp` 没有输出并以状态 `0` 结束，说明两个文件内容一致。解包后的顶层目录仍是 `project`，因为归档中保存的名字以它开头。

| 选项 | 作用 |
| --- | --- |
| `-x` | 提取归档 |
| `-z` | 经过 gzip 处理 |
| `-C 目录` | 改变本次操作使用的目录，位置和后续参数相关 |
| `-f 文件` | 指定归档文件 |

`tar -cf` 本身不会把内容压成 gzip。创建归档时也不要把输出归档放进将要递归打包的目录中，以免把它自身纳入遍历。

## 单个文件的 gzip 操作

```bash
cp project/README.txt message.txt
gzip -k message.txt
gzip -dc message.txt.gz
```

```text
project guide
```

GNU gzip 的 `-k` 保留原文件；不加保留选项时，成功压缩普通文件通常会用 `.gz` 文件替代输入文件。`-d` 解压，`-c` 写到标准输出。`gunzip` 提供常见的解压调用方式。

压缩单个文件不会自动保留一个目录树。需要保存文件名、层级和多个文件时，先归档再压缩更合适。

## 需要 ZIP 格式时

如果已安装兼容的 `zip`、`unzip` 工具：

```bash
zip -r project.zip project
unzip -l project.zip
mkdir zip-restored
unzip project.zip -d zip-restored
```

ZIP 常用于跨平台交换；权限、链接、编码等元数据的保留和还原还取决于工具与目标文件系统，不能认为所有压缩格式都能完整替代系统备份。

## 提取前看清将写入哪些路径

先列归档，再提取到新的目录，可以更容易看清顶层结构与同名覆盖。对于不可信归档，还要检查绝对路径、`..` 路径、链接目标和异常体积；工具的防护选项和版本也有差异。不要给普通解包操作额外增加 root 权限，也不要随意关闭归档工具的路径保护。

参考：[GNU tar](https://www.gnu.org/software/tar/manual/tar.html)、[GNU gzip](https://www.gnu.org/software/gzip/manual/gzip.html)。
