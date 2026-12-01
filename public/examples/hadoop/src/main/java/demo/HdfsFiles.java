package demo;

import java.net.URI;
import java.util.Arrays;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.BlockLocation;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.LocatedFileStatus;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.RemoteIterator;

public class HdfsFiles {
  public static void main(String[] args) throws Exception {
    if (args.length != 2) {
      throw new IllegalArgumentException("参数: 本地输入文件 本地下载文件");
    }
    Configuration conf = new Configuration();
    conf.addResource(new Path("/opt/module/hadoop-3.1.3/etc/hadoop/core-site.xml"));
    conf.addResource(new Path("/opt/module/hadoop-3.1.3/etc/hadoop/hdfs-site.xml"));
    Path directory = new Path("/user/hadoop/api-demo");
    try (FileSystem fs = FileSystem.newInstance(
        URI.create("hdfs://hadoop102:9820"), conf)) {
      if (fs.exists(directory)) {
        throw new IllegalStateException("请换一个尚不存在的示例目录: " + directory);
      }
      if (!fs.mkdirs(directory)) throw new IllegalStateException("创建目录失败");
      Path uploaded = new Path(directory, "notes.txt");
      fs.copyFromLocalFile(false, false, new Path(args[0]), uploaded);
      fs.copyToLocalFile(false, uploaded, new Path(args[1]), true);

      Path renamed = new Path(directory, "renamed.txt");
      if (!fs.rename(uploaded, renamed)) throw new IllegalStateException("重命名失败");
      for (FileStatus status : fs.listStatus(directory)) {
        System.out.printf("%s %s %d bytes %s %s %s%n",
            status.isDirectory() ? "d" : "f", status.getPath(), status.getLen(),
            status.getOwner(), status.getGroup(), status.getPermission());
        System.out.printf("mtime=%d replication=%d blockSize=%d%n",
            status.getModificationTime(), status.getReplication(), status.getBlockSize());
      }
      RemoteIterator<LocatedFileStatus> files = fs.listFiles(directory, true);
      while (files.hasNext()) {
        LocatedFileStatus status = files.next();
        BlockLocation[] locations = status.getBlockLocations();
        System.out.println(Arrays.toString(locations));
      }
      Path temporary = new Path(directory, "temporary.txt");
      fs.copyFromLocalFile(false, false, new Path(args[0]), temporary);
      if (!fs.delete(temporary, false)) throw new IllegalStateException("删除失败");
    }
  }
}
