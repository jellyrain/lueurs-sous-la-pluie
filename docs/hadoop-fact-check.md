# Hadoop 模块官方资料核对

核对日期：2026-12-01。用途：旧站 Hadoop 模块的内部写作依据，配合 [迁移交接](learn-migration.md) 使用。本文不承担完整集群的运行验证；“建议表述”可改写进教程，来源和迁移过程留在内部文档。

主要依据为 Apache Hadoop 3.1.3 固定版本文档、Apache Hive `rel/release-3.1.2` 源码及 Apache 官方语言手册。Hive 的 `/docs/latest/` 手册混合多个历史版本，涉及版本差异时以下文列出的发布记录、JIRA 和固定标签源码为准，不能把页面上的所有语法都视为 3.1.2 可用。

## 版本与实验基线核对

| 项目 | 核对结论与建议表述 | 官方依据 |
| --- | --- | --- |
| 教学环境 | 建议统一声明“本文示例按 Hadoop 3.1.3、Hive 3.1.2、JDK 8 说明”。这是历史学习环境，不称当前版本、生产推荐或已实测的整套环境。 | [Hadoop 3.1.3](https://hadoop.apache.org/docs/r3.1.3/)、[Hive 下载发布记录](https://hive.apache.org/general/downloads/) |
| Hadoop 与 Java | Hadoop 3.0.x 至 3.2.x 只支持 Java 8。不能把新系统默认安装的 Java 17/21 直接作为此环境的运行时。 | [Hadoop Java Versions](https://cwiki.apache.org/confluence/spaces/HADOOP/pages/100827883/Hadoop+Java+Versions) |
| Hive 与 Hadoop | Hive 3.1.2 发布记录声明适用于 Hadoop 3.x.y；其构建 POM 的 `hadoop.version` 是 `3.1.0`，Java source/target 是 `1.8`。因此可以选择同代的 Hadoop 3.1.3 做教学基线，但这些证据不等于官方逐一认证全部 3.x 组合，更不能声称已验证它与 3.4.x 的二进制依赖组合。 | [Hive 发布记录](https://hive.apache.org/general/downloads/)、[Hive 3.1.2 POM](https://github.com/apache/hive/blob/rel/release-3.1.2/pom.xml) |
| 历史安装包 | Hadoop 3.1.3 与 Hive 3.1.2 的二进制、源码包仍在 Apache 归档；下载说明应指向这两个固定目录，校验对应发行文件的校验和或签名。 | [Hadoop 3.1.3 归档](https://archive.apache.org/dist/hadoop/common/hadoop-3.1.3/)、[Hive 3.1.2 归档](https://archive.apache.org/dist/hive/hive-3.1.2/) |
| 新版语境 | 截至核对日，Hadoop 已发布 3.5.0；3.4 分支有 3.4.3。若补充现代 Hadoop 说明，可以固定引用 3.4.3 文档，但不要把 3.4.3 称作当前最新稳定版本。 | [Hadoop 发布记录](https://hadoop.apache.org/release/index.html)、[Hadoop 3.4.3 文档](https://hadoop.apache.org/docs/r3.4.3/) |
| Hive 3.x 的定位 | Hive 官方已于 2024-10-08 宣布 3.x 生命周期结束。安装篇只需交代本教程的版本范围；升级到 Hive 4.x 是另外一项工作，不能在保留 3.1.2 命令的同时混入 4.x 特性。 | [Hive 下载与 EOL 公告](https://hive.apache.org/downloads.html) |
| 可选 ZooKeeper 实验 | 可把 ZooKeeper 3.8.4 作为独立练习版本；其官方管理手册列出 Java 8 及以上的适用环境。此选择不表示 Hadoop 3.1.3 的 HA 已使用该版本完成集成测试。 | [ZooKeeper 3.8.4 管理手册](https://zookeeper.apache.org/doc/r3.8.4/zookeeperAdmin.html) |

## HDFS 核对

### NameNode、检查点和高可用

| 风险说法 | 建议正文采用的表述 | 官方依据 |
| --- | --- | --- |
| SecondaryNameNode 是 NameNode 的热备，故障时自动接管 | SecondaryNameNode 定期合并 `fsimage` 与 edits 生成检查点，减少未合并日志；它不提供自动故障切换。HA 使用 Active/Standby NameNode。 | [3.1.3 HDFS 用户指南：Secondary NameNode](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsUserGuide.html#Secondary_NameNode)、[3.1.3 QJM HA](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HDFSHighAvailabilityWithQJM.html) |
| HA 中继续启动 SecondaryNameNode | HA 的 Standby 自己承担检查点工作，不能再按非 HA 的方案启动 SecondaryNameNode、CheckpointNode 或 BackupNode。 | [QJM HA：Hardware resources](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HDFSHighAvailabilityWithQJM.html#Hardware_resources) |
| Hadoop 集群永远只有一个 NameNode | 入门部署可使用单 NameNode；HA 的同一命名服务中只有一个 Active，可有多个冗余 NameNode。不要把简化部署图概括成所有 HDFS 集群的限制。 | [QJM HA：Background](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HDFSHighAvailabilityWithQJM.html#Background) |
| NameNode 负责传输文件数据 | NameNode 管理目录、文件到块的映射等元数据；客户端获得位置后与 DataNode 交换文件数据。 | [HDFS Architecture：NameNode and DataNodes](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsDesign.html#NameNode_and_DataNodes) |
| 文件只能写一次，之后完全不能变化 | HDFS 面向一次写入、多次读取的流式工作负载，也支持追加和截断；不支持任意位置的就地修改。 | [HDFS Architecture：Simple Coherency Model](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsDesign.html#Simple_Coherency_Model) |

### 块、延迟、副本与纠删码

| 核对项 | 建议正文采用的表述 | 官方依据 |
| --- | --- | --- |
| 默认块大小 | Hadoop 3.1.3 的 `dfs.blocksize` 默认是 `134217728` 字节，即 128 MiB；它可配置，也可在创建文件时指定。不要写“所有 Hadoop 文件都按固定 128 MB 切分”。 | [3.1.3 hdfs-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-hdfs-project/hadoop-hdfs/src/main/resources/hdfs-default.xml) |
| 大块和低延迟 | HDFS 设计目标是大文件流式访问的高吞吐，不是交互式低延迟。“寻址时间占传输时间某个比例”可以作为带假设的估算例子，不能当作 HDFS 固定公式或性能承诺。 | [HDFS Architecture：Streaming Data Access](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsDesign.html#Streaming_Data_Access) |
| 副本数 | `dfs.replication` 默认 3，是复制文件的目标副本数；可按文件设定。单节点练习常设为 1，不能据此声称存在三份位于独立机器上的副本。 | [3.1.3 hdfs-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-hdfs-project/hadoop-hdfs/src/main/resources/hdfs-default.xml)、[3.1.3 单节点教程](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-common/SingleCluster.html) |
| 三副本摆放 | 对默认三副本策略应写清机架和客户端位置前提，避免“每个副本必在不同机架”之类绝对句；架构文档的通常策略把第二、第三副本放在同一远端机架的不同节点。 | [HDFS Architecture：Replica Placement](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsDesign.html#Replica_Placement:_The_First_Baby_Steps) |
| Hadoop 3 自动把副本换成 EC | 复制和纠删码是不同存储策略，按目录给新文件继承；已有文件不会仅因改目录策略或移动目录而重新编码，转换需要重写数据。 | [HDFS Erasure Coding](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HDFSErasureCoding.html) |
| RS(6,3) 的意义 | 6 个数据单元加 3 个校验单元的条带布局，理想完整条带存储量约为原数据的 1.5 倍；不是“每块存 3 副本”。3.1.3 的该策略至少需要 9 个 DataNode，额外消耗编码 CPU 和跨节点网络，不应让三节点入门集群直接照做。 | [HDFS Erasure Coding：Deployment](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HDFSErasureCoding.html#Deployment) |

### 心跳掉线阈值

Hadoop 3.1.3 的实现使用以下过期阈值，两个参数的单位不同：

```text
heartbeatExpireInterval(ms)
  = 2 × dfs.namenode.heartbeat.recheck-interval(ms)
    + 10 × 1000 × dfs.heartbeat.interval(seconds)

默认值：2 × 300000 + 10 × 1000 × 3 = 630000 ms = 10 分 30 秒
```

建议表述：“这是最后一次心跳距今的过期判定阈值；NameNode 在检查中发现超过阈值后才标记节点死亡，不保证恰好在第 630 秒完成检测。`stale` 与 `dead` 是不同状态。”公式与比较逻辑见 [3.1.3 DatanodeManager 构造函数和 isDatanodeDead](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-hdfs-project/hadoop-hdfs/src/main/java/org/apache/hadoop/hdfs/server/blockmanagement/DatanodeManager.java)，参数默认值见 [3.1.3 hdfs-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-hdfs-project/hadoop-hdfs/src/main/resources/hdfs-default.xml)。不要写成“丢一次心跳就死亡”“心跳间隔就是失联阈值”。

### 格式化、恢复与安全模式

| 核对项 | 建议正文采用的表述 | 官方依据 |
| --- | --- | --- |
| 每次启动前格式化 | `hdfs namenode -format` 属于新建命名空间的初始化步骤，不能放在日常启动脚本里，也不能用来修复已有集群的启动故障。 | [3.1.3 单节点教程](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-common/SingleCluster.html)、[HDFS Commands：namenode](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HDFSCommands.html#namenode) |
| HA 两边各自 format | 新 HA 集群先格式化一个 NameNode，再对未格式化的 Standby 使用 `-bootstrapStandby` 同步命名空间；已有非 HA 集群转换时还涉及 `-initializeSharedEdits`。不要分别创建两个新命名空间。 | [QJM HA：Deployment details](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HDFSHighAvailabilityWithQJM.html#Deployment_details) |
| 复制一个 checkpoint 就能无损恢复到故障前 | checkpoint 只覆盖其生成时的状态，恢复之后的更改还要依赖可用的 edits。官方 `-importCheckpoint` 流程用于其他 image/edits 副本丢失的情况，目标 name dir 要为空；教程应明确可能丢失检查点之后的元数据更改。 | [HDFS Users Guide：Import Checkpoint](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsUserGuide.html#Import_Checkpoint) |
| `-recover` 是通用修复命令 | Recovery mode 是损坏元数据场景下可能丢失数据的交互恢复工具；先备份 fsimage 和 edits，再按具体故障处理，不放进常规练习步骤。 | [HDFS Users Guide：Recovery Mode](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsUserGuide.html#Recovery_Mode) |
| 强制退出 safemode 等于修复 | 安全模式限制写入和块复制等活动，启动时需要等待块汇报达到条件。若长期不能退出，先查缺失块、节点和阈值，不把 `safemode leave` 描述成修好了底层问题。 | [HDFS Users Guide：Safemode](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-hdfs/HdfsUserGuide.html#Safemode) |

## MapReduce 核对

### 输入、排序与聚合

| 风险说法 | 建议正文采用的表述 | 官方依据 |
| --- | --- | --- |
| 一块必定对应一个 Map；设置 maps 就能指定 Map 数 | Map 的数量由 InputFormat 产生的逻辑 InputSplit 决定；块是存储概念。默认文件输入格式常让切片大小接近块大小，但压缩、文件边界和组合输入会改变关系。 | [3.1.3 MapReduce Tutorial：InputFormat](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/MapReduceTutorial.html#InputFormat) |
| TextInputFormat 的 key 是行号 | key 是该记录在文件中的位置/字节偏移，value 是这一行的文本；不能拿它当连续的 1、2、3 行号。 | [TextInputFormat 3.1.3 API](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/lib/input/TextInputFormat.html) |
| 只要实现 Reducer 就可用作 Combiner | Combiner 是可选局部聚合，必须保持最终 Reduce 结果不变；计算应能安全地对任意子集反复合并，输入输出类型必须能继续作为中间结果消费。求和、最大/最小值通常适合；直接“平均值再平均”不适合，平均值应传 `(sum,count)`。 | [MapReduce Tutorial：Combiner 与 spill 行为](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/MapReduceTutorial.html)、[Apache 聚合包的结合律、交换律要求](https://hadoop.apache.org/docs/r1.2.1/api/org/apache/hadoop/mapred/lib/aggregate/package-summary.html) |
| Combiner 保证每个 Mapper 执行一次 | 不能依赖固定调用次数或处理全部同 key 数据。官方教程明确其可选，并指出某些大记录是否经过 Combiner 未定义；正文只把它作为不影响正确性的优化。 | [MapReduce Tutorial：Map Parameters](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/MapReduceTutorial.html#Map_Parameters) |
| `compareTo` 负责分组，也能替代分区器 | sort comparator 决定 Reduce 输入 key 的顺序；grouping comparator 决定一次 `reduce` 调用包含哪些 key；partitioner 决定发送给哪个 Reducer。二次排序须让同组数据进入同一分区，再按复合 key 排序、主 key 分组。 | [Reducer 3.1.3 API：SecondarySort](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/Reducer.html)、[Job comparator API](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/Job.html) |
| 一个 Reducer 的有序输出能推出全部输出全局有序 | 输入 merge-sort 不会自动重排用户写出的 Reduce 输出。多 Reducer 的结果通常只能按分区解释；若需要全局顺序，要设计分区边界及相应比较器。 | [Reducer 3.1.3 API](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/Reducer.html) |
| Tool 是 YARN 专用组件 | `Tool`、`Configured`、`ToolRunner` 属于 Hadoop Common 的通用命令行程序模式，帮助解析 `-D`、`-conf` 等通用参数；在 MapReduce Driver 中也适用。 | [Tool 3.1.3 API](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-common/build/source/hadoop-common-project/hadoop-common/target/api/org/apache/hadoop/util/Tool.html)、[ToolRunner API](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/util/ToolRunner.html) |

上述 Combiner 的平均数例子是根据局部聚合保持结果不变这一约束作出的数学推论，不是官方文档的逐字示例；实现时还要考虑数值类型、溢出和浮点误差。

### 三类“小文件优化”不是同一件事

| 机制 | 建议正文说明的作用和边界 | 官方依据 |
| --- | --- | --- |
| HAR | 把文件内容和索引存成不可变归档，以 `har:///...` 读取；创建归档不删除源文件，单纯创建 HAR 不会立即减少源文件占用的命名空间。HAR 不等于压缩格式。 | [3.1.3 Hadoop Archives](https://hadoop.apache.org/docs/r3.1.3/hadoop-archives/HadoopArchives.html) |
| CombineTextInputFormat | 在执行作业时，把多个文件中的数据组合进逻辑切片，减少 Map 数量与任务启动开销；原 HDFS 文件仍存在，因此不能解决 NameNode 上已有的小文件元数据数量。 | [3.1.3 CombineFileInputFormat API](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/lib/input/CombineFileInputFormat.html) |
| uber task | 对足够小的作业，把任务在 ApplicationMaster 的单一 JVM 中顺序执行，减少额外容器启动；不是数据文件合并。3.1.3 的 `mapreduce.job.ubertask.enable` 默认 `false`，阈值含最多 9 maps、1 reduce、输入字节数及 AM 资源要求。 | [3.1.3 mapred-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-mapreduce-project/hadoop-mapreduce-client/hadoop-mapreduce-client-core/src/main/resources/mapred-default.xml) |

### 压缩与可切分性

“支持压缩”和“可从压缩文件中间启动读取”是两个问题。普通压缩文本经 TextInputFormat 输入时，要由相应 codec 支持切分；3.1.3 的 `SplittableCompressionCodec` 已知实现包含 BZip2Codec，不能把 GzipCodec、SnappyCodec 等流式 codec 一概写成可切分。[SplittableCompressionCodec API](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/io/compress/SplittableCompressionCodec.html)、[压缩包 API](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-common/build/source/hadoop-common-project/hadoop-common/target/api/org/apache/hadoop/io/compress/package-summary.html)

建议表述：“可切分性取决于文件容器、InputFormat 和 codec 的组合。SequenceFile 把记录和同步标记组织起来，并支持记录或块压缩；不能仅凭‘Snappy’三个字判断一个具体容器文件能否切分。”[SequenceFile API](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/io/SequenceFile.html)

## YARN 核对

### 组件职责

ResourceManager 仲裁集群资源，NodeManager 管理节点上的容器；每个应用自己的 ApplicationMaster 协商资源并跟踪任务。RM 的 Scheduler 分配容器，不承担应用任务进度跟踪和失败任务重试的全部职责。不要把 AM 误写成每个节点一个，也不要把 YARN Container 直接等同于 Docker 容器。[YARN 3.1.3 架构](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/YARN.html)

### 内存和 CPU 参数的层次

| 层次 | 参数/结论 | 官方依据 |
| --- | --- | --- |
| 节点可分配总量 | `yarn.nodemanager.resource.memory-mb` 与 `yarn.nodemanager.resource.cpu-vcores` 是该 NM 提供给 YARN 的资源。3.1.3 原始默认均为 `-1`；未开启硬件检测时回退为 8192 MB 和 8 vcores，不能把 XML 的 `-1` 写成无限制。 | [3.1.3 yarn-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-yarn-project/hadoop-yarn/hadoop-yarn-common/src/main/resources/yarn-default.xml) |
| 单容器上下界 | `yarn.scheduler.minimum-allocation-mb` 默认 1024，`maximum-allocation-mb` 默认 8192；这是每个容器请求的边界，不是全机总内存。CPU 有相应 vcores 参数。 | [3.1.3 yarn-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-yarn-project/hadoop-yarn/hadoop-yarn-common/src/main/resources/yarn-default.xml) |
| MR 任务申请 | `mapreduce.map.memory.mb`、`mapreduce.reduce.memory.mb` 是每个任务请求的容器内存；3.1.3 原始默认 `-1`，按 java opts 与 heap ratio 推断，均未指定时回退 1024。map/reduce 的 cpu.vcores 默认各 1。 | [3.1.3 mapred-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-mapreduce-project/hadoop-mapreduce-client/hadoop-mapreduce-client-core/src/main/resources/mapred-default.xml) |
| JVM 堆与容器 | `mapreduce.map.java.opts` / `reduce.java.opts` 的 `-Xmx` 控制堆，不等于进程全部内存，也不等于节点总量；配置应为堆之外的开销留空间。不要把提高 sort buffer、堆和容器内存混为一个设置。 | [3.1.3 mapred-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-mapreduce-project/hadoop-mapreduce-client/hadoop-mapreduce-client-core/src/main/resources/mapred-default.xml) |
| CPU 调度与硬限制 | vcores 是调度资源单位；仅设置 `resource.cpu-vcores` 并不会硬性限制容器实际能使用的 CPU 数量，Linux 上的强制约束还涉及 cgroups 配置。 | [3.1.3 yarn-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-yarn-project/hadoop-yarn/hadoop-yarn-common/src/main/resources/yarn-default.xml) |

### 调度器与队列

| 核对项 | 建议正文采用的表述 | 官方依据 |
| --- | --- | --- |
| 默认调度器 | Apache Hadoop 3.1.3 默认类是 CapacityScheduler。发行版或管理员可以覆盖，不能把“默认 Fair”或“默认 FIFO”当作 Hadoop 通则。 | [3.1.3 yarn-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-yarn-project/hadoop-yarn/hadoop-yarn-common/src/main/resources/yarn-default.xml) |
| FIFO 的两个层次 | 区分独立 FifoScheduler 与 Capacity/Fair 队列中的 FIFO 排序策略。队列内按提交顺序偏好分配，不意味着整个集群永远只运行一个作业。 | [CapacityScheduler 的 application priority 与 FIFO ordering](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/CapacityScheduler.html)、[FairScheduler 的 schedulingPolicy](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/FairScheduler.html) |
| Capacity 容量 | 百分比容量的同级队列之和应为 100；容量提供资源保障，空闲资源可弹性借用，受 maximum-capacity、用户限制等约束。容量不是“最多允许多少作业”。 | [CapacityScheduler：Queue Properties](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/CapacityScheduler.html#Queue_Properties) |
| CPU 是否参与比较 | 3.1.3 Capacity 默认 DefaultResourceCalculator 只按内存比较资源；需要 DominantResourceCalculator 才按内存、CPU 等多维主导资源比较。声明 vcores 请求不等于已配置 DRF。 | [CapacityScheduler：Resource Calculator](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/CapacityScheduler.html#Other_Properties) |
| Fair/DRF | FairScheduler 支持队列的 `fifo`、`fair`、`drf` 策略，也支持权重和最小份额。公平分配不等于每时每刻平均分配相同容器数，更不等于给每个作业相同完成时间。 | [FairScheduler 3.1.3](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/FairScheduler.html) |
| 抢占 | 抢占依赖显式启用的机制、时间阈值和策略；不能把“借用资源后立即归还”写成无条件、瞬时行为。 | [CapacityScheduler：container preemption](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/CapacityScheduler.html#Capacity_Scheduler_container_preemption)、[FairScheduler preemption](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/FairScheduler.html) |

## Hive 表和数据操作核对

### managed、external 与删除

| 核对项 | 建议正文采用的表述 | 官方依据 |
| --- | --- | --- |
| managed 与 external | 区别是 Hive 是否拥有数据生命周期。managed 表删除通常连元数据和数据一起删除；3.1.2 的 external 表删除保留文件。两者都可以有 LOCATION，不能只按文件是否在 warehouse 目录判断。 | [Managed vs. External Tables](https://hive.apache.org/docs/latest/language/managed-vs--external-tables/) |
| `PURGE` | `DROP TABLE ... PURGE` 跳过 Trash；不能把“DROP 后可恢复”当作保证。是否存在可恢复的 Trash 还取决于文件系统配置。 | [DDL：Drop Table](https://hive.apache.org/docs/latest/language/languagemanual-ddl/#drop-table) |
| external purge 版本 | `external.table.purge=true` 在 Hive 4.0.0+ 才引入外部表删除数据的相应行为；不要把这一新版例外写成原生 3.1.2 的功能。 | [DDL：TBLPROPERTIES](https://hive.apache.org/docs/latest/language/languagemanual-ddl/#create-table)、[HIVE-19981](https://issues.apache.org/jira/browse/HIVE-19981) |
| `TRUNCATE TABLE` | 3.1.2 示例保留 `TABLE` 关键字，只对原生 managed 表使用。清空表或选定分区，保留结构。启用 Trash 时可移入 Trash；managed 表 `auto.purge=true` 会跳过。不能宣称 TRUNCATE 永远不进回收站。 | [DDL：Truncate Table](https://hive.apache.org/docs/latest/language/languagemanual-ddl/#truncate-table) |
| strict managed | Apache Hive 3.1.2 中 `metastore.strict.managed.tables` / 兼容名 `hive.strict.managed.tables` 默认 false；若开启，只允许 transactional managed 表。不要把某个厂商发行版的默认行为当作 Apache 3.1.2 默认行为。 | [3.1.2 MetastoreConf：STRICT_MANAGED_TABLES](https://github.com/apache/hive/blob/rel/release-3.1.2/standalone-metastore/src/main/java/org/apache/hadoop/hive/metastore/conf/MetastoreConf.java) |

### LOAD、INSERT 与分区

| 核对项 | 建议正文采用的表述 | 官方依据 |
| --- | --- | --- |
| `LOAD DATA` 永远只移动文件 | 传统路径是文件复制/移动；从 Hive 3.0 起，缺少分区说明、分桶数据布局不符合要求等情况可重写成 `INSERT AS SELECT`。3.1.2 不能无条件称 LOAD 不启动计算。 | [DML：Loading files into tables](https://hive.apache.org/docs/latest/language/languagemanual-dml/#loading-files-into-tables) |
| `LOCAL` 是 Beeline 客户端的本地文件 | `LOCAL` 路径在 HiveServer2 场景指服务器所在机器的本地文件系统；普通 LOAD 从表所在文件系统移动文件，LOCAL 路径通常执行复制。 | [DML：Loading files into tables](https://hive.apache.org/docs/latest/language/languagemanual-dml/#loading-files-into-tables) |
| OVERWRITE 是更新同主键行 | `INSERT INTO` 追加；`INSERT OVERWRITE` 替换目标表或目标分区的数据，不是主键 upsert。对 managed 表 `auto.purge=true` 可跳过旧数据的 Trash；ACID 表还有额外限制。 | [DML：Inserting data](https://hive.apache.org/docs/latest/language/languagemanual-dml/#inserting-data-into-hive-tables-from-queries) |
| 动态分区列按名字映射 | 为读者保留显式 `PARTITION(...)` 写法，并把动态分区列放在 SELECT 末尾、顺序与 PARTITION 一致。不能因为别名相同就任意调换列。3.0+ 虽有自动生成分区说明的能力，基础例子仍宜显式写出。 | [DML：Dynamic Partition Inserts](https://hive.apache.org/docs/latest/language/languagemanual-dml/#dynamic-partition-inserts) |
| 动态分区默认关闭 | 3.1.2 默认开启，mode 默认 `strict`，至少一列静态分区；全部动态时需 `nonstrict`。需控制每节点/全局动态分区数与创建文件数。 | [HiveConf 3.1.2：DYNAMICPARTITIONING](https://github.com/apache/hive/blob/rel/release-3.1.2/common/src/java/org/apache/hadoop/hive/conf/HiveConf.java) |
| 分区目录自动等于已登记分区 | 外部工具写入分区目录后，还需按场景执行 ADD PARTITION 或 MSCK REPAIR TABLE 使 metastore 知道分区；单看 HDFS 目录不足以判断查询能读取。 | [Managed vs. External Tables](https://hive.apache.org/docs/latest/language/managed-vs--external-tables/) |

### 分桶与采样

分桶按声明列的哈希和桶数组织布局；`CLUSTERED BY ... INTO n BUCKETS` 声明并不替任意外部文件重排数据。示例用 `INSERT ... SELECT` 写入，让 Hive 生成正确布局；不要只复制任意文本文件再声称已经按桶存放，也不要固定套用某种 Java `hashCode() % n` 公式到所有类型与 bucketing 版本。[BucketedTables](https://hive.apache.org/docs/latest/language/languagemanual-ddl-bucketedtables/)、[DML：Hive 3 分桶表 LOAD 条件](https://hive.apache.org/docs/latest/language/languagemanual-dml/#loading-files-into-tables)

`TABLESAMPLE(BUCKET x OUT OF y ON col)` 的 x 从 1 开始；y 是这次逻辑采样的分组数，不必等于物理桶数。官方例子：物理 32 桶时，`BUCKET 3 OUT OF 16 ON id` 读取第 3、19 桶，`OUT OF 64` 读取一个物理桶中的一部分。匹配分桶列可裁剪输入；`ON rand()` 不能据此保证相同裁剪效果。[Sampling：Bucketized Table](https://hive.apache.org/docs/latest/language/languagemanual-sampling/#sampling-bucketized-table)

`TABLESAMPLE(n PERCENT)` 按输入数据块大小采样，不保证恰好 n% 行；`TABLESAMPLE(n ROWS)` 是每个输入 split 的行数，不是查询全局只返回 n 行。需要全局最多 n 行时应说明 `LIMIT n` 的用途。[Sampling：Block Sampling](https://hive.apache.org/docs/latest/language/languagemanual-sampling/#block-sampling)

## Hive SQL 语义核对

### 连接、子查询与集合运算的版本边界

| 核对项 | 建议正文采用的表述 | 官方依据 |
| --- | --- | --- |
| NATURAL JOIN | 不在 3.1.2 教程中给出 `NATURAL JOIN` 可运行示例。固定版本 join grammar 无该分支；使用显式 `JOIN ... ON ...`，也可另外解释该版本已有的 USING。 | [3.1.2 FromClauseParser.g：joinToken / joinSource](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/parse/FromClauseParser.g) |
| `> ANY (SELECT...)` / `> ALL (...)` | 非关联量化比较子查询是 HIVE-13582 的 4.0.0-alpha-1 功能，不放进原生 3.1.2 运行示例。不要与 `SELECT ALL`、`UNION ALL` 或已存在的 `LIKE ANY/ALL` 混淆。 | [HIVE-13582](https://issues.apache.org/jira/browse/HIVE-13582)、[3.1.2 IdentifiersParser.g：precedenceSimilarExpressionAtom](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/parse/IdentifiersParser.g) |
| MINUS/EXCEPT/INTERSECT 不支持 | 这是错误的版本概括。Hive 2.2.0 已加入相应 DISTINCT/ALL 支持；3.1.2 grammar 明确把 MINUS 映射为 EXCEPT。可保留差集、交集例子，但解释默认去重与 ALL 的重复次数语义。 | [HIVE-12765](https://issues.apache.org/jira/browse/HIVE-12765)、[3.1.2 HiveParser.g：setOperator](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/parse/HiveParser.g) |
| 外连接后 WHERE 随意筛选右表 | LEFT JOIN 后，右侧未命中列为 NULL；在 WHERE 中要求右表列等于普通值会删除这些行。需要保留左表行时，区分 ON 的匹配条件与 WHERE 的结果过滤。 | [LanguageManual Joins](https://hive.apache.org/docs/latest/language/languagemanual-joins/) |
| Hive JOIN 只能等值 | Hive 2.2.0 起 ON 支持复杂表达式；不能继续把早期版本限制写成 3.1.2 的统一限制。为入门可先讲等值连接，再给明确条件的其他连接。 | [Joins：Complex expressions in ON](https://hive.apache.org/docs/latest/language/languagemanual-joins/) |

### NULL、排序与窗口

| 核对项 | 建议正文采用的表述 | 官方依据 |
| --- | --- | --- |
| `= NULL` / `<> NULL` | 用 `IS NULL` / `IS NOT NULL` 判断空值；普通比较涉及 NULL 会得到未知值。`<=>` 是 NULL 安全相等，两个 NULL 为 true。 | [UDF：Relational Operators](https://hive.apache.org/docs/latest/language/languagemanual-udf/#relational-operators) |
| COUNT 的含义 | `count(*)` 统计行，包含列中有 NULL 的行；`count(expr)` 只统计 expr 非 NULL 的行，`count(DISTINCT expr)` 同时排除 NULL 与重复值。 | [UDF：Built-in Aggregate Functions](https://hive.apache.org/docs/latest/language/languagemanual-udf/#built-in-aggregate-functions-udaf) |
| SORT BY 等于全局排序 | ORDER BY 保证结果全序；SORT BY 只保证每个 Reducer 内有序；DISTRIBUTE BY 负责同 key 分发；CLUSTER BY 是同列分发加排序的快捷写法。 | [LanguageManual SortBy](https://hive.apache.org/docs/latest/language/languagemanual-sortby/) |
| NULL 排序固定在最后 | 3.1.2 可写 `NULLS FIRST/LAST`；默认 ASC 的 NULL 在前，DESC 的 NULL 在后。示例结果依赖空值位置时应显式说明。 | [SortBy：Order By](https://hive.apache.org/docs/latest/language/languagemanual-sortby/#syntax-of-order-by) |
| 窗口有 ORDER BY 就逐行累计 | 有 ORDER BY、省略 frame 时，默认 `RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW`；同排序值的 peers 会一起进入边界。逐行累计例子写显式 `ROWS` 并提供能稳定排序的次级列。 | [WindowingAndAnalytics](https://hive.apache.org/docs/latest/language/languagemanual-windowingandanalytics/) |
| 省略 ORDER BY 的默认 frame | 没有 ORDER BY、也没有显式 frame 时，窗口覆盖整个 partition；不能默认为“从第一行到当前行”。 | [WindowingAndAnalytics：默认窗口](https://hive.apache.org/docs/latest/language/languagemanual-windowingandanalytics/) |
| ROWS 与 RANGE | ROWS 用排序后物理行位置界定边界；RANGE 用排序值范围界定边界。出现重复时间或金额值时，它们可能给出不同结果，不能仅称“二者都是行数”。 | [WindowingAndAnalytics 与其 Windowing Specifications 设计说明](https://hive.apache.org/docs/latest/language/languagemanual-windowingandanalytics/) |
| LAST_VALUE 默认等于分组最后一个值 | LAST_VALUE 取当前 frame 内最后值；有默认累计 frame 时通常不是整个 partition 的最后值。需要全组最后值时显式写 `ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING`。 | [WindowingAndAnalytics](https://hive.apache.org/docs/latest/language/languagemanual-windowingandanalytics/) |

窗口建议例子（示意数据按 `id` 唯一排序）：

```sql
SELECT id, amount,
       sum(amount) OVER (
         ORDER BY id ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
       ) AS running_total,
       last_value(amount) OVER (
         ORDER BY id ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING
       ) AS final_amount
FROM sales;
```

这里显式 frame 的选择是基于官方默认规则的写作建议；不同窗口函数有自己的 frame 约束，不能机械地给排名、LEAD/LAG 等函数套相同 frame。

### explode 与 lateral view

`explode(array)` 为数组元素生成多行；`explode(map)` 生成 key/value 两列。`LATERAL VIEW` 把 UDTF 输出与当前输入行组合，便于一起选取原行的其他列。它不是“任意两个表直接横向合并”。多个独立 explode 连续展开可能产生组合数量乘积；若期望按位置对应，需按位置建模。[UDF：UDTF](https://hive.apache.org/docs/latest/language/languagemanual-udf/#built-in-table-generating-functions-udtf)、[LateralView](https://hive.apache.org/docs/latest/language/languagemanual-lateralview/)

普通 `LATERAL VIEW explode` 对不产生任何输出的输入行不会保留结果；需要保留空数组等对应的源行时使用 `LATERAL VIEW OUTER`，UDTF 列为 NULL。[LateralView：Outer Lateral Views](https://hive.apache.org/docs/latest/language/languagemanual-lateralview/#outer-lateral-views)

## Hive 执行与配置核对

以下默认值以 [HiveConf 3.1.2 固定源码](https://github.com/apache/hive/blob/rel/release-3.1.2/common/src/java/org/apache/hadoop/hive/conf/HiveConf.java) 为准；不同发行版或现有集群可以覆盖，教程应让读者 `SET 参数名;` 查看有效值。

| 核对项 | 建议正文采用的表述 |
| --- | --- |
| 执行引擎 | 3.1.2 的 `hive.execution.engine` 默认 `mr`，允许 mr/tez/spark；MR 已被该源码注明为历史引擎。不能写“Hive SQL 都必须转成 MapReduce”，简单查询还可能走 Fetch。 |
| Fetch | `hive.fetch.task.conversion` 默认 `more`，阈值 `1073741824` 字节。适用部分单源 SELECT/FILTER/LIMIT 等，不是开启后所有查询都免执行引擎；聚合、distinct、子查询、join、lateral view 等受限。 |
| strict 检查 | `hive.mapred.mode` 已弃用；优先说明 `hive.strict.checks.*`。3.1.2 orderby.no.limit、no.partition.filter、cartesian.product 默认 false，type.safety 和 bucketing 默认 true。不要把 strict 开关描写为万能性能优化。 |
| 并行 | `hive.exec.parallel` 默认 false，`hive.exec.parallel.thread.number` 默认 8。只让可同时运行的独立任务并行；存在数据依赖的阶段仍须等待，实际并发还受 YARN 队列资源约束。 |

Apache Hive 的新版本文档仍可能保留历史 MR 描述。若正文切换到 Hive 4.x，需重新按该发行版说明引擎、Java、Tez 组合，不能只改一处版本号。[Hive 官方当前发行组合](https://hive.apache.org/downloads.html)

## ZooKeeper 核对

以下是可选 ZooKeeper 3.8.4 独立实验的范围，不作为 Hadoop HA 集成已验证的声明。

| 核对项 | 建议正文采用的表述 | 官方依据 |
| --- | --- | --- |
| 多数派 | 普通多数派 quorum 要超过投票成员的一半，且这些节点彼此可通信；3 台可容忍 1 台失败，5 台可容忍 2 台。奇数是减少冗余成员的推荐，不是偶数配置完全不能运行。 | [3.8.4 管理手册：Deployment](https://zookeeper.apache.org/doc/r3.8.4/zookeeperAdmin.html) |
| 同机伪集群 | 在同一机器启动多个进程可观察选举和故障，但不具备机器级容错；正式 ensemble 建议至少三台独立机器。 | [3.8.4 管理手册：Required Software / Clustered Setup](https://zookeeper.apache.org/doc/r3.8.4/zookeeperAdmin.html) |
| watch 全是一次性 | exists/getData/getChildren 注册的标准 watch 是一次性触发，后续需重新注册；3.6.0+ 另有 `addWatch` 的 persistent/recursive watch，所以 3.8.4 不能概括成“所有 watch 一次性”。 | [3.8.4 Programmer's Guide：Watches](https://zookeeper.apache.org/doc/r3.8.4/zookeeperProgrammers.html#ch_zkWatches) |
| watch 是可靠逐次消息队列 | 标准 watch 通知变化后需要重新读取状态；事件与重注册之间可能发生多次变化，不能依靠它记录每次业务事件。断连时也要处理 session 状态。 | [Programmer's Guide：Things to Remember about Watches](https://zookeeper.apache.org/doc/r3.8.4/zookeeperProgrammers.html) |
| 临时节点断 TCP 就马上删除 | ephemeral znode 的生命周期关联会话；网络瞬断和 session expiration 不同。断开连接不意味着服务端立即确认会话过期。 | [Programmer's Guide：Sessions / Ephemeral Nodes](https://zookeeper.apache.org/doc/r3.8.4/zookeeperProgrammers.html) |
| `ruok`、`stat` 默认可用 | 3.5.3+ 四字命令受 `4lw.commands.whitelist` 控制，3.8.4 默认只允许 `srvr`。练习需明确列出要用的命令，例如 `srvr,ruok,stat`，不必开放 `*`。 | [3.8.4 管理手册：4lw.commands.whitelist](https://zookeeper.apache.org/doc/r3.8.4/zookeeperAdmin.html) |
| ruok 返回 imok 就证明整个集群健康 | ruok 的服务端回应只说明该进程活跃、绑定端口可应答，不证明它已加入 quorum 或所有集群功能正常；结合 `srvr`/`stat` 的角色与 ensemble 状态检查。 | [3.8.4 管理手册：Four Letter Words](https://zookeeper.apache.org/doc/r3.8.4/zookeeperAdmin.html#sc_zkCommands) |

## 写作使用边界

- 命令、配置默认值和 SQL 运行示例按明确的组件版本说明；同一节不要混合 Apache 原生版、厂商发行版和当前开发分支的行为。
- 直接依据固定版本源码得出的结论已标出源码位置；新版差异单独注明引入版本。
- 没有执行完整分布式 Hadoop、HiveServer2、metastore 和 ZooKeeper 集群，不能据本文写“以上环境已实测通过”。文章构建通过只能验证站点内容和链接引用方式，不能证明分布式命令运行成功。
- 本文件属于内部研究记录；文章标题、描述、正文、图注不要叙述迁移来源、纠错过程或本核对文件的产生经过。

## 逐页草稿修正清单（2026-12-01 补充）

已完整阅读 `outputs/hadoop-migration/drafts/` 下 Hive 17 篇、MapReduce 9 篇、YARN 5 篇、ZooKeeper 2 篇，共 33 篇。以下路径均相对于该草稿目录；“编译错误”是对现有代码的静态判断，未运行完整集群。草稿开头新增的描述和导语有时已经许诺“完整示例”“Counter”“三节点”，但后面的旧正文尚未实现，需一并补齐。

### hive/basics.md

- 把“本质就是 HQL 转 MapReduce”“全部数据只在 HDFS、全部程序在 YARN”改成有环境前提的描述。3.1.2 可选 mr/tez/spark，且部分查询使用 Fetch；文件系统也不应被限定为仅 HDFS。[HiveConf 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/common/src/java/org/apache/hadoop/hive/conf/HiveConf.java)
- 删除“Hive 与数据库除了语法再无类似”“数据库只适合较小数据”等无依据的二分；说明本教程练习的是面向批量分析的文件表。
- “没有索引所以必须扫全表”错误：分区裁剪、列裁剪以及 ORC 的统计索引会跳过不相关数据。“数据加载后不能更改”也需区分非事务表与 ACID 表的 UPDATE/DELETE/MERGE。[Hive DML](https://hive.apache.org/docs/latest/language/languagemanual-dml/)、[ORC v1 规范](https://orc.apache.org/specification/ORCv1/)
- 修正 `SMALINT` 为 `SMALLINT`；类型表补 DATE、DECIMAL。把 STRING 的“2 GB 字符数”改成实现上限与编码字节数有关的说明，不能把字节数直接当字符数。MAP 按 key 查找，不存在“`map['last']` 获取最后元素”的顺序语义。[Hive Data Types](https://hive.apache.org/docs/latest/language/languagemanual-types/)

### hive/setup.md

- 标题承诺 Beeline，但全文没有 JDBC URL、`beeline -u`、连接后查询与退出步骤；补上明确可执行的客户端段落，不能只启动 HiveServer2。[HiveServer2 Clients](https://hive.apache.org/docs/latest/user/hiveserver2-clients/)
- 选择 MySQL 主线时不用先初始化 Derby；Derby 单进程占用问题不等于“元数据不保存/所有客户端永远不能共享”。区分 RDBMS、嵌入式 metastore 与远程 metastore 服务这三个概念。[Metastore 3.0 Administration](https://hive.apache.org/docs/latest/admin/adminmanual-metastore-3-0-administration/)
- 所有路径统一为 `$HIVE_HOME`，当前 `/opt/module/hive` 与 `apache-hive-3.1.2-bin` 混用；主机统一使用本批集群命名。`hive.cli.print.*` 不是 Beeline 输出设置；Beeline 使用 `--showHeader`、`--outputformat` 等自身选项。[HiveServer2 Clients](https://hive.apache.org/docs/latest/user/hiveserver2-clients/)
- 不把重命名某个固定版本日志 jar 作为所有安装必做步骤；先说明多 SLF4J binding 的实际诊断。不要为初始化数据库无条件关闭 `schema.verification` 和 notification API 授权；原生 3.1.2 这两项默认 true，已用 schematool 初始化后应保留版本一致性检查。[MetastoreConf 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/standalone-metastore/src/main/java/org/apache/hadoop/hive/metastore/conf/MetastoreConf.java)
- 准备元数据库账号、JDBC 驱动、warehouse/scratch 权限后再启动服务；配置示例不要假定任何用户的 MySQL root 密码是 `root`。JDBC 驱动必须与选定 MySQL 版本、类名匹配，不应不加说明地指定过旧驱动。[Metastore 配置](https://hive.apache.org/docs/latest/admin/adminmanual-metastore-3-0-administration/)

### hive/tables.md

- `/user/hive/warehouse/<db>.db` 是常见默认布局，不是所有数据库强制路径；default 数据库也不等于 `default.db`。`LOCATION` 是关联数据位置，不是自动搬运、清洗文件。[Hive DDL](https://hive.apache.org/docs/latest/language/languagemanual-ddl/)
- 把 `DROP DATABASE ... CASCADE` 解释为删除其包含对象，而不只是“强制删除”这个模糊标签；结合 managed/external 类型解释数据后果。
- 删除“需要压缩就用 SequenceFile”的排他表达，TextFile 可使用相应 codec，ORC/Parquet 也有自己的压缩。把 CREATE TABLE、分隔符、STORED AS 拼成一份完整示例。
- `ADD/CHANGE/REPLACE COLUMNS` 主要修改元数据；尤其 REPLACE COLUMNS 不是自动改写旧文件字段。转换 managed/external 也不是移动文件，且 transactional/strict managed 场景存在额外限制。[Hive DDL：Alter Columns / Table Properties](https://hive.apache.org/docs/latest/language/languagemanual-ddl/)

### hive/data-transfer.md

- `location '/student;` 缺结束引号，必须改成完整 `LOCATION '/student';`；示例表名不能与上面 CTAS 已创建的 `student2` 冲突。
- 把 LOAD 的复制/移动和 Hive 3 的 INSERT 重写条件补入；`LOCAL` 在 HS2 场景指服务器本地文件，不是 Beeline 所在电脑。`LOCATION` 仅关联位置。[Hive DML](https://hive.apache.org/docs/latest/language/languagemanual-dml/)
- 多表 INSERT 示例同时从 `student` 读取并向同一表覆盖另两个分区，不宜作为首个数据写入例子；改成独立源表和两个明确目标分区，先展示输入再展示结果，避免读者混淆覆盖范围。
- EXPORT/IMPORT 保存的元数据与普通 `INSERT ... DIRECTORY` 数据导出不同；shell 重定向还受客户端表头与输出格式影响，不能保证得到原数据文件。TRUNCATE 说明保留结构而非“删除管理表”，并补 Trash/auto.purge 条件。[Hive DML](https://hive.apache.org/docs/latest/language/languagemanual-dml/)、[Hive DDL](https://hive.apache.org/docs/latest/language/languagemanual-ddl/)

### hive/partitions.md

- “分区字段不能是表中已经存在的数据”应改成“不能在普通列定义和 PARTITIONED BY 中重复声明同名列”；查询里它仍是可用列，来源可来自原始数据。
- `dept_partition` 只声明了 day，后面 `partition(day=...,hour='15')` 必须改成 `dept_partition2`；DESC 输出的 month 也应改成 day。补齐 `dept_partition_dy` 建表，再运行动态写入。
- 所有配置示例要有 `SET ...;`，不能把裸 `hive.exec...=...` 当 shell 命令。删除“365 个不同日期就一定要把 pernode 设成大于 365”的绝对句；pernode 是单个执行节点创建的分区数，不等于全局 distinct 日期数。[HiveConf 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/common/src/java/org/apache/hadoop/hive/conf/HiveConf.java)
- 删除末尾“3.x 不需开启非严格模式”：自动推导分区说明不等于绕过 strict 约束；示例显式 PARTITION、动态列放 SELECT 尾部，全部动态时用 nonstrict。说明 DROP PARTITION 的 managed/external 数据行为，修复目录时使用对应表。[Dynamic Partition Inserts](https://hive.apache.org/docs/latest/language/languagemanual-dml/#dynamic-partition-inserts)

### hive/buckets.md

- 不把 `LOAD DATA INPATH '/student.txt'` 与 INSERT 当成无需条件的等价分桶写入。3.1.2 的严格分桶检查、文件命名和 INSERT 重写行为会影响 LOAD；主要例子使用建好的源表 INSERT SELECT。[Hive 3 LOAD 规则](https://hive.apache.org/docs/latest/language/languagemanual-dml/#loading-files-into-tables)
- 删除“Reducer 大于等于桶数就正确”“必须从 HDFS LOAD”“不能用本地模式”的通用规则；说明分桶由写入计划保证，不能手调 Reducer 数代替正确布局。
- 4 桶不是对文件数量的永久承诺，多次写入可能为一个桶留下多个文件。哈希也不能照抄成所有类型和版本都一致的简单公式。[BucketedTables](https://hive.apache.org/docs/latest/language/languagemanual-ddl-bucketedtables/)
- x 是本次逻辑采样组编号而非“从第几个物理桶开始”；y 与物理桶数匹配时可裁剪，并不等于无条件要求 y 必须为桶数的倍数或因子才能查询。用官方 32 桶、OUT OF 16 / 64 的例子解释，且不要承诺按桶抽样具有统计代表性。[Sampling](https://hive.apache.org/docs/latest/language/languagemanual-sampling/)

### hive/queries.md

- 删除 Oracle 风格 `sysdate`、`rowid`、`rownum` 的 Hive 通用伪列介绍。Hive 的 ACID `ROW__ID` 是另一个概念；普通编号用 `row_number()`，当前时间用 current_date/current_timestamp。3.1.2 的 `||` 有拼接语法，不能与这些不适用条目一起全部删除。[3.1.2 IdentifiersParser.g](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/parse/IdentifiersParser.g)
- `or` 示例误写 `and`；BETWEEN 的展开误写 `=>`，应为 `>=`；运算表中的位或行已损坏，需要正确转义 `|`。
- 移除本版不支持的量化比较 ANY/ALL 示例；ALL 的中文定义本来也不应是“任意一个”。EXISTS 判断子查询是否有行，不等价于 `= ANY`。[HIVE-13582](https://issues.apache.org/jira/browse/HIVE-13582)
- 不照搬多列 `(姓名,工资) IN (SELECT...)`；本版文档支持的 IN 子查询为单列，改成关联 EXISTS，并说明 NULL 情况。不要把 IN 段的小标题错误写为 all。[SubQueries](https://hive.apache.org/docs/latest/language/languagemanual-subqueries/)
- Hive LIKE 的通配符是 `%` 和 `_`，不是 SQL Server 的 `[charlist]` / `[!charlist]`；字符类改用 RLIKE。3.1.2 grammar 没有示例所写的 `LIKE ... ESCAPE ...` 尾子句，转义应按 Hive 字符串与 LIKE 的规则给出经核对例子。[3.1.2 IdentifiersParser.g](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/parse/IdentifiersParser.g)
- LIMIT 不提供稳定的“前 n 个”业务次序；想稳定展示结果时配合 ORDER BY 和唯一的次级排序列。[Select](https://hive.apache.org/docs/latest/language/languagemanual-select/)

### hive/aggregation.md

- SUM、AVG、MIN、MAX 的返回类型不能一律写 DOUBLE。3.1.2 SUM 对整数通常返回 BIGINT、浮点返回 DOUBLE、DECIMAL 返回相应 DECIMAL；AVG 的 DECIMAL 有单独 evaluator；MIN/MAX 保留输入的可比较类型。[GenericUDAFSum](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDAFSum.java)、[GenericUDAFAverage](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDAFAverage.java)、[GenericUDAFMin](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDAFMin.java)
- `maxcol)` 改成 `max(col)`；补充聚合忽略 NULL 与 COUNT(*) 的区别，给一份含 NULL 的小表和真实结果。HAVING 示例应至少包含一个聚合结果筛选，让 WHERE/HAVING 的区别可见。

### hive/sorting.md

- 删除“ORDER BY 是唯一可以使用别名的关键字”，例如 SELECT 别名也可用于 SORT BY；每种子句可解析哪些表达式由该子句语义决定。[SortBy](https://hive.apache.org/docs/latest/language/languagemanual-sortby/)
- 全局排序单个最终 Reducer 是本教程 MR 环境的执行说明，不宜扩写成所有引擎和优化计划的绝对规则；ORDER BY 后还可有 LIMIT，不能解释成永远是 SELECT 的最后文本。
- 补 NULL 默认顺序、数值与字符串排序差异；CLUSTER BY 的同列分发加升序特性可保留。MR Reducer 参数例子明确仅对当前 MR 计划说明。[SortBy](https://hive.apache.org/docs/latest/language/languagemanual-sortby/)

### hive/joins.md

- 去除 NATURAL JOIN 可用功能条目，或明确只是其他 SQL 方言术语，本版用显式 ON/USING。[3.1.2 FromClauseParser.g](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/parse/FromClauseParser.g)
- UNION、INTERSECT、MINUS 例子都要给同列数、兼容类型与列名的两份输入；MINUS 是左查询中不在右查询里的行，不能只写“表2没有的行”而不明确左侧。
- 3.1.2 支持 INTERSECT/EXCEPT/MINUS 的 DISTINCT/ALL，保留并注明边界；增加重复行测试，区别 DISTINCT 和 ALL。[HIVE-12765](https://issues.apache.org/jira/browse/HIVE-12765)、[3.1.2 setOperator](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/parse/HiveParser.g)
- 补 LEFT JOIN 后 WHERE 过滤右表列会删除未匹配行的例子；说明同 key 多行会形成相应匹配组合，不是始终一对一。[Joins](https://hive.apache.org/docs/latest/language/languagemanual-joins/)

### hive/strings.md

- CONCAT 示例中的 `‘abc’`、`'def’` 改为 ASCII 引号，所有 SQL 加分号并附短输出。
- `regexp_extract` 不是“拆分并返回第 index 个字符”：index 0 返回完整匹配，1/2 是捕获组；现例分别为 `foothebar`、`the`、`bar`。split 的 pat 是正则，不是默认按字面字符串分隔。[Hive UDFs](https://hive.apache.org/docs/latest/language/hive-udfs/)
- `find_in_set('cd','{ab,cd,ef}')` 误用了大括号，改成 `'ab,cd,ef'`；虽然这个 cd 偶然仍在第 2 位，首尾项却已被括号污染。说明不存在返回 0、参数 NULL 返回 NULL。
- lpad/rpad 还会在目标长度短时截断，不能只描述为“补足”；说明 substr 的 1-based 与负索引。JSON 示例若后续做数值计算，要区分提取结果字符串和 CAST 后数值。[Hive UDFs](https://hive.apache.org/docs/latest/language/hive-udfs/)

### hive/numbers-conditions.md

- `floor(3.1415926,4)`、`ceil(...,4)`、`ceiling(...,4)` 都是参数个数错误，改为单参；DOUBLE 输入的 floor/ceil 返回 BIGINT，DECIMAL 输入有自己的返回类型，不能给所有输入一个固定类型。[GenericUDFFloorCeilBase 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDFFloorCeilBase.java)
- round 的第二个签名补 `INT d`。`round(DOUBLE)` 返回 DOUBLE；源码还按整数、FLOAT、DECIMAL 等输入保留或推导不同输出类型，不能写“返回 BIGINT 整数部分”。若需要输出类型绝对明确，示例显式 CAST DOUBLE 或 DECIMAL。[GenericUDFRound 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDFRound.java)
- rand 返回 DOUBLE，范围 `[0,1)`；指定 seed 是可复现随机序列，不是每行一个固定常数。[UDFRand 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/UDFRand.java)
- `log2(double base,double a)` 是签名笔误，应为 `log(base,a)`；asin 示例实际调用 sin，改为 asin；abs 的残缺签名重写。
- unhex 返回 BINARY，不是 STRING；采用 `unhex('616263')`，需要可读文字时显式 `CAST(... AS STRING)`。说明 exp 的 e 是自然常数，角函数输入单位是弧度。[UDFUnhex 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/UDFUnhex.java)、[Hive UDFs](https://hive.apache.org/docs/latest/language/hive-udfs/)
- IF/CASE/COALESCE 的各分支需要可兼容类型；CASE 不写 ELSE 的结果为 NULL。金额例子优先 DECIMAL 并给舍入结果，不能把浮点演示直接当精确金额方案。

### hive/dates.md

- 全文 SQL 改用 ASCII 引号和 `HH:mm:ss` 中的 ASCII 冒号；`elect months_between` 修正 SELECT。显式格式里全角冒号可能被当成格式的字面字符，但不应与标准时间戳解析示例混用。
- 3.1.2 的 to_date、date_add、date_sub 返回 DATE，不是 STRING。[GenericUDFDate](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDFDate.java)、[GenericUDFDateAdd](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDFDateAdd.java)
- UNIX 秒值是相对于 UTC epoch 的时刻，不是“当前时区的时间戳”；时区影响字符串的解析与格式化。固定本节时区、区分秒/毫秒，再给可复现输出。[Hive 日期函数](https://hive.apache.org/docs/latest/language/hive-udfs/)
- add_months/next_day 的起点是传入日期，不是“当前时间”；next_day 严格寻找之后的指定星期。dayofweek 需给 1=周日到 7=周六；months_between 的小数部分按 31 天等规则计算，不能当作简单日期天数除以平均月长。[Hive 日期函数](https://hive.apache.org/docs/latest/language/hive-udfs/)

### hive/windows.md

- `sum(col) over()` 没有排序时不是逐行累计，而是全 partition 的总和；count 同理。first/last_value 都受 frame 限制，默认 LAST_VALUE 不是全分区末值。
- LAG/LEAD 的 DEFAULT 在目标行不存在时生效，不是“目标行的列为 NULL 就替换”。需要替换 NULL 时另用 COALESCE。[GenericUDFLeadLag 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDFLeadLag.java)
- `ORDER BY rows...` 缺少排序表达式，`fllowing` 拼错；给一份完整 SELECT。RANGE 的偏移基于排序值而非行数，删除“非条件表达式中等同 ROWS”。
- row_number 不能当作持久稳定主键；没有完整排序时并列行编号不稳定。percent_rank 是 `(rank-1)/(partition_rows-1)`，不是“当前物理行号减一”。
- 删除“窗口一般不与 GROUP BY 搭配”的限制式表达；Hive 支持先分组再对聚合结果做窗口。用重复排序值和 NULL 的小数据表展示 ROWS/RANGE，图中的既有错误也要结合图注纠正。[WindowingAndAnalytics](https://hive.apache.org/docs/latest/language/languagemanual-windowingandanalytics/)

### hive/explode.md

- CONCAT_WS 跳过 NULL 参数，但不会跳过空字符串；`concat_ws('|','a','','b')` 中间应有两个分隔符。草稿把两者混为一谈。[GenericUDFConcatWS 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDFConcatWS.java)
- “COLLECT_SET 只接受基本类型”不适用于 3.1.2，固定源码允许 primitive/struct/map/list；若文章只示范字符串，也不要宣称只支持基本类型。collect_set 不保证期望的业务顺序，要稳定拼接时 `sort_array(collect_set(...))`。[GenericUDAFCollectSet 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDAFCollectSet.java)
- split 是返回数组的普通 UDF，不是与 explode 同类的 UDTF。补建表/输入、map explode 两列、空数组的 OUTER 例子；当前导语许诺 OUTER 而正文没有。[LateralView](https://hive.apache.org/docs/latest/language/languagemanual-lateralview/)

### hive/optimization.md

- Fetch 的 none 只关闭这项转换，不代表包括 DDL/统计回答等所有语句都必走 MR；minimal 不含任意列投影，more 也受单源、无 join/聚合等条件和大小阈值约束。[HiveConf 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/common/src/java/org/apache/hadoop/hive/conf/HiveConf.java)
- 删除“NULL key 过滤必须 outer join”。等值内连接中可按语义过滤 NULL；外连接的保留侧不能随意删行。随机替换 NULL 若会误匹配正常值或使用 NULL 安全连接，会改变结果。倾斜优化先说明保持什么连接语义。[Joins](https://hive.apache.org/docs/latest/language/languagemanual-joins/)
- “小表放左/右完全无区别”需限定连接类型和优化器；SMB 需要桶/排序及兼容布局等条件，不是分桶后把 Reducer 设 -1 就实现。
- `hive.mapjoin.smalltable.filesize=25000000` 不是唯一的自动 MapJoin 门槛；3.1.2 另有 noconditionaltask.size，默认 10000000。`hive.groupby.mapaggr.checkinterval=100000` 是检查间隔，不是最终聚合条目数。[HiveConf 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/common/src/java/org/apache/hadoop/hive/conf/HiveConf.java)
- 删除“COUNT DISTINCT 总是一个 Reducer”“先 GROUP BY 再 COUNT 绝对值得”“笛卡尔积只能一个 Reducer”之类引擎和计划无条件断言；用 EXPLAIN 比较实际计划，COUNT DISTINCT 改写须保留 NULL 语义。[Hive UDFs](https://hive.apache.org/docs/latest/language/hive-udfs/)
- 谓词下推和列裁剪是两个优化，不应称子查询一定更好；`FROM a,b WHERE a.id=b.id` 从 Hive 0.13 起有隐式连接支持，删除末尾“Hive 不会优化 WHERE 等值连接”的错误概括。[Joins：Implicit join](https://hive.apache.org/docs/latest/language/languagemanual-joins/)
- 100 字节 max split 不能作通用推荐；FileInputFormat 的简化公式不保证对 CombineHiveInputFormat、ORC 或不可切分输入同样生效。合并输入切片与合并输出文件分开解释。
- 3.1.2 合并文件默认值是 `hive.merge.size.per.task=256000000`、`hive.merge.smallfiles.avgsize=16000000`，草稿写成 268435456/16777216 并标默认不准确。Reducer 估算需向上取整且至少 1，受最大值与估算数据量条件影响，不直接写无取整的除法。[HiveConf 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/common/src/java/org/apache/hadoop/hive/conf/HiveConf.java)
- SQL 注释改为 `--`，配置语句补 SET/分号；并行只适用于依赖关系允许的任务，不能认为提高线程数就总会加速。

### hive/storage.md

- Gzip TextFile 是单个文件通常不可切分，不等于有多个 gzip 文件的表无法并行；是否压缩也不是只由 TEXTFILE 名称决定。
- stripe 不是 HDFS block 的别名，row group 也不是 Mapper 的最小处理单元。ORC stride 索引除了位置还有统计；StripeFooter 主要描述 streams/encodings，文件行数在 Footer，PostScript 提供 footer/metadata 长度和压缩等。当前多处解释互换了职责。[ORC v1](https://orc.apache.org/specification/ORCv1/)
- 将 `STORED AS ORC; TBLPROPERTIES(...)` 拼回同一 CREATE TABLE 语句，不能用中间分号拆断。ORC 的压缩由表属性控制；`hive.exec.compress.output=false` 不会把 ORC 自动变成未压缩纯文本。[ORC Hive Configuration](https://orc.apache.org/docs/hive-config.html)
- `mapreduce.output.fileoutputformat.compress.type=BLOCK` 是 SequenceFile 一类格式的压缩类型选择，不会把任意 TextFile/ORC 输出改造成块压缩。区分 Hive 多作业间的中间文件压缩与单个 MR shuffle 压缩。[SequenceFile](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/io/SequenceFile.html)
- “Parquet 目前不支持索引页”需删除笼统的目前；规范已有 Page Index，Hive 3.1.2 实现是否读写某项索引应按依赖版本另行确认。也不要承诺查询整行时行式格式必定更快。[Parquet File Format](https://parquet.apache.org/docs/file-format/)

### mapreduce/model.md

- Map-only 作业允许 0 Reduce，不能开头断言至少两个阶段。MapTask/ReduceTask 是逻辑任务及尝试，不应把每一个都无条件等同一个独立 JVM，uber 与 JVM 复用等会改变执行方式。[MapReduce Tutorial](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/MapReduceTutorial.html)
- `key.hashCode() & Integer.MAXVALUE % numReduces` 既拼错常量又缺必要括号，应为 `(key.hashCode() & Integer.MAX_VALUE) % numPartitions`。
- map-only 不走通常的按 key shuffle 排序；Reducer 输出也不再自动重排。“任何应用都会排序”“全局汇总只能一 Reducer”改成阶段内的条件说明，可先局部聚合再最终汇总。[Reducer API](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/Reducer.html)
- spill 通常按阈值在缓冲区填满前启动，buffer 越大并不必定越快，需同时考虑 JVM 堆和 GC；保留可观察参数，删除性能保证。

### mapreduce/wordcount.md

- “完整 Maven 项目”需给完整 POM/源码路径或清楚引用上一份项目，避免半个 dependencies 片段与后面另建 YarnDemo 混杂；统一包名。Tool 是 Hadoop Common，不是“Yarn 的 Tool 接口”。[ToolRunner](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/util/ToolRunner.html)
- `split(" ")` 会因连续空格产生空词，也不处理 tab；用 StringTokenizer 或明确处理 `\\s+` 并跳过空行。默认 Text 排序结果中 `banzhang` 应在 `jellyrain` 前，草稿输出顺序不正确。[官方 WordCount](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/MapReduceTutorial.html)
- 两个 Driver 都要在访问 args[0]/args[1] 前校验参数个数，ToolDriver 的 args[0] 也一样。输入/输出路径使用参数，说明输出目录不能已存在。
- `root.test` 只在已建立相应队列时成立；不要借用尚未完成的 Fair 队列配置作为默认可运行值。依赖 assembly 的 fat jar 与最终提交的普通 jar 应明确选一个方案。

### mapreduce/serialization.md

- `toStiring()` 拼写错误且带 `@Override`，会编译失败，改为 `toString()`；概念片段 `compareTo` 相等时也返回 1，违反比较契约，改用能返回 0 的比较。
- FlowDriver 的 `package com.atguigu.mapreduce.writable` 与其他三类的 `com.jellyrain.mapreduce.writable` 不一致，又没 import，按展示结构无法编译。统一所有类路径和启动类名。
- 写明输入是真正的 tab 分隔文件，展示样本必须保留 tab；Mapper 使用 `split("\\t", -1)` 并校验列数/数值，不能把表头说明行也作为有效数据输入。可增加无效记录 Counter。
- 自定义 key 直接实现 WritableComparable 更明确；hashCode 要跨 JVM 稳定。toString 只影响文本输出，不是所有 OutputFormat 的序列化协议。[WritableComparable](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/io/WritableComparable.html)

### mapreduce/input.md

- FileInputFormat 的尾部 1.1 阈值针对计算后的 splitSize，不总是 HDFS blockSize；可切分判断先于该循环。[FileInputFormat 3.1.3](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-mapreduce-project/hadoop-mapreduce-client/hadoop-mapreduce-client-core/src/main/java/org/apache/hadoop/mapreduce/lib/input/FileInputFormat.java)
- 获取输入切片示例先声明 `FileSplit` 再使用，补分号，并注明只适用于确实为 FileSplit 的输入，不能照搬到 CombineFileSplit。
- “四个均小于 6 KB 的文件 + 最大 4 MiB，得到 3 个切片”的例子与给出的数据条件不能推出该结果；20 MiB 示例注释还写 4 MiB。提供明确文件大小、输入布局和实际 split 输出，不能凭阈值承诺固定数量。[CombineFileInputFormat](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/lib/input/CombineFileInputFormat.html)
- Combine 输入还按节点、机架和 pool 组合，不是把全局文件按列出的顺序依次凑数；“虚拟存储块”只能作为特定实现示意，不要当成另建了一层持久存储。

### mapreduce/shuffle.md

- 默认比较方式由 key 类型决定，数字 Writable 按数值排序，不能概括为全部字典序。map-only 也不应被纳入所有记录都排序的断言。[WritableComparable](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/io/WritableComparable.html)
- Partitioner 返回范围是 `[0,numPartitions)`；允许某些分区无人写入，不需要“逐一累加出现”。目前 ProvincePartitioner 硬编码 0..4，必须配 5 个 Reducer 并校验手机长度；包名 `jelllyrain` 与前文也不一致。
- 输出路径 `D\\partitionout` 少冒号；改为命令行参数。使用上一节 FlowBean/Mapper/Reducer 时给 import 或统一包名，不能用“上一节查找”代替可运行代码关系。
- 排序例子列出的输入是原始日志，但 Mapper 读取的是“手机号、上行、下行”汇总文件：输入第 2 列本是手机，第三列本是 IP，会在 `parseLong` 失败。必须先跑流量汇总，再明确以其输出作为排序输入。
- FlowBean 只按 sumFlow 比较，value 只保存手机号，导致同总量不同上下行数据被视为同组；代码依赖 reduce values 迭代时会复用更新 key 对象这一内部行为来输出明细。准确说法是“缺少稳定的明细表示，依赖对象复用副作用”，不能声称已实测必然丢数据。改成 `(总量,手机号)` 排序 key + 完整明细 value，并保证稳定 hashCode；多 Reducer 场景另做明确分区。[ReduceContextImpl 3.1.3](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-mapreduce-project/hadoop-mapreduce-client/hadoop-mapreduce-client-core/src/main/java/org/apache/hadoop/mapreduce/task/ReduceContextImpl.java)、[WritableComparable](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/io/WritableComparable.html)
- Combiner 不保证每个 Mapper 只运行一次，也可在其他合并路径运行；只保留不影响结果的求和例子，说明输入输出类型与局部合并约束。[MapReduce Tutorial](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/MapReduceTutorial.html)

### mapreduce/output.md

- 需求是 jellyrain/e:，代码却按 atguigu/d: 过滤并写出，须统一条件和路径。
- RecordWriter 不能对每个任务尝试直接创建同两个绝对文件；这会绕过临时输出/提交目录，多任务、重试或推测执行可能互相覆盖。使用 FileOutputFormat 工作路径和任务唯一文件名，或以 MultipleOutputs 实现，再解释 OutputCommitter。[FileOutputFormat 工作文件 API](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/lib/output/FileOutputFormat.html)
- 构造流失败时应抛 IOException，让任务失败，不是 printStackTrace 后留下 null 流继续执行；资源关闭要覆盖构造中途失败。
- `writeBytes` 不是 UTF-8 文本编码，非 ASCII 日志会损坏；明确用 UTF-8 字节输出。OutputFormat 是抽象类，不是接口；输出目录的必要性不仅是 `_SUCCESS` 文件，还包括输出检查与提交机制。

### mapreduce/joins.md

- MapJoinDriver 包名是 com.atguigu，Mapper 是 com.jellyrain，按展示结构缺 import，统一后才能编译；路径、参数改成同一运行环境。
- `context.getCacheFiles()` 给出的 URI 不应直接用默认 HDFS 的 FileSystem 去打开 `file:///D:/...`；正式例子从 HDFS 发布缓存，并通过本地化别名读取已分发的本地文件，不能把缓存优化写成每个 Mapper 再远程读取原始路径。[Job cache file API](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/mapreduce/Job.html)
- `while (StringUtils.isNotEmpty(line = reader.readLine()))` 遇第一个空行就停止，后面有效商品不再加载；改为判断 `!= null`，空行单独跳过，使用 try-with-resources。
- 当前 Reduce Join 只保存一个 pdBean，Map Join 的 HashMap 也覆盖重复 pid；明确商品 pid 唯一约束或支持一对多。没有维度匹配时当前代码输出 null 名称，需明确要 inner join 还是保留订单的 left join。给匹配、缺失、重复三类输入。
- Reducer 保存 values 时复制对象是必要的，但不能把源码行为解释成“迭代器只会把最后一个值地址放进去”；捕获复制异常也应失败，而不是输出缺字段结果。[ReduceContextImpl](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-mapreduce-project/hadoop-mapreduce-client/hadoop-mapreduce-client-core/src/main/java/org/apache/hadoop/mapreduce/task/ReduceContextImpl.java)

### mapreduce/etl.md

- `job.setJarByClass(LogDriver.class)` 引用了本篇不存在的类，改成 WebLogDriver；不要在 main 中覆盖 args 为硬编码 Windows 路径。
- 导语和标题要求 Counter，但代码从未增量计数，Context 参数实际未使用；按缺列、非法数值等原因增加 `context.getCounter(...).increment(1)`，并在交付示例中显示 Counter 结果。[MapReduce Tutorial：Counters](https://hadoop.apache.org/docs/r3.1.3/hadoop-mapreduce-client/hadoop-mapreduce-client-core/MapReduceTutorial.html)
- 字段大于 11 不等于日志有效；明确采用的日志格式。若是包含引号内空格的 Web access log，`split(" ")` 不能正确解析；若只演示空白分隔格式，就给自包含样本和受限规则。

### mapreduce/compression.md

- 删除无硬件、数据内容和测量方法的固定压缩速度表，或明确其仅为无可复现条件的历史示意，不当作当前选型数据。
- Snappy 的 Java codec 类存在不等于运行节点已经加载可用本地库；“CentOS7 以上自带”“Windows 默认不带”都不是 Hadoop API 兼容保证。用 `hadoop checknative -a` 检查实际构建和运行环境。[Native Libraries Guide](https://hadoop.apache.org/docs/r3.1.3/hadoop-project-dist/hadoop-common/NativeLibraries.html)
- `io.compression.codecs` 配置与 native 依赖可用性分别解释；当前表把二者混为一个默认值问题。LZO 是额外组件，不把某个第三方 InputFormat 的切分能力算成 Apache 原生保证。
- 不把普通 .snappy/.gz 文本的不可切分性推广到内含该 codec 的 SequenceFile、ORC、Parquet；输出压缩也可用于 map-only，不应一律命名为“Reducer 输出”。[SequenceFile](https://hadoop.apache.org/docs/r3.1.3/api/org/apache/hadoop/io/SequenceFile.html)
- 两个 Driver 的 com.atguigu 包名和 WordCountMapper/Reducer 引用未给匹配类，统一到已完成的 WordCount 项目；只增加压缩配置的片段应明确插入点。

### yarn/architecture.md

- 删除“等所有 Map 完成后才申请/启动 Reduce”。Hadoop 3.1.3 的 `mapreduce.job.reduce.slowstart.completedmaps` 默认 0.05，Reduce 可提前申请并进入 shuffle，真正 reduce 计算再等所需 Map 输出。[3.1.3 mapred-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-mapreduce-project/hadoop-mapreduce-client/hadoop-mapreduce-client-core/src/main/resources/mapred-default.xml)
- RM 分配资源，AM 联系 NM 启动应用自己的任务；不是 RM 直接决定“另外两台节点”并启动 Map。节点数量、数据本地性和 AM 所在位置都不能在通用流程里固定为两台。[YARN Architecture](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/YARN.html)
- 区分 Application ID、MR Job ID 与 HDFS staging 路径，不能说 RM 返回了所有 HDFS 资源路径。图如果画成完整 Map 栅栏后才启动 Reduce，须配图注校正。
- 进度 1000 ms 与完成 5000 ms 是两个配置项默认值，不要解释成 waitForCompletion 同时无条件启两个独立定时循环；保持与实际监控模式一致。[3.1.3 mapred-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-mapreduce-project/hadoop-mapreduce-client/hadoop-mapreduce-client-core/src/main/resources/mapred-default.xml)

### yarn/commands.md

- `application -list` 默认状态是 RUNNING、ACCEPTED、SUBMITTED，不是只列 RUNNING；ALL 是过滤选项值而非单个 Application 状态。[ApplicationCLI 3.1.3](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-yarn-project/hadoop-yarn/hadoop-yarn-client/src/main/java/org/apache/hadoop/yarn/client/cli/ApplicationCLI.java)
- 所有 `< Application Id >` 形式的 shell 示例换成 `application_...` 实际格式或无空格占位符；带空格尖括号会被 shell 当重定向。必要时先设 `app_id` 变量。
- `container -list` 范围是指定 attempt，不是所有集群容器；“只在运行中能查容器”需说明 AM、历史服务与保留信息条件。日志是否已聚合也取决于聚合配置与应用状态，补一个聚合日志入口和一个容器日志入口。[YARN Commands 3.1.3](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/YarnCommands.html)

### yarn/schedulers.md

- 删除“Fair 队列选择 FIFO 就等于 CapacityScheduler”；这是队列内的调度策略，不会把 Fair 的整个容量模型改成 Capacity。[FairScheduler](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/FairScheduler.html)
- Apache 原生默认 Capacity 的说法可保留；CDH 默认不是本批 Apache 基线，可删去厂商旁支，避免需要另立版本。
- DRF 例子统一 TB/TiB 与 GB/GiB 计算口径；3.1.3 本节只演示内存/CPU，不将网络带宽写成已默认参与调度的资源。指出 Capacity 默认按内存比较，DRF 需要相应配置。[Capacity Resource Calculator](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/CapacityScheduler.html#Other_Properties)
- 历史“缺额”算法图不应代替 3.1.3 的资源分配保证；保留原图时注明图在比较什么，不让读者误以为容器大小、应用需求或权重总相同。

### yarn/resources.md

- 删除 scheduler.client.thread-count “不能超过三台机器 CPU 线程之和”“任务超过 50 就增加”的规则；这是 RM 服务处理 RPC 的线程池，默认 50，不是集群任务并行上限。[yarn-default.xml 3.1.3](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-yarn-project/hadoop-yarn/hadoop-yarn-common/src/main/resources/yarn-default.xml)
- memory/vcores 的 XML 原始默认、硬件检测后的推断和本篇显式 4096/4 分开写；vcores 非硬件线程的简单同义词。`count-logical-processors-as-cores` 的条件在现有英文说明中已有，中文也需保留。
- 当前配置只是一个学习例子，不称生产通用最优配置；补 AM 与 map/reduce 申请值，显示总量扣除 AM 后还能分配多少任务。`maximum-allocation-vcores` 在 3.1.3 默认 4 这条可保留。
- `vmem-check-enabled=false` 不是“CentOS7 与 Java8 虚拟内存不共用”的修复；它是关闭虚拟地址空间检查，和物理内存检查不同。仅在分析具体内存诊断后选择，不能让读者误以为获得更多物理内存。[yarn-default.xml 3.1.3](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-yarn-project/hadoop-yarn/hadoop-yarn-common/src/main/resources/yarn-default.xml)

### yarn/queues.md

- `user-limit-factor=1` 不是“一个用户可用整个集群”，会限制用户在队列容量基础上的资源份额；当前 hive 容量 60/max 80 的例子需说明用户上限也参与。[Capacity Queue Properties](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/CapacityScheduler.html#Queue_Properties)
- 优先级只对相应 FIFO ordering policy 生效，不能只提高 cluster max 就承诺所有队列抢占资源；`yarn application -appID` 拼写应为 `-appId`。[ApplicationCLI 3.1.3](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-yarn-project/hadoop-yarn/hadoop-yarn-client/src/main/java/org/apache/hadoop/yarn/client/cli/ApplicationCLI.java)
- Fair 示例的 test 是叶队列，但 nestedUserQueue 的 primaryGroup 必须返回父队列；因此不能实现宣称的 root.group.username。把组队列都定义为 parent，并用实际用户名/主组示例核对路径，或改为明确的指定队列方案。[Fair placement rules](https://hadoop.apache.org/docs/r3.1.3/hadoop-yarn/hadoop-yarn-site/FairScheduler.html)
- `maxRunningApps` “默认 50、根据线程数设置”错误，50 只是文档样例。未设置时 3.1.3 默认 Integer.MAX_VALUE；它是应用数上限，不是线程数。[AllocationFileParser 3.1.3](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-yarn-project/hadoop-yarn/hadoop-yarn-server/hadoop-yarn-server-resourcemanager/src/main/java/org/apache/hadoop/yarn/server/resourcemanager/scheduler/fair/allocation/AllocationFileParser.java)
- Capacity 与 Fair 配置作为两次独立实验，切换 scheduler 类后重启 RM，再验证队列；不要在一份正在运行的 Capacity 实验中只刷新 Fair 分配文件就期待生效。

### zookeeper/overview.md

- “每个服务器在每个时刻都完全一致，客户端连哪台看到都一样”错误；ZooKeeper 不承诺跨客户端同时一致视图。说明更新顺序与本地读取的边界，必要时用 sync 协调。[Programmer's Guide：Consistency Guarantees](https://zookeeper.apache.org/doc/r3.8.4/zookeeperProgrammers.html)
- 多数派必须彼此可通信，仅“存活”不足以描述网络分区；基数应改为奇数。允许 observer 等角色时不能把集群成员只列 Leader/Follower。[Administrator's Guide](https://zookeeper.apache.org/doc/r3.8.4/zookeeperAdmin.html)
- “文件系统+通知”仅作类比：znode 保存少量协调数据，不是 HDFS 替代品。补会话、ephemeral 与标准/persistent watch，现正文未覆盖导语中的节点与会话模型。[Programmer's Guide](https://zookeeper.apache.org/doc/r3.8.4/zookeeperProgrammers.html)

### zookeeper/setup.md

- 标题是三节点，正文实际只配置 standalone；缺 `server.1/2/3`、各机 myid、成员主机、选举与同步端口、逐机目录和验证过程。必须完整补成三节点实验，结果应是一个 leader 和两个 follower，不能用 `Mode: standalone` 当三节点成功输出。[Clustered Setup](https://zookeeper.apache.org/doc/r3.8.4/zookeeperAdmin.html)
- 若采用 3.8.4，包名与所有路径统一为 `apache-zookeeper-3.8.4-bin`，不能保留 3.5.7 名称。若决定保留 3.5.7，则改用该版文档并不演示 3.6+ persistent watch。
- tickTime 是服务器用于多项超时配置的基本时间单位，不等于所有客户端和服务器永远每 tick 固定发送一次心跳；session 最小/最大超时也可配置。syncLimit 到期不是从静态成员配置永久删除服务器。[Administrator's Guide：Configuration](https://zookeeper.apache.org/doc/r3.8.4/zookeeperAdmin.html)
- 四字命令列白名单而非 `*`；ruok 的 imok 只证明进程可应答，不证明 quorum 健康。jps 进程存在也不能替代读写和角色验证。[Four Letter Words](https://zookeeper.apache.org/doc/r3.8.4/zookeeperAdmin.html#sc_zkCommands)

## 最终 Java 示例编译与逻辑验证（2026-12-01）

本轮只读取 `public/examples/hadoop`，复制到 `outputs/hadoop-migration/validation/project` 后编译。源文件 SHA-256、复制件一致性记录在 `outputs/hadoop-migration/validation/source-manifest.json`，九项（POM 和八个 Java 类）全部匹配。JDK 使用工作区便携 Temurin 8u514，Maven 3.9.9；`JAVA_HOME` 和 `Path` 仅设在验证进程内，依赖下载到工作区 `validation/m2`。

- `mvn package -DskipTests`：BUILD SUCCESS，八类均以 Java 8 编译；日志 `validation/maven-build.log`。这里的 `skipTests` 只是原示例工程没有测试类，不能将 Maven 的成功误记为业务测试通过。
- 另行编译并执行 `validation/ValidationHarness.java`：**1281 项断言、九组验证全部通过**；日志 `validation/harness-compile.log`、`validation/harness-run.log`。运行时仅有日志绑定/配置缺失提示，未影响断言。
- 覆盖 Writable 协议往返与截断输入、`FlowSort.Key` 在极值和随机样本上的反对称/传递性及 equals/hash 一致性、五路分区；WordCount 空白切词；FlowStats 无效行计数、聚合与 Combiner 分段合并；FlowSort 同总量不同明细记录保留；Reduce/Map 两种订单连接、缺产品和重复维表键；日志清洗计数；两个 task attempt 的路由输出与 UTF-8 内容；所有驱动的错误参数拒绝。
- 使用真实的 Mapper/Reducer/RecordWriter 方法，通过内存上下文和文件系统隔离验证。没有运行 LocalJobRunner、HDFS、YARN、HS2 或多节点集群；未下载 winutils。`HdfsFiles` 只验证编译和参数拒绝，未验证远程 HDFS 的连接、认证或文件操作。

### 最终 Hadoop/HDFS/MapReduce/YARN 文章复核

已逐篇读完四个目录的 28 篇正文，并对照提取出的 Java 示例。发现以下两项新问题，已交主代理修正文：

1. `src/content/posts/yarn/resources.md` 把 AM 容器设为 1024 MiB，却未覆盖 `yarn.app.mapreduce.am.command-opts`。Hadoop 3.1.3 的默认 AM Java 堆是 `-Xmx1024m`，默认 AM 容器是 1536 MiB；把容器降为 1024 后会没有给非堆内存留出预算。应同时设 AM command opts 为例如 `-Xmx768m`，或保留更大的容器。[3.1.3 mapred-default.xml](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-mapreduce-project/hadoop-mapreduce-client/hadoop-mapreduce-client-core/src/main/resources/mapred-default.xml)
2. `src/content/posts/yarn/queues.md` 的 Fair placement 第一条 `specified create=false` 遇到不存在的指定队列会返回空串，**继续后续规则**；不是立即拒绝。后续 `nestedUserQueue/primaryGroup` 仍可能将用户落入 `root.hadoop.hadoop`。应按整条规则链说明结果，不能断言所有无效指定队列都被拒绝。[3.1.3 QueuePlacementRule.assignAppToQueue 与 Specified](https://github.com/apache/hadoop/blob/rel/release-3.1.3/hadoop-yarn-project/hadoop-yarn/hadoop-yarn-server/hadoop-yarn-server-resourcemanager/src/main/java/org/apache/hadoop/yarn/server/resourcemanager/scheduler/fair/QueuePlacementRule.java)

此次编译与受控样本测试未发现八类 Java 源码的额外缺陷；这不替代集群、文件权限、真实输入规模和发行版依赖组合验证。

两项 YARN 修正文已复核：AM 1024 MiB 示例已显式增加 `-Xmx768m`；Fair 队列段落已按完整 placement 规则链描述回退和 reject。

## 最终 Hive 语法与函数验证（2026-12-01）

逐篇阅读 `src/content/posts/hive` 的 17 篇最终正文。内部项目 `outputs/hadoop-migration/validation/hive` 使用 Maven Central 的 `hive-exec:3.1.2`；ANTLR 3.5.2、Hadoop common/MapReduce API 3.1.0 与该版 POM 对齐。项目本身以便携 Java 8 编译通过，**没有启动 HiveServer2、Metastore、HDFS 或执行引擎**。依据：[Hive 3.1.2 POM](https://github.com/apache/hive/blob/rel/release-3.1.2/pom.xml)、[ParseDriver](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/parse/ParseDriver.java)。

### SQL 代码块解析

- 用带词法状态的切分器处理单引号、双引号、反引号、反斜杠、重复引号、行注释和块注释；仅在普通状态按分号切分。切分器正反例包含字符串内分号与源码行号。
- 初次扫描 149 条：124 条通过 `ParseDriver.parse`，25 条被拒绝，拒绝项全部是 `SET` 客户端配置命令；日期篇修正后重扫为 **148 条：124 条通过、24 条 SET 被拒绝**。没有其他 SQL 语法拒绝。
- SET 也确实送入同一解析器，原始拒绝结果全部保留，没有静默跳过。Hive 把 SET 交给 `SetProcessor`，其拒绝不等于文章中的 Beeline 命令有错。[3.1.2 CommandProcessorFactory](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/processors/CommandProcessorFactory.java)、[SetProcessor](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/processors/SetProcessor.java)
- SHOW、DESC、DDL、EXPLAIN、临时 ORC 表与 INSERT VALUES、stack CTE、MINUS/INTERSECT、ROWS/RANGE、动态分区、ORC/Parquet CTAS 均属于已通过解析的集合。
- 来源路径、行号、文章 SHA-256、拆分后语句和完整解析结果在 `validation/hive/final/manifest.json`、`results.tsv`、`report.json`。这只证明固定版本语法可接受；不证明表存在、类型兼容、权限、codec、元数据或查询执行正确。

### 函数的真实初始化与常量求值

- 字符串、数值、日期三篇表格抽取出 **48 个表达式**，逐条封装成 SELECT，48 条全部通过 ParseDriver。
- 使用 `TypeCheckProcFactory`、`ExprNodeEvaluatorFactory` 和实际的 GenericUDF/旧 UDF bridge 完成 48 项常量求值，均无异常；**190 项状态、返回类型、结果断言通过**。包括保留左/右空格、concat、split 数组、负数 pmod、三角函数、rand 的 DOUBLE 与取值范围、日期星期和周序号。浮点近似断言使用容差，不依赖客户端的小数打印格式。
- SQL 代码块中另有 12 条无 FROM 的常量 SELECT，共 **44 个输出表达式**，实际求值均无异常。带 FROM 的 28 条 SELECT 自动跳过，不能由常量求值结果推断整条表查询已经运行。当前日期/时间项只确认可初始化和求值，不对时钟固定值做断言。
- 另直接运行 3.1.2 的 stack、explode、SUM、AVG、collect_set、collect_list 实现，对文中有限样本做 **13 项断言**，检查行数、空/NULL 集合、NULL 聚合和去重。未验证 LATERAL VIEW OUTER 的表算子，也未运行窗口或连接作业。
- 可复核源码：[TypeCheckProcFactory](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/parse/TypeCheckProcFactory.java)、[ExprNodeGenericFuncEvaluator](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/exec/ExprNodeGenericFuncEvaluator.java)。脚本、日志、结果保留于 `validation/hive`；有 SLF4J 多绑定与 log4j 未配置提示，但编译、解析和断言均完成。

### 本轮发现并修正的日期语义

1. 最初 `dates.md` 设置 `hive.local.time.zone=Asia/Shanghai` 后，声称 `from_unixtime(1590000000)` 返回 `2020-05-21 02:40:00`，且将该字符串解析回同一秒值。**这不符合 Hive 3.1.2 的两个实现**：`UDFFromUnixTime` 和 `GenericUDFToUnixTimeStamp` 的格式器显式设置 UTC；实测前者返回 `2020-05-20 18:40:00`，后者解析 `2020-05-21 02:40:00` 为 `1590028800`。已交主代理改成 UTC 文本往返，最终重跑得到 `2020-05-20 18:40:00` 与 `1590000000`。不能用较新手册的会话时区说明覆盖固定版本实现。[UDFFromUnixTime 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/UDFFromUnixTime.java)、[GenericUDFToUnixTimeStamp 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDFToUnixTimeStamp.java)
2. 最初正文暗示无参 `unix_timestamp()` 在同一查询中逐行不稳定；3.1.2 初始化时实际读取 `SessionState.getQueryCurrentTimestamp()`，已改成“该无参重载弃用，优先 current_timestamp”，不再宣称每行重取系统时钟。验证器显式初始化查询时间戳后，三项当前日期/时间函数均可求值。[GenericUDFUnixTimeStamp 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf/generic/GenericUDFUnixTimeStamp.java)

其余窗口、连接和集合查询的有限样本结果已手工核对，未发现新增的高置信技术错误；这些结论保留静态核对的范围，不表述为集群执行测试。
