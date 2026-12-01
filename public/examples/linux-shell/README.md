# Bash 与文本处理练习

这些文件对应站内的 Bash 与命令行文本处理教程。使用 Bash 执行 `.sh` 文件，使用 awk 的 `-f` 读取 `.awk` 程序；不是所有脚本都适用于 `/bin/sh`。

| 文件 | 练习 |
| --- | --- |
| `hello.sh` | 解释器、参数默认值、直接执行 |
| `environment.sh` | 在子进程执行与 source 的区别 |
| `args.sh` | 原样保留位置参数 |
| `require-one.sh` | 验证参数数量 |
| `list-notes.sh` | 枚举目录中的普通文本文件 |
| `sum.sh` | 返回状态与标准输出，非负十进制整数 |
| `count-lines.sh` | 输入验证、临时文件、失败处理与清理 |
| `summary.awk` | 校验三列记录并按用户汇总 |
| `visits.tsv` | 真正以 Tab 分隔的五条样例记录 |
| `colors.txt`、`app.log`、`settings.txt` | 计数、grep、sed 练习输入 |

在保存这些文件的目录运行：

```bash
bash hello.sh 'new reader'
bash args.sh 'reading notes.txt' '*.txt'
bash require-one.sh 'reading notes.txt'
bash sum.sh 08 2
bash count-lines.sh colors.txt counts.txt
cat counts.txt
LC_ALL=C awk -f summary.awk visits.tsv > summary.unsorted
LC_ALL=C sort summary.unsorted
```

`count-lines.sh` 使用 GNU Coreutils，拒绝含换行的路径参数；输出目录必须存在，目标不能是符号链接、非普通文件或输入自身。练习前查看脚本正文与对应文章的运行条件。

`list-notes.sh` 接收一个目录参数，输出其中普通 `.txt` 文件的路径和数量。脚本本身不会递归遍历或删除文件。

语法检查可以用 `bash -n 文件.sh`；它不会运行程序，也不保证依赖和数据正确。Linux 的账户、挂载、systemd、网络和防火墙示例有各自的系统前提，不包含在这一组普通用户脚本中。
