---
title: MapReduce：理解输入切片与小文件合并
image: ./images/input-cover.webp
published: 2026-12-01
description: 分清 HDFS 块与 InputSplit，理解 TextInputFormat 和 CombineTextInputFormat 的任务划分。
tags: [MapReduce, Hadoop]
category: MapReduce
slug: mapreduce/input
series: MapReduce 编程与执行
seriesOrder: 4
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/MapReduce/InputFormat%E6%95%B0%E6%8D%AE%E8%BE%93%E5%85%A5/
---

同样大小的数据，有时启动几个 Mapper，有时却启动成千上万个。决定 MapTask 数量的是逻辑输入切片；文件格式、可切分性和文件数量都会影响切片，不能只用总字节数判断。

## Block、InputSplit 与记录

HDFS Block 是存储单位，InputSplit 是计算输入的逻辑描述。切片只包含路径、偏移、长度与位置等信息，不会把 HDFS 上的文件重新切开。

![数据块与 MapTask 输入切片的关系](./images/input-bfe05d9e65.png)

InputFormat 创建切片，RecordReader 将切片转换为记录。默认 TextInputFormat 按行读取，键通常是记录起始字节偏移，值是不含行终止符的文本。跨切片边界的行由读取器处理，不能直接把文件字节范围当成完整记录集合。

例如 ASCII 文件 `a\nbb\n` 的两条记录偏移分别是 0 和 2；UTF-8 中文字符占多个字节，偏移不是字符序号。

## 切片在作业提交时生成

![Job 提交中的切片与配置文件](./images/input-3570adbca8.png)

客户端建立集群连接、取得 Job ID 和 staging 路径，准备作业 jar 与资源，调用 InputFormat 的 `getSplits`，写入切片信息和配置，再提交作业。应用拿到这些元信息后启动各任务，任务自己读取实际内容。

## FileInputFormat 的基本规则

Hadoop 3.1.3 中，普通可切分文件的目标切片长度大致由下面的公式决定：

```text
max(minSize, min(maxSize, blockSize))
```

`mapreduce.input.fileinputformat.split.minsize` 默认 1，`split.maxsize` 默认 Long.MAX_VALUE；具体格式还可能规定最小值。常见默认配置下接近块大小，但压缩格式是否可切分、文件长度和实现细节会改变结果。尾部采用约 1.1 的 slop 规则避免过小尾切片，不能要求每片都严格小于设定值。

普通 FileInputFormat 逐文件规划，不会自动把多个小文件合成同一切片。KeyValueTextInputFormat、NLineInputFormat 等实现则提供其他记录或切分语义。

在确实使用 FileSplit 的 Mapper 中，可以获取当前文件名：

```java
FileSplit split = (FileSplit) context.getInputSplit();
String name = split.getPath().getName();
```

需要导入 `org.apache.hadoop.mapreduce.lib.input.FileSplit`。CombineFileSplit 等输入不适用这个强制类型转换。

## 用 CombineTextInputFormat 合并逻辑输入

下面在 [WordCount](../wordcount/) 的同一 Maven 项目中新增 `demo/CombineWordCount.java`，复用其 Mapper 与求和 Reducer：

```java
package demo;

import org.apache.hadoop.conf.*;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.*;
import org.apache.hadoop.mapreduce.*;
import org.apache.hadoop.mapreduce.lib.input.*;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.util.*;

public class CombineWordCount extends Configured implements Tool {
  @Override public int run(String[] args) throws Exception {
    if (args.length != 2) return 2;
    Job job = Job.getInstance(getConf(), "combine-word-count");
    job.setJarByClass(CombineWordCount.class);
    job.setMapperClass(WordCount.Words.class);
    job.setCombinerClass(WordCount.Sum.class);
    job.setReducerClass(WordCount.Sum.class);
    job.setOutputKeyClass(Text.class); job.setOutputValueClass(LongWritable.class);
    job.setInputFormatClass(CombineTextInputFormat.class);
    CombineTextInputFormat.setMaxInputSplitSize(job, 20L * 1024 * 1024);
    FileInputFormat.addInputPath(job, new Path(args[0]));
    FileOutputFormat.setOutputPath(job, new Path(args[1]));
    return job.waitForCompletion(true) ? 0 : 1;
  }
  public static void main(String[] args) throws Exception {
    System.exit(ToolRunner.run(new Configuration(), new CombineWordCount(), args));
  }
}
```

```bash
mkdir -p small-input
for i in 1 2 3 4; do printf 'hello hadoop\n' > "small-input/$i.txt"; done
mvn package
hadoop jar target/hadoop-examples-1.0.jar demo.CombineWordCount \
  -Dmapreduce.framework.name=local -Dfs.defaultFS=file:/// \
  small-input combine-output-1
cat combine-output-1/part-r-*
```

词频应为 `hadoop=4`、`hello=4`。查看日志中的 `number of splits` 与普通 WordCount 对比；真实 HDFS 中切片还考虑节点、机架和输入格式约束，不能仅凭“四个小文件”就承诺一定得到 1、3 或 4 片。文件没有被物理合并，NameNode 文件数量也不会因此减少。

规则见 [FileInputFormat JavaDoc](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/lib/input/FileInputFormat.html)和 [CombineFileInputFormat JavaDoc](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/lib/input/CombineFileInputFormat.html)。
