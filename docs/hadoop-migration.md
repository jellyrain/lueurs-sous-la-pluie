# Hadoop 模块迁移记录

迁移日期：2026-12-01。来源固定为 jellyrain/learn 的 `254f4d7a7849bcfd8001771e8bb89d899a74f238` 快照，与前批相同。该快照 Hadoop 目录的 index.html 集合、sitemap 与侧栏相互核对，共 74 页；当前 47 篇正文覆盖全部来源。拆合关系不能只按 sourceLink 唯一值计数。

正文按具体技术分为 Hadoop、HDFS、MapReduce、YARN、Hive、ZooKeeper，使用 series/seriesOrder 组织 11 个连续阅读序列。每篇 published 为迁移日期，showLicense 为 false，sourceLink 保留主要来源；旧站原始发布日期未知。

实验基线为 Hadoop 3.1.3、Hive 3.1.2、Java 8；ZooKeeper 独立练习采用 3.8.4。正文区分固定版本与新版本差异，不宣称已实测完整 HDFS/YARN/Hive 多节点部署。官方依据、逐页勘误和代码验证记录见 [Hadoop 官方资料核对](hadoop-fact-check.md)。

## 分类与阅读入口

| 分类 | 篇数 | 第一篇 |
| --- | ---: | --- |
| Hadoop | 4 | [Hadoop：把存储、计算与资源管理连起来](../src/content/posts/hadoop/intro.md) |
| HDFS | 10 | [HDFS：理解文件块、副本与节点分工](../src/content/posts/hdfs/architecture.md) |
| MapReduce | 9 | [MapReduce：把输入记录变成分组统计结果](../src/content/posts/mapreduce/model.md) |
| YARN | 5 | [YARN：追踪应用从提交到容器运行](../src/content/posts/yarn/architecture.md) |
| Hive | 17 | [Hive：从表结构理解离线数据查询](../src/content/posts/hive/basics.md) |
| ZooKeeper | 2 | [ZooKeeper：理解协调服务、节点与多数派](../src/content/posts/zookeeper/overview.md) |

## 旧页与新文章的对应关系

旧页路径相对于旧站 `/learn/Hadoop/`；下表同时保留主要来源之外的全部合并来源。HDFS 操作拆为 Shell 与 Java API，YARN 实操拆为资源配置与队列，Tool 案例归入 WordCount。两份 Hadoop 数据压缩正文去掉空白后一致，集中到一个公共教程。

