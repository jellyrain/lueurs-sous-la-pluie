---
title: Hadoop：搭建三节点实验集群
image: ./images/cluster-cover.webp
published: 2026-12-01
description: 配置 SSH、HDFS、YARN 与 MapReduce，启动三节点集群并提交首个任务。
tags: [Hadoop]
category: Hadoop
slug: hadoop/cluster
series: Hadoop 入门与集群搭建
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hadoop%E5%AE%8C%E5%85%A8%E5%88%86%E5%B8%83%E5%BC%8F%E6%90%AD%E5%BB%BA/
---

单机命令可用之后，需要让三台机器使用一致的配置，并知道服务各自运行在哪里。本例使用 hadoop102、hadoop103、hadoop104 三台隔离的实验虚拟机；所有示例路径保持一致，先启动服务，再用实际读写和任务结果检查集群。

## 规划三台机器上的服务

先完成[环境准备](../environment/)。本例固定 Hadoop 3.1.3、Java 8，并使用以下布局：

| 主机 | 服务 |
| --- | --- |
| hadoop102 | NameNode、DataNode、NodeManager、JobHistoryServer |
| hadoop103 | ResourceManager、DataNode、NodeManager |
| hadoop104 | SecondaryNameNode、DataNode、NodeManager |

这是一套不含 NameNode HA 的实验集群。SecondaryNameNode 负责检查点，不能替代 Standby NameNode。

## 配置 SSH 与软件分发

`start-dfs.sh` 所在的 hadoop102 需要以 `hadoop` 用户 SSH 到相关节点；`start-yarn.sh` 所在的 hadoop103 需要 SSH 到各 NodeManager。生成密钥并只分发公钥：

```bash
ssh-keygen -t ed25519
ssh-copy-id hadoop@hadoop102
ssh-copy-id hadoop@hadoop103
ssh-copy-id hadoop@hadoop104
```

按提示核对目标指纹。保留私钥权限；私钥不应复制到其他主机。`authorized_keys` 保存允许登录的公钥，`known_hosts` 保存已核对的服务器主机密钥。

![SSH 公钥登录的参与方](./images/cluster-7860972c51.png)

图中客户端持有私钥，目标机器用已登记的公钥验证登录请求。服务端主机密钥验证属于另一条信任关系。

先在各机建立相同目录，再在 hadoop102 分发安装内容：

```bash
scp -r /opt/module/jdk8 hadoop103:/opt/module/
rsync -av /opt/module/hadoop-3.1.3/ hadoop103:/opt/module/hadoop-3.1.3/
rsync -av /opt/module/jdk8/ hadoop104:/opt/module/jdk8/
rsync -av /opt/module/hadoop-3.1.3/ hadoop104:/opt/module/hadoop-3.1.3/
```

`rsync -a` 保留常用属性，`-v` 显示过程；源目录末尾 `/` 表示复制目录内容。rsync 根据选项和传输方式决定跳过、重传或差量传输，并非所有场景都比 scp 快。`--version` 查看版本，`-u` 跳过接收端较新的文件，`-q` 减少输出。

## 配置 HDFS

编辑 `$HADOOP_CONF_DIR/core-site.xml`：

```xml
<configuration>
  <property><name>fs.defaultFS</name><value>hdfs://hadoop102:9820</value></property>
  <property><name>hadoop.tmp.dir</name><value>/data/hadoop/tmp</value></property>
</configuration>
```

编辑 `hdfs-site.xml`：

```xml
<configuration>
  <property><name>dfs.replication</name><value>3</value></property>
  <property><name>dfs.namenode.name.dir</name><value>file:///data/hadoop/nn</value></property>
  <property><name>dfs.datanode.data.dir</name><value>file:///data/hadoop/dn</value></property>
  <property><name>dfs.namenode.checkpoint.dir</name><value>file:///data/hadoop/checkpoint</value></property>
  <property><name>dfs.namenode.http-address</name><value>hadoop102:9870</value></property>
  <property><name>dfs.namenode.secondary.http-address</name><value>hadoop104:9868</value></property>
</configuration>
```

端口是这套配置的约定。HTTP 页面与 RPC 端口用途不同，不应仅按 Hadoop 大版本推断实际监听地址。

## 配置 YARN 与 MapReduce

编辑 `yarn-site.xml`：

