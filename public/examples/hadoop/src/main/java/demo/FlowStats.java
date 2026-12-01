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