| 新文章 | 系列顺序 | 对应旧页 |
| --- | --- | --- |
| [Hadoop：把存储、计算与资源管理连起来](../src/content/posts/hadoop/intro.md) | Hadoop 入门与集群搭建 · 1 | `Hadoop简介` |
| [Hadoop：准备 Java 与安装目录](../src/content/posts/hadoop/environment.md) | Hadoop 入门与集群搭建 · 2 | `Hadoop搭建` |
| [Hadoop：搭建三节点实验集群](../src/content/posts/hadoop/cluster.md) | Hadoop 入门与集群搭建 · 3 | `Hadoop完全分布式搭建` |
| [Hadoop：用脚本分发配置与启停服务](../src/content/posts/hadoop/scripts.md) | Hadoop 入门与集群搭建 · 4 | `Hadoop常用脚本` |
| [HDFS：理解文件块、副本与节点分工](../src/content/posts/hdfs/architecture.md) | HDFS 原理与文件操作 · 1 | `HDFS/HDFS概述` |
| [HDFS：在命令行上传、查询与整理文件](../src/content/posts/hdfs/commands.md) | HDFS 原理与文件操作 · 2 | `HDFS/HDFS操作` |
| [HDFS：用 Java 操作文件系统](../src/content/posts/hdfs/java-api.md) | HDFS 原理与文件操作 · 3 | `HDFS/HDFS操作` |
| [HDFS：沿着一次文件读写追踪数据](../src/content/posts/hdfs/read-write.md) | HDFS 原理与文件操作 · 4 | `HDFS/HDFS读写流程` |
| [HDFS：理解元数据检查点与数据节点心跳](../src/content/posts/hdfs/metadata.md) | HDFS 原理与文件操作 · 5 | `HDFS/NameNode和SecondaryNameNode`<br>`HDFS/DataNode` |
| [HDFS：配置内存、数据目录与回收站](../src/content/posts/hdfs/configuration.md) | HDFS 生产运维与优化 · 1 | `生产调优/HDFS 核心参数`<br>`生产调优/HDFS 多目录` |
| [HDFS：测量集群读写吞吐](../src/content/posts/hdfs/benchmark.md) | HDFS 生产运维与优化 · 2 | `生产调优/HDFS 集群测压` |
| [HDFS：增加节点、退役节点与均衡数据](../src/content/posts/hdfs/scaling.md) | HDFS 生产运维与优化 · 3 | `生产调优/HDFS 集群扩容及缩容` |
| [HDFS：检查安全模式并处理节点故障](../src/content/posts/hdfs/recovery.md) | HDFS 生产运维与优化 · 4 | `生产调优/HDFS 故障排除` |
| [HDFS：选择存储策略并处理小文件](../src/content/posts/hdfs/storage.md) | HDFS 生产运维与优化 · 5 | `生产调优/HDFS 存储优化`<br>`生产调优/HDFS 小文件优化` |
| [MapReduce：把输入记录变成分组统计结果](../src/content/posts/mapreduce/model.md) | MapReduce 编程与执行 · 1 | `MapReduce/MapReduce概述`<br>`MapReduce/MapReduce工作流程`<br>`MapReduce/MapReduce内核解析`<br>`MapReduce/MapReduce开发总结` |
| [MapReduce：编写并提交 WordCount](../src/content/posts/mapreduce/wordcount.md) | MapReduce 编程与执行 · 2 | `MapReduce/WordCount案例`<br>`Yarn/Yarn的Tool接口案例` |
| [MapReduce：用 Writable 传递自定义数据](../src/content/posts/mapreduce/serialization.md) | MapReduce 编程与执行 · 3 | `MapReduce/Hadoop序列化` |
| [MapReduce：理解输入切片与小文件合并](../src/content/posts/mapreduce/input.md) | MapReduce 编程与执行 · 4 | `MapReduce/InputFormat数据输入` |
| [MapReduce：配置分区、排序与 Combiner](../src/content/posts/mapreduce/shuffle.md) | MapReduce 编程与执行 · 5 | `MapReduce/Shuffle机制` |
| [MapReduce：用 OutputFormat 分流写出结果](../src/content/posts/mapreduce/output.md) | MapReduce 编程与执行 · 6 | `MapReduce/OutputFormat数据输出` |
| [MapReduce：连接两份数据并处理倾斜](../src/content/posts/mapreduce/joins.md) | MapReduce 数据处理 · 1 | `MapReduce/Join应用` |
| [MapReduce：清洗日志并统计无效记录](../src/content/posts/mapreduce/etl.md) | MapReduce 数据处理 · 2 | `MapReduce/MapReduce ETL用法` |
| [Hadoop：为输入、中间结果与输出选择压缩](../src/content/posts/mapreduce/compression.md) | MapReduce 数据处理 · 3 | `MapReduce/Hadoop数据压缩`<br>`Hive/压缩/Hadoop数据压缩` |
| [YARN：追踪应用从提交到容器运行](../src/content/posts/yarn/architecture.md) | YARN 资源管理与调度 · 1 | `Yarn/Yarn概述` |
| [YARN：查询应用、容器与聚合日志](../src/content/posts/yarn/commands.md) | YARN 资源管理与调度 · 2 | `Yarn/Yarn常用命令` |
| [YARN：比较队列调度与资源公平](../src/content/posts/yarn/schedulers.md) | YARN 资源管理与调度 · 3 | `Yarn/Yarn调度器和调度算法` |
| [YARN：计算节点与任务的资源配置](../src/content/posts/yarn/resources.md) | YARN 资源管理与调度 · 4 | `Yarn/Yarn案例实操` |
| [YARN：配置多队列并提交任务](../src/content/posts/yarn/queues.md) | YARN 资源管理与调度 · 5 | `Yarn/Yarn案例实操` |
| [Hive：从表结构理解离线数据查询](../src/content/posts/hive/basics.md) | Hive 入门与数据管理 · 1 | `Hive/Hive概述`<br>`Hive/Hive数据类型` |
| [Hive：配置元数据库并使用 Beeline 查询](../src/content/posts/hive/setup.md) | Hive 入门与数据管理 · 2 | `Hive/Hive安装`<br>`Hive/Hive常用交互命令` |
| [Hive：创建数据库、管理表与外部表](../src/content/posts/hive/tables.md) | Hive 入门与数据管理 · 3 | `Hive/DDL/库`<br>`Hive/DDL/表` |
| [Hive：导入、写入与导出表数据](../src/content/posts/hive/data-transfer.md) | Hive 入门与数据管理 · 4 | `Hive/DML/数据导入`<br>`Hive/DML/数据导出` |
| [Hive：管理静态分区与动态分区](../src/content/posts/hive/partitions.md) | Hive 入门与数据管理 · 5 | `Hive/DML/分区表` |
| [Hive：理解分桶、写入与抽样查询](../src/content/posts/hive/buckets.md) | Hive 入门与数据管理 · 6 | `Hive/DML/分桶表` |
| [Hive：选择列、筛选行与限制结果](../src/content/posts/hive/queries.md) | Hive 查询与分析 · 1 | `Hive/DQL/select`<br>`Hive/DQL/from`<br>`Hive/DQL/where`<br>`Hive/DQL/limit` |
| [Hive：分组统计并筛选汇总结果](../src/content/posts/hive/aggregation.md) | Hive 查询与分析 · 2 | `Hive/DQL/分组`<br>`Hive/DQL/函数/聚合函数` |
| [Hive：区分全局排序、局部排序与分发](../src/content/posts/hive/sorting.md) | Hive 查询与分析 · 3 | `Hive/DQL/排序` |
| [Hive：连接多张表并比较查询结果集](../src/content/posts/hive/joins.md) | Hive 查询与分析 · 4 | `Hive/DQL/联合查询/join连接类型`<br>`Hive/DQL/联合查询/union`<br>`Hive/DQL/联合查询/union all`<br>`Hive/DQL/联合查询/intersect`<br>`Hive/DQL/联合查询/minus` |
| [Hive：清理字符串并提取结构化字段](../src/content/posts/hive/strings.md) | Hive 函数与窗口分析 · 1 | `Hive/DQL/函数/查询函数用法`<br>`Hive/DQL/函数/字符串函数` |
| [Hive：计算数值并处理条件与空值](../src/content/posts/hive/numbers-conditions.md) | Hive 函数与窗口分析 · 2 | `Hive/DQL/函数/数值计算`<br>`Hive/DQL/函数/条件运算` |
| [Hive：转换日期时间并计算时间区间](../src/content/posts/hive/dates.md) | Hive 函数与窗口分析 · 3 | `Hive/DQL/函数/日期函数` |
| [Hive：保留明细并计算排名与累计值](../src/content/posts/hive/windows.md) | Hive 函数与窗口分析 · 4 | `Hive/DQL/函数/开窗函数` |
| [Hive：展开数组并关联原始记录](../src/content/posts/hive/explode.md) | Hive 函数与窗口分析 · 5 | `Hive/DQL/函数/炸裂函数` |
| [Hive：用执行计划定位扫描与连接开销](../src/content/posts/hive/optimization.md) | Hive 查询优化与存储 · 1 | `Hive/优化/执行计划（Explain）`<br>`Hive/优化/Fetch抓取`<br>`Hive/优化/本地模式`<br>`Hive/优化/表的优化`<br>`Hive/优化/合理设置Map及Reduce数`<br>`Hive/优化/并行执行`<br>`Hive/优化/严格模式` |
| [Hive：选择 TextFile、ORC、Parquet 与压缩](../src/content/posts/hive/storage.md) | Hive 查询优化与存储 · 2 | `Hive/压缩/文件存储格式`<br>`Hive/压缩/开启MR压缩` |
| [ZooKeeper：理解协调服务、节点与多数派](../src/content/posts/zookeeper/overview.md) | ZooKeeper 原理与部署 · 1 | `Zookeeper/Zookeeper概述` |
| [ZooKeeper：部署三节点集群并检查状态](../src/content/posts/zookeeper/setup.md) | ZooKeeper 原理与部署 · 2 | `Zookeeper/Zookeeper安装` |