```xml
<configuration>
  <property><name>yarn.resourcemanager.hostname</name><value>hadoop103</value></property>
  <property><name>yarn.nodemanager.aux-services</name><value>mapreduce_shuffle</value></property>
  <property><name>yarn.nodemanager.resource.memory-mb</name><value>4096</value></property>
  <property><name>yarn.scheduler.minimum-allocation-mb</name><value>512</value></property>
  <property><name>yarn.scheduler.maximum-allocation-mb</name><value>4096</value></property>
  <property><name>yarn.nodemanager.env-whitelist</name><value>JAVA_HOME,HADOOP_COMMON_HOME,HADOOP_HDFS_HOME,HADOOP_CONF_DIR,CLASSPATH_PREPEND_DISTCACHE,HADOOP_YARN_HOME,HADOOP_MAPRED_HOME</value></property>
  <property><name>yarn.log-aggregation-enable</name><value>true</value></property>
  <property><name>yarn.log.server.url</name><value>http://hadoop102:19888/jobhistory/logs</value></property>
  <property><name>yarn.log-aggregation.retain-seconds</name><value>604800</value></property>
</configuration>
```

4096 MiB 只是本实验的 NodeManager 预算，机器必须为系统和其他守护进程留下足够内存。保留默认的内存检查；不要把关闭物理、虚拟内存检查当成通用安装步骤。

编辑 `mapred-site.xml`：

```xml
<configuration>
  <property><name>mapreduce.framework.name</name><value>yarn</value></property>
  <property><name>mapreduce.application.classpath</name><value>$HADOOP_MAPRED_HOME/share/hadoop/mapreduce/*:$HADOOP_MAPRED_HOME/share/hadoop/mapreduce/lib/*</value></property>
  <property><name>mapreduce.jobhistory.address</name><value>hadoop102:10020</value></property>
  <property><name>mapreduce.jobhistory.webapp.address</name><value>hadoop102:19888</value></property>
</configuration>
```

在 `hadoop-env.sh` 中已有 `JAVA_HOME`，并补充供容器使用的安装路径：

```bash
export HADOOP_MAPRED_HOME=/opt/module/hadoop-3.1.3
```

`workers` 每行一个 NodeManager/DataNode 主机名：

```text
hadoop102
hadoop103
hadoop104
```

将配置同步到其他两台机器，确认各机数据目录归 `hadoop` 用户所有：

```bash
rsync -av "$HADOOP_CONF_DIR/" hadoop103:/opt/module/hadoop-3.1.3/etc/hadoop/
rsync -av "$HADOOP_CONF_DIR/" hadoop104:/opt/module/hadoop-3.1.3/etc/hadoop/
```

## 首次初始化并启动

**仅对尚无任何数据的新集群**，在 hadoop102 格式化一次：

```bash
hdfs namenode -format
start-dfs.sh
ssh hadoop103 /opt/module/hadoop-3.1.3/sbin/start-yarn.sh
mapred --daemon start historyserver
```

已有集群报错时不能通过重新格式化、删除 data 目录来修复，否则会破坏元数据与块之间的关系。故障处理先保留目录和日志，参见[故障检查](../../hdfs/recovery/)。

## 用实际请求检查服务

```bash
hdfs dfsadmin -report
yarn node -list
hdfs dfs -mkdir -p /user/hadoop/demo/input
printf 'hello hadoop\nhello hdfs\n' > /tmp/words.txt
hdfs dfs -put /tmp/words.txt /user/hadoop/demo/input/
hadoop jar "$HADOOP_HOME/share/hadoop/mapreduce/hadoop-mapreduce-examples-3.1.3.jar" \
  wordcount /user/hadoop/demo/input /user/hadoop/demo/wordcount-1
hdfs dfs -cat '/user/hadoop/demo/wordcount-1/part-r-*'
```

输出应包含以下词频，字段之间是制表符：

```text
hadoop  1
hdfs    1
hello   2
```

再次运行应换一个不存在的输出目录。浏览器可查看 `http://hadoop102:9870`、`http://hadoop103:8088` 和 `http://hadoop102:19888`，分别核对 HDFS、YARN 与作业历史。

关闭时先停作业历史服务，再停 YARN 和 HDFS：

```bash
mapred --daemon stop historyserver
ssh hadoop103 /opt/module/hadoop-3.1.3/sbin/stop-yarn.sh
stop-dfs.sh
```

若只调试单个组件，可在对应主机执行 `hdfs --daemon start datanode`、`yarn --daemon start nodemanager` 等命令，将 `start` 换为 `stop` 停止该组件。

配置含义与服务启动顺序见 [Hadoop 3.1.3 Cluster Setup](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-common/ClusterSetup.html)。
