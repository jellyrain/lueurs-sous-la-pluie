---
title: MapReduce：用 OutputFormat 分流写出结果
image: ./images/output-cover.webp
published: 2026-12-01
description: 实现自定义 RecordWriter 与 OutputFormat，把不同类型记录写到对应输出文件。
tags: [MapReduce, Hadoop]
category: MapReduce
slug: mapreduce/output
series: MapReduce 编程与执行
seriesOrder: 6
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/MapReduce/OutputFormat%E6%95%B0%E6%8D%AE%E8%BE%93%E5%87%BA/
---

清洗后的记录需要按规则写入不同文件时，可以把输出策略放进 OutputFormat。实现时除了写出内容，还要考虑任务重试、输出提交和资源关闭，避免多个尝试直接覆盖同一文件。

## OutputFormat 与 RecordWriter 的边界

![MapReduce 输出格式及其常见实现](./images/output-31bb4d4cfb.png)

OutputFormat 是抽象类，负责输出规格、RecordWriter 和提交器等接口；RecordWriter 实际写出键值对。默认 TextOutputFormat 写文本行，SequenceFileOutputFormat 等实现写其他格式。

任务可能重试或推测执行，因此不能让所有尝试直接写同一个绝对路径。下面使用 FileOutputFormat 提供的任务工作文件路径，把每个任务的命中与其他记录分别写出，再交给 FileOutputCommitter 提交。

## 完整的分流程序

Java 8、Hadoop 3.1.3，Maven 配置沿用 [WordCount](../wordcount/)。创建 `demo/RouteLogs.java`：

```java
package demo;

import java.io.*;
import java.nio.charset.StandardCharsets;
import org.apache.hadoop.conf.*;
import org.apache.hadoop.fs.*;
import org.apache.hadoop.io.*;
import org.apache.hadoop.mapreduce.*;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.util.*;

public class RouteLogs extends Configured implements Tool {
  public static class Pass extends Mapper<LongWritable, Text, Text, NullWritable> {
    @Override protected void map(LongWritable offset, Text line, Context context)
        throws IOException, InterruptedException {
      context.write(line, NullWritable.get());
    }
  }
  public static class RoutedOutput extends FileOutputFormat<Text, NullWritable> {
    @Override public RecordWriter<Text, NullWritable> getRecordWriter(TaskAttemptContext context)
        throws IOException {
      Path stem = getDefaultWorkFile(context, "");
      FileSystem fs = stem.getFileSystem(context.getConfiguration());
      final FSDataOutputStream matched = fs.create(new Path(stem + ".matched.log"), false);
      final FSDataOutputStream other;
      try {
        other = fs.create(new Path(stem + ".other.log"), false);
      } catch (IOException error) {
        try { matched.close(); } catch (IOException closeError) { error.addSuppressed(closeError); }
        throw error;
      }
      return new RecordWriter<Text, NullWritable>() {
        @Override public void write(Text line, NullWritable ignored) throws IOException {
          String value = line.toString();
          FSDataOutputStream out = value.contains("jellyrain") ? matched : other;
          out.write((value + "\n").getBytes(StandardCharsets.UTF_8));
        }
        @Override public void close(TaskAttemptContext context) throws IOException {
          try (FSDataOutputStream first = matched; FSDataOutputStream second = other) {
            // 依次关闭两个流，异常继续交给框架。
          }
        }
      };
    }
  }
  @Override public int run(String[] args) throws Exception {
    if (args.length != 2) return 2;
    Job job = Job.getInstance(getConf(), "route-logs");
    job.setJarByClass(RouteLogs.class); job.setMapperClass(Pass.class);
    job.setNumReduceTasks(0);
    job.setOutputKeyClass(Text.class); job.setOutputValueClass(NullWritable.class);
    job.setOutputFormatClass(RoutedOutput.class);
    FileInputFormat.addInputPath(job, new Path(args[0]));
    FileOutputFormat.setOutputPath(job, new Path(args[1]));
    return job.waitForCompletion(true) ? 0 : 1;
  }
  public static void main(String[] args) throws Exception {
    System.exit(ToolRunner.run(new Configuration(), new RouteLogs(), args));
  }
}
```

本例仅按子串分类，不解析 URL 主机名。它保留重复行，采用 map-only 作业，无需为了写文件额外排序归约。创建或写入失败会使任务失败，而不是打印异常后继续使用空流。

## 运行并检查两个输出集合

```bash
mkdir -p route-input
printf 'https://jellyrain.example/a\nhttps://other.example/b\nhttps://jellyrain.example/a\n' > route-input/urls.txt
mvn package
hadoop jar target/hadoop-examples-1.0.jar demo.RouteLogs \
  -Dmapreduce.framework.name=local -Dfs.defaultFS=file:/// \
  route-input route-output-1
cat route-output-1/*.matched.log
cat route-output-1/*.other.log
```

命中集合应有两行相同地址，其他集合一行。每个任务有自己的两个文件，不承诺整个作业最终只有两个文件。UTF-8 编码保留中文，不能用 `writeBytes` 简单丢掉字符的高位。

相同规则也可使用 MultipleOutputs 实现。接口和提交行为见 [FileOutputFormat](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/lib/output/FileOutputFormat.html)、[FileOutputCommitter](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/lib/output/FileOutputCommitter.html) 与 [MultipleOutputs](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/lib/output/MultipleOutputs.html)。
