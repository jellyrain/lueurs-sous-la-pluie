---
title: MapReduce：编写并提交 WordCount
image: ./images/wordcount-cover.webp
published: 2026-12-01
description: 实现完整 WordCount，使用 ToolRunner 解析通用参数，在本地和集群上检查输出。
tags: [MapReduce, Hadoop]
category: MapReduce
slug: mapreduce/wordcount
series: MapReduce 编程与执行
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/MapReduce/WordCount%E6%A1%88%E4%BE%8B/
---

词频统计把 MapReduce 的输入、映射、分组与汇总连成一个可以运行的程序。本篇提供完整 Maven 项目结构和 Java 代码，再通过 ToolRunner 把配置参数与输入输出路径分开。

## 准备项目与输入

本例使用 Java 8、Hadoop 3.1.3 和 Maven。将以下文件保存为 `pom.xml`，Java 代码保存到 `src/main/java/demo/WordCount.java`。

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <groupId>demo</groupId><artifactId>hadoop-examples</artifactId><version>1.0</version>
  <properties>
    <maven.compiler.source>8</maven.compiler.source>
    <maven.compiler.target>8</maven.compiler.target>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  </properties>
  <dependencies>
    <dependency><groupId>org.apache.hadoop</groupId><artifactId>hadoop-client</artifactId><version>3.1.3</version></dependency>
  </dependencies>
</project>
```

输入按空白分词，区分大小写，不额外去除标点。`StringTokenizer` 会跳过连续空白，不会把多个空格之间的空串当作单词。

## 一个文件完成 Mapper、Reducer 和 Tool

```java
package demo;

import java.io.IOException;
import java.util.StringTokenizer;
import org.apache.hadoop.conf.Configured;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.*;
import org.apache.hadoop.mapreduce.*;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.util.Tool;
import org.apache.hadoop.util.ToolRunner;

public class WordCount extends Configured implements Tool {
  public static class Words extends Mapper<LongWritable, Text, Text, LongWritable> {
    private final Text word = new Text();
    private final LongWritable one = new LongWritable(1);
    @Override
    protected void map(LongWritable offset, Text line, Context context)
        throws IOException, InterruptedException {
      StringTokenizer tokens = new StringTokenizer(line.toString());
      while (tokens.hasMoreTokens()) {
        word.set(tokens.nextToken());
        context.write(word, one);
      }
    }
  }
  public static class Sum extends Reducer<Text, LongWritable, Text, LongWritable> {
    @Override
    protected void reduce(Text word, Iterable<LongWritable> values, Context context)
        throws IOException, InterruptedException {
      long total = 0;
      for (LongWritable count : values) total = Math.addExact(total, count.get());
      context.write(word, new LongWritable(total));
    }
  }
  @Override
  public int run(String[] args) throws Exception {
    if (args.length != 2) {
      System.err.println("参数: [通用选项] 输入目录 输出目录");
      return 2;
    }
    Job job = Job.getInstance(getConf(), "word-count");
    job.setJarByClass(WordCount.class);
    job.setMapperClass(Words.class);
    job.setCombinerClass(Sum.class);
    job.setReducerClass(Sum.class);
    job.setMapOutputKeyClass(Text.class);
    job.setMapOutputValueClass(LongWritable.class);
    job.setOutputKeyClass(Text.class);
    job.setOutputValueClass(LongWritable.class);
    FileInputFormat.addInputPath(job, new Path(args[0]));
    FileOutputFormat.setOutputPath(job, new Path(args[1]));
    return job.waitForCompletion(true) ? 0 : 1;
  }
  public static void main(String[] args) throws Exception {
    System.exit(ToolRunner.run(new Configuration(), new WordCount(), args));
  }
}
```

求和可以安全地作为 Combiner，前提是中间类型一致且任意局部合并不改变结果。这里使用 long 并通过 `Math.addExact` 检查溢出。

Tool 与 ToolRunner 是 Hadoop 通用工具接口，不专属于 YARN。ToolRunner 解析 `-D` 等通用参数并更新 Configuration，再把剩余参数交给 `run`。因此必须用 `getConf()` 创建 Job，不能在 `run` 内重新创建一份丢失参数的配置。

## 先在本地运行

在装有 Hadoop 客户端的 Linux 实验环境中：

```bash
mkdir -p input
printf 'hello hadoop\nhello   hdfs\n' > input/words.txt
mvn package
hadoop jar target/hadoop-examples-1.0.jar demo.WordCount \
  -Dmapreduce.framework.name=local -Dfs.defaultFS=file:/// \
  input output-local-1
cat output-local-1/part-r-*
```

输出为三行，以制表符分隔：

```text
hadoop  1
hdfs    1
hello   2
```

本地模式仍需要匹配的运行依赖和本地文件权限。输出目录必须尚不存在，程序不会自动删除它。

## 提交到集群并传入配置

```bash
hdfs dfs -mkdir -p /user/hadoop/wordcount/input
hdfs dfs -put input/words.txt /user/hadoop/wordcount/input/
hadoop jar target/hadoop-examples-1.0.jar demo.WordCount \
  -Dmapreduce.framework.name=yarn -Dmapreduce.job.reduces=2 \
  /user/hadoop/wordcount/input /user/hadoop/wordcount/output-1
hdfs dfs -cat '/user/hadoop/wordcount/output-1/part-r-*'
```

词频仍相同，但两个 part 文件合在一起不保证全局字典序。参数位置、语义和生命周期见 [ToolRunner JavaDoc](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/util/ToolRunner.html)及 [MapReduce Tutorial](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/MapReduceTutorial.html)。
