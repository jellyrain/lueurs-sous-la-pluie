---
title: MapReduce：清洗日志并统计无效记录
image: ./images/etl-cover.webp
published: 2026-12-01
description: 在 Mapper 中校验和清洗日志，使用 Counter 记录无效数据并检查输出。
tags: [MapReduce, Hadoop]
category: MapReduce
slug: mapreduce/etl
series: MapReduce 数据处理
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/MapReduce/MapReduce%20ETL%E7%94%A8%E6%B3%95/
---

直接把异常行丢掉，最后只能看到记录变少，却不知道原因。日志清洗应明确输入格式、保留条件和输出格式，并把拒绝的原因计数，才能发现上游格式是否变化。

## 明确清洗规则，而不是只数空格

ETL 包括抽取、转换和加载。能独立判断每条记录的清洗通常可以用 map-only 作业完成；需要跨行去重、连接或聚合时则未必只需要 Mapper。

本例处理受限的空白分隔日志：前五列依次是时间、方法、路径、状态码和字节数，后面至少七列附加字段；字段内部不允许空白。至少 12 列只是结构门槛，还要验证状态码和字节数。含引号内空格的 access log 不适用这套切分规则。

## 带质量计数的完整程序

使用 Java 8、`hadoop-client:3.1.3`，Maven 项目配置见 [WordCount](../wordcount/)。创建 `demo/CleanLogs.java`：

```java
package demo;

import java.io.IOException;
import org.apache.hadoop.conf.*;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.*;
import org.apache.hadoop.mapreduce.*;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.util.*;

public class CleanLogs extends Configured implements Tool {
  public static class Clean extends Mapper<LongWritable, Text, Text, NullWritable> {
    @Override protected void map(LongWritable offset, Text line, Context context)
        throws IOException, InterruptedException {
      String[] fields = line.toString().trim().split("\\s+");
      if (fields.length <= 11) {
        context.getCounter("quality", "too_few_columns").increment(1); return;
      }
      try {
        int status = Integer.parseInt(fields[3]);
        long bytes = Long.parseLong(fields[4]);
        if (status < 100 || status > 599 || bytes < 0) throw new NumberFormatException();
      } catch (NumberFormatException error) {
        context.getCounter("quality", "bad_numeric_field").increment(1); return;
      }
      context.write(new Text(String.join("\t", fields)), NullWritable.get());
      context.getCounter("quality", "accepted").increment(1);
    }
  }
  @Override public int run(String[] args) throws Exception {
    if (args.length != 2) return 2;
    Job job = Job.getInstance(getConf(), "clean-logs");
    job.setJarByClass(CleanLogs.class); job.setMapperClass(Clean.class);
    job.setNumReduceTasks(0);
    job.setOutputKeyClass(Text.class); job.setOutputValueClass(NullWritable.class);
    FileInputFormat.addInputPath(job, new Path(args[0]));
    FileOutputFormat.setOutputPath(job, new Path(args[1]));
    return job.waitForCompletion(true) ? 0 : 1;
  }
  public static void main(String[] args) throws Exception {
    System.exit(ToolRunner.run(new Configuration(), new CleanLogs(), args));
  }
}
```

记录被拒绝的原因各自计数，IO 失败则继续抛给框架，不与坏数据混淆。时间和路径在本例中仅作字符串保留；有日期有效性、URL 格式等要求时，应追加明确规则。

## 输入三行，核对结果和 Counter

```bash
mkdir -p clean-input
printf '%s\n' \
  '2026-12-01T10:00:00Z GET /a 200 12 a b c d e f g' \
  'broken line' \
  '2026-12-01T10:00:01Z GET /b bad 12 a b c d e f g' > clean-input/log.txt
mvn package
hadoop jar target/hadoop-examples-1.0.jar demo.CleanLogs \
  -Dmapreduce.framework.name=local -Dfs.defaultFS=file:/// \
  clean-input clean-output-1
cat clean-output-1/part-m-*
```

只输出第一行，字段分隔转换为 tab。最终作业计数应包括：

```text
quality.accepted=1
quality.too_few_columns=1
quality.bad_numeric_field=1
```

作业计数用于观察数据质量，不是外部系统的精确一次业务计费接口。若要保留拒绝记录，可使用 [OutputFormat 分流](../output/) 的思路，同时避免在普通日志中输出大量原始敏感字段。

Counter 与 Mapper 生命周期见 [MapReduce Tutorial](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/MapReduceTutorial.html)。复杂正则的语法以 [Java Pattern](https://docs.oracle.com/javase/8/docs/api/java/util/regex/Pattern.html) 为准。
