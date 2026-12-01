---
title: MapReduce：连接两份数据并处理倾斜
image: ./images/joins-cover.webp
published: 2026-12-01
description: 比较 Reduce Join 与 Map Join，用订单和商品数据完成连接并分析热点键。
tags: [MapReduce, Hadoop]
category: MapReduce
slug: mapreduce/joins
series: MapReduce 数据处理
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/MapReduce/Join%E5%BA%94%E7%94%A8/
---

订单中只有商品编号，报表却需要商品名称。可以在 Reducer 汇合两份数据，也可以把足够小的商品表送到 Mapper 本地。两种方式的数据传输与内存要求不同，热点键还可能拖慢整个作业。

## 两种连接方式的数据流

Reduce Join 让两份输入按连接键进入同一个 Reducer，可以处理较大的两侧数据，但需要 Shuffle。Map Join 把足够小的维表分发到各任务本地并载入内存，省去这次连接的 Reduce 阶段，代价是每个 Mapper 的内存和分发开销。

![小表本地化后在 Mapper 中完成连接](./images/joins-66ce2438fb.png)

图中应注意小表的分发方向。任务实际读取的是本地化副本，不是每个 Mapper 再向远端逐行查询原始维表。

下面使用 Java 8、Hadoop 3.1.3，Maven 配置见 [WordCount](../wordcount/)。两种模式都执行 **inner join**：缺少商品的订单不输出，并增加 Counter；商品编号要求唯一，重复维度键会使作业失败。

## 完整代码

保存为 `src/main/java/demo/OrderJoin.java`：

```java
package demo;

import java.io.*;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.*;
import org.apache.hadoop.conf.*;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.*;
import org.apache.hadoop.mapreduce.*;
import org.apache.hadoop.mapreduce.lib.input.*;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.util.*;

public class OrderJoin extends Configured implements Tool {
  static String[] order(Text line) throws IOException {
    String[] fields = line.toString().split("\t", -1);
    if (fields.length != 3 || fields[0].isEmpty() || fields[1].isEmpty())
      throw new IOException("订单需要 id、商品、数量: " + line);
    try { if (Long.parseLong(fields[2]) < 0) throw new NumberFormatException(); }
    catch (NumberFormatException error) { throw new IOException("无效数量: " + line, error); }
    return fields;
  }
  public static class Orders extends Mapper<LongWritable, Text, Text, Text> {
    @Override protected void map(LongWritable offset, Text line, Context context)
        throws IOException, InterruptedException {
      String[] fields = order(line);
      context.write(new Text(fields[1]), new Text("O\t" + fields[0] + "\t" + fields[2]));
    }
  }
  public static class Products extends Mapper<LongWritable, Text, Text, Text> {
    @Override protected void map(LongWritable offset, Text line, Context context)
        throws IOException, InterruptedException {
      String[] fields = line.toString().split("\t", -1);
      if (fields.length != 2 || fields[0].isEmpty()) throw new IOException("无效商品: " + line);
      context.write(new Text(fields[0]), new Text("P\t" + fields[1]));
    }
  }
  public static class Join extends Reducer<Text, Text, Text, Text> {
    @Override protected void reduce(Text product, Iterable<Text> rows, Context context)
        throws IOException, InterruptedException {
      String productId = product.toString();
      String name = null;
      List<String[]> orders = new ArrayList<>();
      for (Text row : rows) {
        String[] fields = row.toString().split("\t", -1);
        if (fields[0].equals("P")) {
          if (name != null) throw new IOException("重复商品: " + productId);
          name = fields[1];
        } else { orders.add(new String[] {fields[1], fields[2]}); }
      }
      if (name == null) { context.getCounter("join", "missing_product").increment(orders.size()); return; }
      for (String[] order : orders)
        context.write(new Text(order[0]), new Text(productId + "\t" + name + "\t" + order[1]));
    }
  }
  public static class LocalJoin extends Mapper<LongWritable, Text, Text, Text> {
    private final Map<String, String> products = new HashMap<>();
    @Override protected void setup(Context context) throws IOException {
      try (BufferedReader reader = Files.newBufferedReader(
          Paths.get("products.tsv"), StandardCharsets.UTF_8)) {
        String line;
        while ((line = reader.readLine()) != null) {
          if (line.trim().isEmpty()) continue;
          String[] fields = line.split("\t", -1);
          if (fields.length != 2 || fields[0].isEmpty()) throw new IOException("无效商品: " + line);
          if (products.put(fields[0], fields[1]) != null) throw new IOException("重复商品: " + fields[0]);
        }
      }
    }
    @Override protected void map(LongWritable offset, Text line, Context context)
        throws IOException, InterruptedException {
      String[] fields = order(line);
      String name = products.get(fields[1]);
      if (name == null) { context.getCounter("join", "missing_product").increment(1); return; }
      context.write(new Text(fields[0]), new Text(fields[1] + "\t" + name + "\t" + fields[2]));
    }
  }
  @Override public int run(String[] args) throws Exception {
    if (args.length != 4 || !(args[0].equals("map") || args[0].equals("reduce"))) return 2;
    Job job = Job.getInstance(getConf(), "order-join-" + args[0]);
    job.setJarByClass(OrderJoin.class);
    job.setMapOutputKeyClass(Text.class); job.setMapOutputValueClass(Text.class);
    job.setOutputKeyClass(Text.class); job.setOutputValueClass(Text.class);
    if (args[0].equals("reduce")) {
      MultipleInputs.addInputPath(job, new Path(args[1]), TextInputFormat.class, Orders.class);
      MultipleInputs.addInputPath(job, new Path(args[2]), TextInputFormat.class, Products.class);
      job.setReducerClass(Join.class);
    } else {
      Path products = new Path(args[2]);
      URI uri = products.getFileSystem(getConf()).makeQualified(products).toUri();
      job.addCacheFile(URI.create(uri.toString() + "#products.tsv"));
      FileInputFormat.addInputPath(job, new Path(args[1]));
      job.setMapperClass(LocalJoin.class); job.setNumReduceTasks(0);
    }
    FileOutputFormat.setOutputPath(job, new Path(args[3]));
    return job.waitForCompletion(true) ? 0 : 1;
  }
  public static void main(String[] args) throws Exception {
    System.exit(ToolRunner.run(new Configuration(), new OrderJoin(), args));
  }
}
```

