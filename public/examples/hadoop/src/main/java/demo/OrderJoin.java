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
