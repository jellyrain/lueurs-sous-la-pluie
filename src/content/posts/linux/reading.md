---
title: "Linux：查看文本并追踪日志"
image: "./images/reading-cover.webp"
published: 2026-12-01
description: "用分页、行首行尾和计数命令阅读文本，比较 tail 按文件与按名称追踪。"
tags: ["Linux"]
category: "Linux"
slug: "linux/reading"
series: "Linux 日常操作"
seriesOrder: 4
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E5%91%BD%E4%BB%A4/"
---

日志有几万行，直接 `cat` 会让终端快速滚动；只看最后几行，又可能错过错误前的上下文。阅读文本时，先决定需要整份、局部还是持续追加的内容。

## 准备同一份数据

在自己的目录中创建练习日志：

```bash
mkdir -p "$HOME/linux-lab/reading"
cd "$HOME/linux-lab/reading"
printf '%s\n' 'INFO start' 'WARN retry' 'INFO ready' 'ERROR timeout' > app.log
```

查看全部并加行号：

```bash
cat -n app.log
```

```text
     1  INFO start
     2  WARN retry
     3  INFO ready
     4  ERROR timeout
```

`cat` 将文件内容送到标准输出。它也能连接多个文件，但不会自动插入文件名或分隔行；内容没有结尾换行时，连接结果可能紧挨在一起。

## 大文件用分页器

如果安装了 `less`：

```bash
less app.log
```

| 按键 | 作用 |
| --- | --- |
| 空格 / b | 下一页 / 上一页 |
| `/ERROR` | 向后搜索 `ERROR` |
| n / N | 下一个 / 反向查找匹配 |
| g / G | 文件开头 / 末尾 |
| q | 退出 |

`more` 也是分页工具，交互能力随实现有所不同。不要把查看文本与编辑文本混淆；`less` 中的搜索不会改写日志。

## 只取开头、结尾或指定范围

```bash
head -n 2 app.log
tail -n 2 app.log
tail -n +3 app.log
```

三次结果依次是前两行、最后两行、从第三行到结尾。`tail -n 3` 与 `tail -n +3` 含义不同：前者是最后三行，后者从第三行开始。

想选第二到第三行，可以使用：

```bash
sed -n '2,3p' app.log
```

```text
WARN retry
INFO ready
```

更复杂的选择与替换见[sed](/lueurs-sous-la-pluie/posts/shell/sed/)。

## 追踪正在追加的文件

在一个终端运行：

```bash
tail -f app.log
```

另一个终端进入同一目录，再追加一行：

```bash
printf '%s\n' 'INFO next request' >> app.log
```

追踪终端会显示新增内容，用 Ctrl+C 结束追踪。在 GNU `tail` 中，`-f` 默认跟随已打开的文件描述符。日志被重命名后，它可能继续读旧文件；如果程序开始写同名的新文件，`tail -F app.log` 会按名称重试并跟踪替换后的文件。

按描述符追踪时，路径被删除不代表立刻停止读取：文件仍可能被其他进程保持打开。这也是“目录里看不到文件，磁盘空间却没有释放”的常见线索。

## 分清行、单词、字符和字节

```bash
wc -l app.log
wc -w app.log
wc -c app.log
wc -m app.log
```

| 选项 | 统计对象 |
| --- | --- |
| `-l` | 换行符个数 |
| `-w` | 按空白分隔的词，不是中文分词结果 |
| `-c` | 字节数 |
| `-m` | 按当前 locale 解释的字符数 |

例如 `printf 'abc' | wc -l` 输出 `0`，因为没有换行符。UTF-8 中文的字节数通常也不等于字符数。GNU `wc -L` 统计最长显示行宽度，它与文件字节长度不是同一指标。

输出固定格式的文本时，本系列使用 `printf`。`echo -e` 对选项和转义的处理存在实现差异，不能把它当成所有环境中可靠的格式化接口。

参考：[GNU head](https://www.gnu.org/software/coreutils/manual/html_node/head-invocation.html)、[GNU tail](https://www.gnu.org/software/coreutils/manual/html_node/tail-invocation.html)、[GNU wc](https://www.gnu.org/software/coreutils/manual/html_node/wc-invocation.html)。
