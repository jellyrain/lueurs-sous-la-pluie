---
title: Hadoop：用脚本分发配置与启停服务
image: ./images/scripts-cover.webp
published: 2026-12-01
description: 编写文件分发、服务启停和 Java 进程检查脚本，减少集群维护时的重复操作。
tags: [Hadoop]
category: Hadoop
slug: hadoop/scripts
series: Hadoop 入门与集群搭建
seriesOrder: 4
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hadoop%E5%B8%B8%E7%94%A8%E8%84%9A%E6%9C%AC/
---

修改一次配置就逐台登录、复制文件、启动服务，很容易漏掉某一台。把重复步骤放进脚本之后，仍要保留每台机器的执行结果和失败状态，才能判断整组操作是否完成。

## 约定脚本运行环境

先完成[三节点集群](../cluster/)。脚本使用 Bash，主机名固定为 `hadoop102`、`hadoop103`、`hadoop104`，以 `hadoop` 用户运行。将脚本保存到 `~/bin` 并把该目录加入 PATH；目录名字本身不会使脚本自动全局可用。

## 分发文件：xsync

下面支持多个文件或目录，目标使用相同绝对路径；为便于审查远程命令，只接受由字母、数字、下划线、点、横线和斜线组成的路径。源文件不会被删除，接收端多余文件也不会被自动删除。

```bash
#!/usr/bin/env bash
set -euo pipefail
(( $# > 0 )) || { echo '用法: xsync 文件或目录 ...' >&2; exit 2; }
hosts=(hadoop103 hadoop104)
for source in "$@"; do
  [[ -e "$source" ]] || { echo "不存在: $source" >&2; exit 1; }
  parent=$(cd -- "$(dirname -- "$source")" && pwd -P)
  name=$(basename -- "$source")
  absolute="$parent/$name"
  [[ "$absolute" =~ ^/[A-Za-z0-9_./-]+$ ]] || {
    echo "路径包含不支持的字符: $absolute" >&2; exit 2;
  }
  for host in "${hosts[@]}"; do
    printf '分发 %s -> %s\n' "$absolute" "$host"
    ssh "$host" "mkdir -p -- '$parent'"
    rsync -av -- "$absolute" "$host:$parent/"
  done
done
```

在 hadoop102 运行：

```bash
chmod +x ~/bin/xsync
xsync /opt/module/hadoop-3.1.3/etc/hadoop/core-site.xml
```

目标用户必须有写权限。`set -e` 使脚本在 SSH 或 rsync 失败时停止，避免失败后仍显示整组成功。首次使用先用一个测试文件检查目的目录；SSH 主机身份验证仍应正常开启。

## 启停服务：myhadoop

此脚本遵循前文的服务布局，使用绝对命令路径，不依赖远程交互 Shell 的 PATH：

```bash
#!/usr/bin/env bash
set -euo pipefail
install=/opt/module/hadoop-3.1.3
case "${1:-}" in
  start)
    ssh hadoop102 "$install/sbin/start-dfs.sh"
    ssh hadoop103 "$install/sbin/start-yarn.sh"
    ssh hadoop102 "$install/bin/mapred --daemon start historyserver"
    ;;
  stop)
    ssh hadoop102 "$install/bin/mapred --daemon stop historyserver"
    ssh hadoop103 "$install/sbin/stop-yarn.sh"
    ssh hadoop102 "$install/sbin/stop-dfs.sh"
    ;;
  *) echo '用法: myhadoop start|stop' >&2; exit 2 ;;
esac
```

```bash
chmod +x ~/bin/myhadoop
myhadoop start
hdfs dfsadmin -report
yarn node -list
```

启停命令返回与服务健康是两个检查点；节点报告和一次真实任务能进一步验证集群是否可用。

## 查看各机 Java 进程：jpsall

```bash
#!/usr/bin/env bash
set -uo pipefail
status=0
for host in hadoop102 hadoop103 hadoop104; do
  printf '\n主机: %s\n' "$host"
  ssh "$host" /opt/module/jdk8/bin/jps -l || status=1
done
exit "$status"
```

```bash
chmod +x ~/bin/jpsall
jpsall
```

`jps` 显示当前用户可见的 JVM 进程，不代表端口、数据块或应用运行正常。脚本会继续检查其余机器，并通过退出码保留 SSH 失败信息。

Hadoop 自带脚本与 workers 的作用见 [Hadoop 集群部署文档](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-common/ClusterSetup.html)。
