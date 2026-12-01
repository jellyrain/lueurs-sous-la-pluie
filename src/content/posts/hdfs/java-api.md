---
title: HDFS：用 Java 操作文件系统
image: ./images/java-api-cover.webp
published: 2026-12-01
description: 创建 Hadoop FileSystem 客户端，完成上传、下载、移动与文件详情查询。
tags: [HDFS, Hadoop]
category: HDFS
slug: hdfs/java-api
series: HDFS 原理与文件操作
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/HDFS/HDFS%E6%93%8D%E4%BD%9C/
---

程序需要自动上传数据时，可以通过 FileSystem 调用 HDFS。下面把配置、连接和关闭资源写清楚，再逐项完成文件操作；命令行与 Java 客户端最终访问的是同一个命名空间。

## 建立最小 Maven 项目

示例运行在配置好网络和权限的 Linux 客户端，使用 Java 8、Hadoop 3.1.3。创建 `pom.xml` 和 `src/main/java/demo/HdfsFiles.java`：

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <groupId>demo</groupId><artifactId>hdfs-demo</artifactId><version>1.0</version>
  <properties>
    <maven.compiler.source>8</maven.compiler.source>
    <maven.compiler.target>8</maven.compiler.target>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  </properties>
  <dependencies>
    <dependency>
      <groupId>org.apache.hadoop</groupId><artifactId>hadoop-client</artifactId><version>3.1.3</version>
    </dependency>
  </dependencies>
</project>
```

不需要为文件读写引入 JUnit。Windows 上运行还涉及本地原生库与权限支持；不要从不明来源取得 winutils 后双击作为环境验证。使用与依赖匹配的构建，或在 Linux 客户端运行本例。

## 完成上传、下载与列表查询

```java
package demo;

import java.net.URI;
import java.util.Arrays;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.BlockLocation;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.LocatedFileStatus;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.RemoteIterator;

public class HdfsFiles {
  public static void main(String[] args) throws Exception {
    if (args.length != 2) {
      throw new IllegalArgumentException("参数: 本地输入文件 本地下载文件");
    }
    Configuration conf = new Configuration();
    conf.addResource(new Path("/opt/module/hadoop-3.1.3/etc/hadoop/core-site.xml"));
    conf.addResource(new Path("/opt/module/hadoop-3.1.3/etc/hadoop/hdfs-site.xml"));
    Path directory = new Path("/user/hadoop/api-demo");
    try (FileSystem fs = FileSystem.newInstance(
        URI.create("hdfs://hadoop102:9820"), conf)) {
      if (fs.exists(directory)) {
        throw new IllegalStateException("请换一个尚不存在的示例目录: " + directory);
      }
      if (!fs.mkdirs(directory)) throw new IllegalStateException("创建目录失败");
      Path uploaded = new Path(directory, "notes.txt");
      fs.copyFromLocalFile(false, false, new Path(args[0]), uploaded);
      fs.copyToLocalFile(false, uploaded, new Path(args[1]), true);

      Path renamed = new Path(directory, "renamed.txt");
      if (!fs.rename(uploaded, renamed)) throw new IllegalStateException("重命名失败");
      for (FileStatus status : fs.listStatus(directory)) {
        System.out.printf("%s %s %d bytes %s %s %s%n",
            status.isDirectory() ? "d" : "f", status.getPath(), status.getLen(),
            status.getOwner(), status.getGroup(), status.getPermission());
        System.out.printf("mtime=%d replication=%d blockSize=%d%n",
            status.getModificationTime(), status.getReplication(), status.getBlockSize());
      }
      RemoteIterator<LocatedFileStatus> files = fs.listFiles(directory, true);
      while (files.hasNext()) {
        LocatedFileStatus status = files.next();
        BlockLocation[] locations = status.getBlockLocations();
        System.out.println(Arrays.toString(locations));
      }
      Path temporary = new Path(directory, "temporary.txt");
      fs.copyFromLocalFile(false, false, new Path(args[0]), temporary);
      if (!fs.delete(temporary, false)) throw new IllegalStateException("删除失败");
    }
  }
}
```

代码分别检查创建、重命名和删除的布尔返回值。`listStatus` 返回目录下一层的文件和目录；`listFiles(path, true)` 递归列出文件，并提供块位置。

## 运行与核对

```bash
printf 'hello hdfs\n' > /tmp/api-input.txt
mvn package dependency:build-classpath -Dmdep.outputFile=classpath.txt
java -cp "target/classes:$(cat classpath.txt)" demo.HdfsFiles \
  /tmp/api-input.txt /tmp/api-downloaded.txt
cmp /tmp/api-input.txt /tmp/api-downloaded.txt
hdfs dfs -ls /user/hadoop/api-demo
```

`cmp` 应无差异，HDFS 中应留下 `renamed.txt`，临时副本应已删除。`FileSystem.newInstance` 返回本次独立的实例，try-with-resources 会关闭它；共享缓存实例的生命周期则要由调用方统一管理。

## 容易误解的参数与配置

| 调用 | 参数含义 |
| --- | --- |
| `copyFromLocalFile(false, false, src, dst)` | 保留本地源文件，不覆盖目标 |
| `copyToLocalFile(false, src, dst, true)` | 保留 HDFS 源文件，目标使用 RawLocalFileSystem |
| `delete(path, true)` | 允许递归删除目录 |
| `rename(src, dst)` | 重命名或移动，需要检查返回值与目标语义 |

下载时最后一个 `true` 是选择原始本地文件系统，避免本地校验侧车文件；它不等于关闭 HDFS 网络读取的数据校验。

客户端读取自身 classpath 或显式加载的资源文件，不会自动下载服务器上的 `*-site.xml`。资源加载次序、`final` 属性和程序中的 `conf.set` 共同决定配置，不能套用“代码、项目、服务器配置”四层优先级。简单认证中选择用户名也不等于取得 Kerberos 身份。

接口见 [FileSystem 3.1.3 JavaDoc](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/fs/FileSystem.html)，配置行为见 [Configuration JavaDoc](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/conf/Configuration.html)。
