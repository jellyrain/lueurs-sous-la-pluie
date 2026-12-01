---
title: MapReduce：配置分区、排序与 Combiner
image: ./images/shuffle-cover.webp
published: 2026-12-01
description: 用流量统计理解分区和 WritableComparable 排序，并判断何时可以使用 Combiner。
tags: [MapReduce, Hadoop]
category: MapReduce
slug: mapreduce/shuffle
series: MapReduce 编程与执行
seriesOrder: 5
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/MapReduce/Shuffle%E6%9C%BA%E5%88%B6/
---

Mapper 输出的键值对在进入 Reducer 前，还要经历分区、缓存、排序、合并和网络传输。这里的规则决定相同键能否汇合、结果按什么顺序出现，以及中间数据能否提前汇总。

## 先区分分区、排序和分组

![Map 输出进入 Reduce 前的 Shuffle 过程](./images/shuffle-3d8432d431.png)

分区选择 Reducer，排序决定分区内的键次序，分组决定哪些键共用一次 reduce 调用。三者必须配合：按分组比较器视为同组的记录应进入同一个分区。

![默认 HashPartitioner 的计算](./images/shuffle-d8a5445e39.png)

默认公式为 `(key.hashCode() & Integer.MAX_VALUE) % numPartitions`，返回范围应是 `0` 到 `numPartitions-1`。允许某些分区没有记录，不要求业务数据填满每个编号。一个 Reducer 时框架可直接使用分区 0；没有 Reducer 时不经过同样的 Shuffle 排序流程。

## 按总流量降序、手机号升序排列

输入使用**汇总后的三列**：手机号、上行、下行，制表符分隔。不能把含有 IP 的原始日志直接交给本程序。原始日志先用[流量汇总](../serialization/)处理，再取前三列；额外的总量列会被忽略。

在 Java 8、`hadoop-client:3.1.3` 的 Maven 项目中创建 `demo/FlowSort.java`：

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

public class FlowSort extends Configured implements Tool {
  public static class Key implements WritableComparable<Key> {
    private long total;
    private Text phone = new Text();
    public Key() { }
    public Key(long total, String phone) { this.total = total; this.phone.set(phone); }
    @Override public void write(DataOutput out) throws IOException {
      out.writeLong(total); phone.write(out);
    }
    @Override public void readFields(DataInput in) throws IOException {
      total = in.readLong(); phone.readFields(in);
    }
    @Override public int compareTo(Key other) {
      int result = Long.compare(other.total, total);
      return result != 0 ? result : phone.compareTo(other.phone);
    }
    @Override public int hashCode() { return 31 * Long.hashCode(total) + phone.hashCode(); }
    @Override public boolean equals(Object other) {
      return other instanceof Key && compareTo((Key) other) == 0;
    }
  }
  public static class Parse extends Mapper<LongWritable, Text, Key, Text> {
    @Override protected void map(LongWritable offset, Text line, Context context)
        throws IOException, InterruptedException {
      String[] fields = line.toString().split("\t", -1);
      if (fields.length < 3 || fields[0].isEmpty()) throw new IOException("需要三列: " + line);
      long up, down;
      try {
        up = Long.parseLong(fields[1]); down = Long.parseLong(fields[2]);
        if (up < 0 || down < 0) throw new NumberFormatException();
      } catch (NumberFormatException error) { throw new IOException("无效流量: " + line, error); }
      long total = Math.addExact(up, down);
      context.write(new Key(total, fields[0]),
          new Text(fields[0] + "\t" + up + "\t" + down + "\t" + total));
    }
  }
  public static class Emit extends Reducer<Key, Text, NullWritable, Text> {
    @Override protected void reduce(Key key, Iterable<Text> rows, Context context)
        throws IOException, InterruptedException {
      for (Text row : rows) context.write(NullWritable.get(), row);
    }
  }
  public static class Prefix extends Partitioner<Key, Text> {
    @Override public int getPartition(Key key, Text row, int count) {
      if (count < 5) throw new IllegalArgumentException("前缀示例需要至少5个Reducer");
      String phone = key.phone.toString();
      String prefix = phone.length() >= 3 ? phone.substring(0, 3) : "";
      switch (prefix) {
        case "136": return 0;
        case "137": return 1;
        case "138": return 2;
        case "139": return 3;
        default: return 4;
      }
    }
  }
  @Override public int run(String[] args) throws Exception {
    if (args.length != 2) return 2;
    Job job = Job.getInstance(getConf(), "flow-sort");
    job.setJarByClass(FlowSort.class);
    job.setMapperClass(Parse.class); job.setReducerClass(Emit.class);
    job.setMapOutputKeyClass(Key.class); job.setMapOutputValueClass(Text.class);
    job.setOutputKeyClass(NullWritable.class); job.setOutputValueClass(Text.class);
    if (getConf().getBoolean("flow.partition.by-prefix", false)) {
      job.setPartitionerClass(Prefix.class); job.setNumReduceTasks(5);
    } else { job.setNumReduceTasks(1); }
    FileInputFormat.addInputPath(job, new Path(args[0]));
    FileOutputFormat.setOutputPath(job, new Path(args[1]));
    return job.waitForCompletion(true) ? 0 : 1;
  }
  public static void main(String[] args) throws Exception {
    System.exit(ToolRunner.run(new Configuration(), new FlowSort(), args));
  }
}
```

完整明细放在 value 中，不能依赖框架在迭代 values 时如何复用组 key。比较结果必须在相等时返回 0，使用 `Long.compare` 也避免相减溢出。自定义键的 hashCode 要与相等语义一致。

```bash
mkdir -p sort-input
printf '13700000001\t100\t20\n13600000001\t50\t70\n13800000001\t1\t2\n' > sort-input/flow.tsv
mvn package
hadoop jar target/hadoop-examples-1.0.jar demo.FlowSort \
  -Dmapreduce.framework.name=local -Dfs.defaultFS=file:/// \
  sort-input sort-output-1
cat sort-output-1/part-r-*
```

```text
13600000001  50   70  120
13700000001  100  20  120
13800000001  1    2   3
```

加入 `-Dflow.partition.by-prefix=true` 后按前缀分到五个 Reducer；每个分区内部按总量排序，合并文件则不保证全局顺序。这里的前缀只是分区教学规则，不代表真实号码地域。

## Combiner 的适用条件

Combiner 允许执行零次、一次或多次，不能让程序正确性依赖其调用次数。求和、计数等可以用满足合并规则的中间状态；平均值应传递 `(sum,count)`，不能把“局部平均值的平均”直接作为总平均。

在 WordCount 中，可以把求和 Reducer 配置为 Combiner：

```java
job.setCombinerClass(WordCount.Sum.class);
```

输入输出中间类型必须一致。排序示例需要保留明细，不能随意加求和 Combiner。排序比较器依据具体键类型，整数键按数值、Text 按其字节比较规则，不是所有输入一律按字典序或一种排序算法完成。

分区和排序接口见 [MapReduce Tutorial](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/MapReduceTutorial.html)与 [WritableComparable](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/io/WritableComparable.html)。