## 图像与可运行示例

已迁移 71 张去重后的原技术图片，包括 img、图片附件和内嵌 data URI；重复流程图共享其对应文件。全部在正文相关步骤附近引用。每篇另配独立 3:2 封面，共 47 张，保存在各分类 images 目录。均使用内置 image_gen，并在每次生成时同时传入 cover-art 的两张参考图。

[封面提示词与输出清单](hadoop-migration/cover-prompts.json)、[来源和图片映射清单](hadoop-migration/source-map.json)随仓库保存。三张 cover-review 缩略图、来源 ZIP、解压快照、工具和验证中间产物保存在本地 outputs/hadoop-migration，均非站点正文。

Java 完整工程放在 [public/examples/hadoop](../public/examples/hadoop/pom.xml)，包含 8 个与正文一致的 Java 类。验证工程使用复制件与哈希清单，未修改公共示例；Maven 编译与九组 1281 项断言通过。SQL 采用 Hive 3.1.2 的 ParseDriver 离线解析，并对常量表达式使用真实 UDF 求值，具体统计见官方资料核对文档。

## 交付检查

pnpm check、pnpm type-check、pnpm build 及渲染链接检查的最终结果记录在 outputs/hadoop-migration。构建环境缺少 npx 命令时，使用仅限本次进程 PATH 的本地 shim 转给 pnpm exec，不改变项目构建脚本。Pagefind 写入需要允许当前项目内的构建进程操作。

本次新增 LQIP 为 118 项：47 张封面加 71 张原技术图。原有条目逐项保持一致；生成的 src/constants/lqips.json 属于本批必要变更。页面预览和截图记录在 outputs/hadoop-migration/screenshots。

最终结果：`pnpm check` 为 0 errors / 0 warnings / 0 hints，`pnpm type-check` 通过，`pnpm build` 通过并生成 Pagefind 索引。渲染检查覆盖全部 47 篇、11 个系列的连续顺序与前后导航、97 处内部链接和图片、47 个独立封面、71 张技术图以及原有 LQIP 条目。`git diff --check` 通过。

浏览器从分类进入 Hadoop 第一篇，并从首页翻到第二页进入 HDFS 读写文章；实看系列目录、封面、表格和技术图，再抽查 WordCount 的长代码块与文末许可显示。桌面默认宽度没有整页水平溢出，长表格与代码在各自容器内滚动。截图为 `hadoop-intro.jpg`、`hadoop-table.jpg`、`hdfs-write-diagram.jpg`、`wordcount-code.jpg`。本地预览入口是 `http://127.0.0.1:4336/lueurs-sous-la-pluie/posts/hadoop/intro/`。
