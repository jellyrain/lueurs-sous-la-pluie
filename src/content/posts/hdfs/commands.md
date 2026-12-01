---
title: HDFS：在命令行上传、查询与整理文件
image: ./images/commands-cover.webp
published: 2026-12-01
description: 用 hdfs dfs 管理文件，区分本地路径与 HDFS 路径，并检查上传和删除结果。
tags: [HDFS, Hadoop]
category: HDFS
slug: hdfs/commands
series: HDFS 原理与文件操作
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/HDFS/HDFS%E6%93%8D%E4%BD%9C/
---

本地文件存在，并不意味着集群任务已经能读取它。本文从上传一份文本开始，依次检查目录、内容、空间和副本，再演示下载、移动与删除。执行命令前先分清哪些路径属于本地文件系统。

## 准备一份本地文件

先完成 Hadoop 3.1.3 客户端配置，以下以有权限的 `hadoop` 用户运行。`hdfs dfs` 是文件系统 Shell；`hadoop fs` 也可按 URI 访问配置的文件系统。使用 `hdfs dfs -help` 查询当前版本支持的选项，不使用已弃用的 `hadoop dfs`。

```bash
printf 'hello hadoop\nhello hdfs\n' > /tmp/notes.txt
hdfs dfs -mkdir -p /user/hadoop/files-demo
hdfs dfs -put /tmp/notes.txt /user/hadoop/files-demo/
hdfs dfs -ls /user/hadoop/files-demo
hdfs dfs -cat /user/hadoop/files-demo/notes.txt
```

最后应输出本地文件的两行文字。没有 URI 的目标路径按 `fs.defaultFS` 解释；`/tmp/notes.txt` 在 `-put` 的源位置则是本地路径。

## 上传、追加和下载

| 命令 | 数据方向与结果 |
| --- | --- |
| `-put` / `-copyFromLocal` | 本地复制到目标文件系统 |
| `-moveFromLocal` | 成功复制后删除本地源文件 |
| `-appendToFile` | 将本地内容追加到已有文件 |
| `-get` / `-copyToLocal` | 从目标文件系统复制到本地 |
| `-getmerge` | 合并多个源文件为一个本地文件 |

`-moveToLocal` 在该版 Shell 中未实现，下载后需要删除源文件时应另行确认并执行删除。

```bash
printf 'one more line\n' > /tmp/extra.txt
hdfs dfs -appendToFile /tmp/extra.txt /user/hadoop/files-demo/notes.txt
hdfs dfs -get /user/hadoop/files-demo/notes.txt /tmp/notes-downloaded.txt
cat /tmp/notes-downloaded.txt
```

预期下载文件有三行。重复执行时，本地目标若已存在会产生冲突；确认需要覆盖后才使用相应 `-f` 选项。

## 复制、移动和检查空间

```bash
hdfs dfs -cp /user/hadoop/files-demo/notes.txt /user/hadoop/files-demo/copy.txt
hdfs dfs -mv /user/hadoop/files-demo/copy.txt /user/hadoop/files-demo/renamed.txt
hdfs dfs -tail /user/hadoop/files-demo/notes.txt
hdfs dfs -du -h /user/hadoop/files-demo
hdfs dfs -count /user/hadoop/files-demo
hdfs dfs -df -h /
```

`-tail` 默认显示末尾 1 KiB，可加 `-f` 追踪追加。`-du` 的第一列是逻辑长度，第二列是包含冗余的数据空间消耗；它与文件系统整体剩余空间 `-df` 的含义不同。

## 权限、副本和删除

```bash
hdfs dfs -chmod 640 /user/hadoop/files-demo/notes.txt
hdfs dfs -stat '%n %b %r' /user/hadoop/files-demo/notes.txt
hdfs dfs -setrep -w 2 /user/hadoop/files-demo/notes.txt
```

副本调整是请求期望数量，`-w` 等待实际副本达到目标。集群必须具有足够的可用 DataNode、容量和合适的放置条件。`-chgrp` 修改组，`-chown` 修改所有者需要相应管理权限。

删除本例创建的副本文件：

```bash
hdfs dfs -rm /user/hadoop/files-demo/renamed.txt
hdfs dfs -ls /user/hadoop/files-demo
```

`-rm -r` 用于递归删除目录，`-rmdir` 只删除空目录。只有启用了回收站，普通删除才会进入 Trash；`-skipTrash` 会绕过它。不要把删除命令当作重新运行作业前的固定步骤，可以给每次输出使用新目录。

其他查询包括 `-head`、`-text`、`-checksum`、`-find`、`-test` 和 ACL 相关命令。需要时先执行 `hdfs dfs -help 命令名`，完整选项见 [File System Shell 3.1.3](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-common/FileSystemShell.html)。
