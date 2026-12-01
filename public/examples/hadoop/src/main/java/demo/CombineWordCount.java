package demo;

import org.apache.hadoop.conf.*;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.*;
import org.apache.hadoop.mapreduce.*;
import org.apache.hadoop.mapreduce.lib.input.*;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.util.*;

public class CombineWordCount extends Configured implements Tool {
  @Override public int run(String[] args) throws Exception {
    if (args.length != 2) return 2;
    Job job = Job.getInstance(getConf(), "combine-word-count");
    job.setJarByClass(CombineWordCount.class);
    job.setMapperClass(WordCount.Words.class);
    job.setCombinerClass(WordCount.Sum.class);
    job.setReducerClass(WordCount.Sum.class);
    job.setOutputKeyClass(Text.class); job.setOutputValueClass(LongWritable.class);
    job.setInputFormatClass(CombineTextInputFormat.class);
    CombineTextInputFormat.setMaxInputSplitSize(job, 20L * 1024 * 1024);
    FileInputFormat.addInputPath(job, new Path(args[0]));
    FileOutputFormat.setOutputPath(job, new Path(args[1]));
    return job.waitForCompletion(true) ? 0 : 1;
  }
  public static void main(String[] args) throws Exception {
    System.exit(ToolRunner.run(new Configuration(), new CombineWordCount(), args));
  }
}
