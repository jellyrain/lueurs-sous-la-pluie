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
