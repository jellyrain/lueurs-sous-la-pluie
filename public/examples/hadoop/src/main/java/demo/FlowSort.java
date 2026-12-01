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
