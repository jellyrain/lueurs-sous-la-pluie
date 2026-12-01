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
