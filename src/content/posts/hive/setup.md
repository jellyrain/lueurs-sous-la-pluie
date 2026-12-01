---
title: Hive：配置元数据库并使用 Beeline 查询
image: ./images/setup-cover.webp
published: 2026-12-01
description: 安装 Hive 3.1.2，初始化 MySQL 元数据，启动服务并用 Beeline 执行脚本。
tags: [Hive, Hadoop]
category: Hive
slug: hive/setup
series: Hive 入门与数据管理
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/Hive%E5%AE%89%E8%A3%85/
---

Hive 命令能启动，却可能因为元数据库未初始化、驱动缺失或服务地址不一致而无法查询。本篇依次准备元数据库、初始化 schema、启动服务，再分别执行一条 SQL 和一个脚本文件。

## 固定组件与目录

本例使用 **Hive 3.1.2、Hadoop 3.1.3、Java 8** 的隔离实验环境。Hive 3.x 已结束维护，本篇用于复现实验，不把这套历史版本作为新生产部署建议。版本归档与状态见 [Hive 下载说明](https://hive.apache.org/general/downloads/)。

先完成 Hadoop 集群和主机名解析。假设 Hive 服务放在 hadoop102，MySQL 元数据库位于实验网络可访问的 `mysql-host:3306`；该名字需替换为实际主机。使用独立数据库与账号，不使用 MySQL root 作为服务账户。

```bash
cd /opt/software
tar -xzf apache-hive-3.1.2-bin.tar.gz -C /opt/module
export HIVE_HOME=/opt/module/apache-hive-3.1.2-bin
export HADOOP_HOME=/opt/module/hadoop-3.1.3
export HADOOP_CONF_DIR="$HADOOP_HOME/etc/hadoop"
export PATH="$HIVE_HOME/bin:$PATH"
```

安装包与校验文件从 [Hive 3.1.2 归档](https://archive.apache.org/dist/hive/hive-3.1.2/)取得，并核验对应校验和。将环境变量保存到服务实际读取的配置中。

## 准备 MySQL 元数据库和驱动

由数据库管理员创建 `hive_metastore`、账号 `hive_meta`，并只授予该库所需权限。账号允许连接的来源应是实际 Hive 服务主机。具体认证、TLS 与字符集配置按所选 MySQL 版本核对。

从 MySQL 官方取得与数据库和 Java 8 匹配的 Connector/J，将其 jar 放到 `$HIVE_HOME/lib`。本例使用驱动类 `com.mysql.cj.jdbc.Driver`；不要把另一版本驱动类名和 jar 随意混用。

编辑 `$HIVE_HOME/conf/hive-site.xml`，将占位主机与密码替换为本地实验值，限制文件权限：

```xml
<configuration>
  <property><name>javax.jdo.option.ConnectionURL</name><value>jdbc:mysql://mysql-host:3306/hive_metastore</value></property>
  <property><name>javax.jdo.option.ConnectionDriverName</name><value>com.mysql.cj.jdbc.Driver</value></property>
  <property><name>javax.jdo.option.ConnectionUserName</name><value>hive_meta</value></property>
  <property><name>javax.jdo.option.ConnectionPassword</name><value>CHANGE_ME_LOCALLY</value></property>
  <property><name>hive.metastore.uris</name><value>thrift://hadoop102:9083</value></property>
  <property><name>hive.metastore.warehouse.dir</name><value>/user/hive/warehouse</value></property>
  <property><name>hive.server2.thrift.bind.host</name><value>hadoop102</value></property>
  <property><name>hive.server2.thrift.port</name><value>10000</value></property>
  <property><name>hive.server2.authentication</name><value>NONE</value></property>
  <property><name>hive.server2.enable.doAs</name><value>false</value></property>
  <property><name>hive.execution.engine</name><value>mr</value></property>
</configuration>
```

这里 NONE 与关闭 doAs 仅用于隔离的单服务账户练习，查询以 HiveServer2 的操作系统身份访问数据；不能把 Beeline 中填一个用户名当作完成生产认证。真实部署需要对应认证与授权方案。

## 初始化 schema 并准备 HDFS 权限

以本例服务用户 `hadoop` 执行：

```bash
schematool -dbType mysql -initSchema
schematool -dbType mysql -info
hdfs dfs -mkdir -p /user/hive/warehouse /tmp/hive
hdfs dfs -chmod 770 /user/hive/warehouse
hdfs dfs -chmod 1777 /tmp/hive
```

本例目录由创建者拥有；实际已有目录应由管理员检查所有者和授权。已经初始化的库不重复执行 initSchema，版本升级使用对应升级流程。保留 schema 验证，不用关闭版本检查掩盖不匹配。

元数据存到 MySQL 与是否运行独立 Metastore 服务是不同概念。本文明确启动远程 Metastore，因此 HiveServer2 使用 `hive.metastore.uris` 连接；不能只写这个 URI 而忘记启动目标服务。

## 启动两个服务，再连接 Beeline

在两个终端以同一服务账户分别运行，并观察启动日志：

```bash
hive --service metastore
```

```bash
hive --service hiveserver2
```

第三个终端连接：

```bash
beeline -u 'jdbc:hive2://hadoop102:10000/default' -n hadoop \
  --showHeader=true --outputformat=table
```

进入后执行：

```sql
SHOW DATABASES;
SELECT 1 AS connection_ok;
```

应看到 default 数据库和值 1。用 `!quit` 退出；Beeline 命令不是 SQL，不与 SQL 语句混在一起。

## 执行一条查询或脚本

```bash
beeline -u 'jdbc:hive2://hadoop102:10000/default' -n hadoop -e 'SELECT 1;'
printf 'SELECT upper("hive") AS product;\n' > /tmp/query.sql
beeline -u 'jdbc:hive2://hadoop102:10000/default' -n hadoop -f /tmp/query.sql
```

`-e` 执行语句，`-f` 执行脚本。Beeline 的表头和输出格式选项不等同于旧 Hive CLI 的 `hive.cli.print.*`。会话中可用 `SET 属性名;` 查看、`SET 属性名=值;` 设置允许修改的参数；配置文件、启动参数和会话设置需要分别检查。

如果日志提示多个 SLF4J binding，先确认实际 classpath，不应无条件重命名某个固定版本 jar。数据库驱动、schema、HDFS 权限、端口与认证错误也应分开排查。

步骤依据 [Hive Metastore Administration](https://hive.apache.org/docs/latest/admin/adminmanual-metastore-3-0-administration/)和 [HiveServer2 Clients](https://hive.apache.org/docs/latest/user/hiveserver2-clients/)。
