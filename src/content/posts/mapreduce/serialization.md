---
title: MapReduce：用 Writable 传递自定义数据
image: ./images/serialization-cover.webp
published: 2026-12-01
description: 实现 Writable 的读写协议，用流量统计示例传递并累加结构化数据。
tags: [MapReduce, Hadoop]
category: MapReduce
slug: mapreduce/serialization
series: MapReduce 编程与执行
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/MapReduce/Hadoop%E5%BA%8F%E5%88%97%E5%8C%96/
---

一条统计结果可能同时包含上传流量、下载流量和总量，单个 LongWritable 已经不够。自定义 Writable 可以把这些字段作为一个值在任务之间传输，关键是写入与读取遵守同一顺序。

## 定义可读写的数据协议

使用 Java 8、Hadoop 3.1.3；Maven 依赖为 `org.apache.hadoop:hadoop-client:3.1.3`，完整项目配置见 [WordCount](../wordcount/)。下面的 `FlowStats.java` 可放在同一项目的 `src/main/java/demo`。

Writable 的 `write` 将字段编码成字节，`readFields` 按相同顺序恢复。反射创建对象时需要可访问的无参构造。协议一旦写入持久化文件，修改字段顺序和类型就涉及兼容性，不能随意调整。

Writable 省去 Java 对象序列化中的部分通用描述开销，但不自动获得跨语言兼容；其他语言仍要实现一致的协议。作为默认排序键时，通常还需 WritableComparable 或相应自定义比较器。

## 完整的流量统计程序

输入是制表符分隔的日志，格式为 `id、手机号、IP、可选字段、上行、下行、状态码`。上行和下行固定从末尾第三、第二列读取。

```java
package demo;

import java.io.*;
import org.apache.hadoop.conf.*;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.*;
import org.apache.hadoop.mapreduce.*;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.util.*;

public class FlowStats extends Configured implements Tool {
  public static class Flow implements Writable {
    private long up;
    private long down;
    public Flow() { }
    public Flow(long up, long down) { this.up = up; this.down = down; }
    @Override public void write(DataOutput out) throws IOException {
      out.writeLong(up); out.writeLong(down);
    }
    @Override public void readFields(DataInput in) throws IOException {
      up = in.readLong(); down = in.readLong();
    }
    @Override public String toString() {
      return up + "\t" + down + "\t" + Math.addExact(up, down);
    }
  }
  public static class Parse extends Mapper<LongWritable, Text, Text, Flow> {
    @Override protected void map(LongWritable offset, Text line, Context context)
        throws IOException, InterruptedException {
      String[] columns = line.toString().split("\t", -1);
      if (columns.length < 6 || columns[1].isEmpty()) {
        context.getCounter("quality", "bad_columns").increment(1); return;
      }
      long up, down;
      try {
        up = Long.parseLong(columns[columns.length - 3]);
        down = Long.parseLong(columns[columns.length - 2]);
        if (up < 0 || down < 0) throw new NumberFormatException();
      } catch (NumberFormatException error) {
        context.getCounter("quality", "bad_flow").increment(1); return;
      }
      context.write(new Text(columns[1]), new Flow(up, down));
    }
  }
  public static class Sum extends Reducer<Text, Flow, Text, Flow> {
    @Override protected void reduce(Text phone, Iterable<Flow> flows, Context context)
        throws IOException, InterruptedException {
      long up = 0, down = 0;
      for (Flow flow : flows) {
        up = Math.addExact(up, flow.up);
        down = Math.addExact(down, flow.down);
      }
      context.write(phone, new Flow(up, down));
    }
  }
  @Override public int run(String[] args) throws Exception {
    if (args.length != 2) return 2;
    Job job = Job.getInstance(getConf(), "flow-stats");
    job.setJarByClass(FlowStats.class);
    job.setMapperClass(Parse.class);
    job.setCombinerClass(Sum.class);
    job.setReducerClass(Sum.class);
    job.setMapOutputKeyClass(Text.class); job.setMapOutputValueClass(Flow.class);
    job.setOutputKeyClass(Text.class); job.setOutputValueClass(Flow.class);
    FileInputFormat.addInputPath(job, new Path(args[0]));
    FileOutputFormat.setOutputPath(job, new Path(args[1]));
    return job.waitForCompletion(true) ? 0 : 1;
  }
  public static void main(String[] args) throws Exception {
    System.exit(ToolRunner.run(new Configuration(), new FlowStats(), args));
  }
}
```

总量由上、下行计算，不额外序列化，避免三列彼此不一致。`toString()` 决定默认文本输出中的展示形式，和二进制 `write` 协议是两回事。

## 输入与预期输出

```bash
mkdir -p flow-input
printf '1\t13500000001\t192.0.2.1\t1116\t954\t200\n2\t13500000001\t192.0.2.2\t10\t20\t200\n' > flow-input/log.tsv
mvn package
hadoop jar target/hadoop-examples-1.0.jar demo.FlowStats \
  -Dmapreduce.framework.name=local -Dfs.defaultFS=file:/// \
  flow-input flow-output-1
cat flow-output-1/part-r-*
```

```text
13500000001  1126  974  2100
```

字段之间为制表符。增加一行字段不足的记录时，输出保持不变，`quality.bad_columns` 应增加。Reducer 的值对象可能复用，示例在循环内立即读出数值，不把 Flow 引用保存到列表。

接口定义见 [Writable JavaDoc](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/io/Writable.html)。