## 准备小数据并比较结果

```bash
printf 'o1\tp1\t2\no2\tp2\t1\no3\tp9\t1\n' > /tmp/orders.tsv
printf 'p1\ttea\np2\tcoffee\n' > /tmp/products.tsv
hdfs dfs -mkdir -p /user/hadoop/join-demo
hdfs dfs -put /tmp/orders.tsv /tmp/products.tsv /user/hadoop/join-demo/
mvn package
hadoop jar target/hadoop-examples-1.0.jar demo.OrderJoin reduce \
  /user/hadoop/join-demo/orders.tsv /user/hadoop/join-demo/products.tsv \
  /user/hadoop/join-demo/reduce-output-1
hadoop jar target/hadoop-examples-1.0.jar demo.OrderJoin map \
  /user/hadoop/join-demo/orders.tsv /user/hadoop/join-demo/products.tsv \
  /user/hadoop/join-demo/map-output-1
```

忽略顺序后，两份输出均应包含 `o1 p1 tea 2`、`o2 p2 coffee 1`，`missing_product=1`。另加一行 `p1` 商品时应失败，而不是静默覆盖。需要 left join 时应明确为未匹配订单输出约定空值，不能不经说明地输出字符串 `null`。

## 数据倾斜为什么拖慢作业

同一个热点商品会集中进入一个 Reduce 分组。本例为展示基本算法，将该键订单保存在内存，热点规模大时会超出内存；生产实现可采用二次排序、按业务规则打散热点并复制维度记录，或先预聚合。改变分区时仍要保留连接语义。

Map Join 也需要测量反序列化后的维表内存，而不能只看压缩文件大小。缓存与输入接口见 [Job JavaDoc](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/Job.html)和 [MultipleInputs](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/lib/input/MultipleInputs.html)。
