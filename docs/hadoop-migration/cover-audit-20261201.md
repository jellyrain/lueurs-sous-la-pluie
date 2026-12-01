# Hadoop 封面逐张复核（2026-12-01）

范围为提交 `1768b14d` 新增的 47 张封面；不含正文中的 71 张技术示意图。按原始尺寸逐张查看，核对人物数量、肩肘腕连接、可见手部数量、手指与握持姿势、物体遮挡，以及脸部和画面完整性。

首轮发现并修复 4 张封面的额外手部。用户随后指出 HDFS 扩缩容与 Hive 数值计算封面的手臂连接问题，本次已追加修复：前者两臂曾在身体同侧形成 U 形分叉，后者贴便笺的手臂缺少可追踪的上臂与肘部。追加两张的初版修图未通过用户视觉复核：HDFS 还存在左侧指卡臂的关节问题及扶箱手的抓握问题，Hive 仍存在上臂过短和肘部不清。最终分别改为两人近身持物、露出上臂并将肘部支在桌面，逐条检查肩肘腕和手指抓握后采用。至此共修复 6 张；其余 41 张在原轮复核时未见明显结构异常。下表原先将这两张写为正常的结论已更正。修复使用内置 `image_gen`，每次同时提供两张仓库参考图和待修原图。每张修复图均再次放大复核，保持 1536 × 1024、WebP 格式，并刷新对应 LQIP。实际修图指令保存在 [cover-prompts.json](cover-prompts.json) 各条目的 `repairs` 字段。

| 序号 | 文章 | 结果 | 复核记录 |
| --- | --- | --- | --- |
| 1 | [Hadoop：把存储、计算与资源管理连起来](../../src/content/posts/hadoop/intro.md) | 未见明显异常 | 放大检查手臂归属、手指数与抓握，未见明确异常。 |
| 2 | [Hadoop：准备 Java 与安装目录](../../src/content/posts/hadoop/environment.md) | 未见明显异常 | 放大检查手臂归属、手指数与抓握，未见明确异常。 |
| 3 | [Hadoop：搭建三节点实验集群](../../src/content/posts/hadoop/cluster.md) | 未见明显异常 | 可见手掌与袖口连贯；遮挡下的肢体数量合理。 |
| 4 | [Hadoop：用脚本分发配置与启停服务](../../src/content/posts/hadoop/scripts.md) | 未见明显异常 | 可见手掌与袖口连贯；遮挡下的肢体数量合理。 |
| 5 | [HDFS：理解文件块、副本与节点分工](../../src/content/posts/hdfs/architecture.md) | 未见明显异常 | 左侧一手指向盒子、另一手被遮挡；右侧双手抓画卷，连接正常。 |
| 6 | [HDFS：在命令行上传、查询与整理文件](../../src/content/posts/hdfs/commands.md) | 已修复 | 右侧人物同时持索引卡、翻抽屉内卡片并扶抽屉上沿，出现第三只手。 右侧人物一手持索引卡，一手翻查抽屉，移除抽屉上沿多余手臂。 |
| 7 | [HDFS：用 Java 操作文件系统](../../src/content/posts/hdfs/java-api.md) | 已修复 | 左侧人物有三只手：两手拿文件袋，第三只手指账本。 左侧人物只保留双手递文件袋，移除指向账本的额外手臂。 |
| 8 | [HDFS：沿着一次文件读写追踪数据](../../src/content/posts/hdfs/read-write.md) | 未见明显异常 | 双臂归属和持物、书写动作正常，未见多余手掌。 |
| 9 | [HDFS：理解元数据检查点与数据节点心跳](../../src/content/posts/hdfs/metadata.md) | 未见明显异常 | 双臂归属和持物、书写动作正常，未见多余手掌。 |
| 10 | [HDFS：配置内存、数据目录与回收站](../../src/content/posts/hdfs/configuration.md) | 未见明显异常 | 测量、计时和持物手臂连接正常，未见明确畸形。 |
| 11 | [HDFS：测量集群读写吞吐](../../src/content/posts/hdfs/benchmark.md) | 未见明显异常 | 测量、计时和持物手臂连接正常，未见明确畸形。 |
| 12 | [HDFS：增加节点、退役节点与均衡数据](../../src/content/posts/hdfs/scaling.md) | 已修复 | 左侧改为双手近身托文件盒，右侧改为双手拿索引卡；取消原指卡、握车把和抬臂扶箱动作，分别核对四条肩肘腕链、手指与持物遮挡。 |
| 13 | [HDFS：检查安全模式并处理节点故障](../../src/content/posts/hdfs/recovery.md) | 未见明显异常 | 两位人物各两条手臂，抓握和遮挡关系合理。 |
| 14 | [HDFS：选择存储策略并处理小文件](../../src/content/posts/hdfs/storage.md) | 未见明显异常 | 双手动作与袖口归属一致，未见额外肢体或明显指部错误。 |
| 15 | [MapReduce：把输入记录变成分组统计结果](../../src/content/posts/mapreduce/model.md) | 未见明显异常 | 双手动作与袖口归属一致，未见额外肢体或明显指部错误。 |
| 16 | [MapReduce：编写并提交 WordCount](../../src/content/posts/mapreduce/wordcount.md) | 未见明显异常 | 人物各有双手，抓取卡片与珠子的手指结构合理。 |
| 17 | [MapReduce：用 Writable 传递自定义数据](../../src/content/posts/mapreduce/serialization.md) | 未见明显异常 | 人物各有双手，抓取卡片与珠子的手指结构合理。 |
| 18 | [MapReduce：理解输入切片与小文件合并](../../src/content/posts/mapreduce/input.md) | 未见明显异常 | 手部数量与手臂连接正常，握剪刀、卡片和指示动作可辨认。 |
| 19 | [MapReduce：配置分区、排序与 Combiner](../../src/content/posts/mapreduce/shuffle.md) | 未见明显异常 | 手部数量与手臂连接正常，握剪刀、卡片和指示动作可辨认。 |
| 20 | [MapReduce：用 OutputFormat 分流写出结果](../../src/content/posts/mapreduce/output.md) | 未见明显异常 | 人物各有双手，手臂连接和持物、指示动作正常。 |
| 21 | [MapReduce：连接两份数据并处理倾斜](../../src/content/posts/mapreduce/joins.md) | 未见明显异常 | 人物各有双手，手臂连接和持物、指示动作正常。 |
| 22 | [MapReduce：清洗日志并统计无效记录](../../src/content/posts/mapreduce/etl.md) | 未见明显异常 | 无多余肢体，手部与画纸、笔及收纳包的接触合理。 |
| 23 | [Hadoop：为输入、中间结果与输出选择压缩](../../src/content/posts/mapreduce/compression.md) | 未见明显异常 | 无多余肢体，手部与画纸、笔及收纳包的接触合理。 |
| 24 | [YARN：追踪应用从提交到容器运行](../../src/content/posts/yarn/architecture.md) | 未见明显异常 | 前景人物双臂完整，手指与持物动作正常，背景人物无明显额外肢体。 |
| 25 | [YARN：查询应用、容器与聚合日志](../../src/content/posts/yarn/commands.md) | 未见明显异常 | 前景人物双臂完整，手指与持物动作正常，背景人物无明显额外肢体。 |
| 26 | [YARN：比较队列调度与资源公平](../../src/content/posts/yarn/schedulers.md) | 未见明显异常 | 逐个人物核对可见手部，遮挡关系合理，未见多手或手臂分叉。 |
| 27 | [YARN：计算节点与任务的资源配置](../../src/content/posts/yarn/resources.md) | 未见明显异常 | 逐个人物核对可见手部，遮挡关系合理，未见多手或手臂分叉。 |
| 28 | [YARN：配置多队列并提交任务](../../src/content/posts/yarn/queues.md) | 未见明显异常 | 两人各有双手，取放卡片及纸张的手指和遮挡无明显异常。 |
| 29 | [Hive：从表结构理解离线数据查询](../../src/content/posts/hive/basics.md) | 未见明显异常 | 两人各有双手，取放卡片及纸张的手指和遮挡无明显异常。 |
| 30 | [Hive：配置元数据库并使用 Beeline 查询](../../src/content/posts/hive/setup.md) | 未见明显异常 | 手部数量、手臂来源和握持姿势正常，未见明显肢体错误。 |
| 31 | [Hive：创建数据库、管理表与外部表](../../src/content/posts/hive/tables.md) | 未见明显异常 | 手部数量、手臂来源和握持姿势正常，未见明显肢体错误。 |
| 32 | [Hive：导入、写入与导出表数据](../../src/content/posts/hive/data-transfer.md) | 未见明显异常 | 四只手的来源与手指合理，物体遮挡无明显穿插错误。 |
| 33 | [Hive：管理静态分区与动态分区](../../src/content/posts/hive/partitions.md) | 未见明显异常 | 四只手的来源与手指合理，物体遮挡无明显穿插错误。 |
| 34 | [Hive：理解分桶、写入与抽样查询](../../src/content/posts/hive/buckets.md) | 未见明显异常 | 人物各有双手，卡片抓握、托腮和指向动作合理。 |
| 35 | [Hive：选择列、筛选行与限制结果](../../src/content/posts/hive/queries.md) | 未见明显异常 | 人物各有双手，卡片抓握、托腮和指向动作合理。 |
| 36 | [Hive：分组统计并筛选汇总结果](../../src/content/posts/hive/aggregation.md) | 未见明显异常 | 两人各有双手，执笔、指示、托腮与扶书的动作正常。 |
| 37 | [Hive：区分全局排序、局部排序与分发](../../src/content/posts/hive/sorting.md) | 已修复 | 右侧人物已用两只手拿卡片和指向托盘，右下角又出现一只整理照片的手及袖口。 移除右下角多余手臂与袖口，补全桌面、相片及必要背景，保留人物原有双手。 |
| 38 | [Hive：连接多张表并比较查询结果集](../../src/content/posts/hive/joins.md) | 未见明显异常 | 人物手部数量及手臂连接正常，纸张、相册和剪刀握持可辨认。 |
| 39 | [Hive：清理字符串并提取结构化字段](../../src/content/posts/hive/strings.md) | 未见明显异常 | 人物手部数量及手臂连接正常，纸张、相册和剪刀握持可辨认。 |
| 40 | [Hive：计算数值并处理条件与空值](../../src/content/posts/hive/numbers-conditions.md) | 已修复 | 移开披肩并调整坐姿，露出完整上臂、支在桌面的肘与斜伸压便笺的前臂；复核手臂比例、腕部和各手的指节连接。 |
| 41 | [Hive：转换日期时间并计算时间区间](../../src/content/posts/hive/dates.md) | 未见明显异常 | 手部数量、腕部连接和拿取物品动作正常，其他手臂遮挡自然。 |
| 42 | [Hive：保留明细并计算排名与累计值](../../src/content/posts/hive/windows.md) | 未见明显异常 | 人物手部数量与连接正常，透明框、袋子和笔的接触无明显异常。 |
| 43 | [Hive：展开数组并关联原始记录](../../src/content/posts/hive/explode.md) | 未见明显异常 | 人物手部数量与连接正常，透明框、袋子和笔的接触无明显异常。 |
| 44 | [Hive：用执行计划定位扫描与连接开销](../../src/content/posts/hive/optimization.md) | 未见明显异常 | 双手数量、手指与托盘、书籍、卡片的握持关系正常。 |
| 45 | [Hive：选择 TextFile、ORC、Parquet 与压缩](../../src/content/posts/hive/storage.md) | 未见明显异常 | 双手数量、手指与托盘、书籍、卡片的握持关系正常。 |
| 46 | [ZooKeeper：理解协调服务、节点与多数派](../../src/content/posts/zookeeper/overview.md) | 未见明显异常 | 四个人物可见手部各能对应，扶板、托腮、拿笔和挂牌动作正常。 |
| 47 | [ZooKeeper：部署三节点集群并检查状态](../../src/content/posts/zookeeper/setup.md) | 已修复 | 右侧人物同时托腮、拿雪花牌、指向模型，出现三只手。 保留托腮和拿雪花牌的双手，移除右下方指向模型的多余手臂及袖口，补全模型和桌面。 |

验证通过：`pnpm check`（263 个文件，0 错误、0 警告）、`pnpm type-check`、`pnpm build`。额外核对了四张修复图的尺寸、四条 LQIP、构建页面的封面引用，并在本地生产预览中检查四个页面的截图。47 篇文章的封面及 97 处站内链接、图片引用复查通过。

追加两图的最终姿势版本已替换 WebP 并刷新各自 LQIP。`pnpm check`（263 个文件，0 错误、0 警告、0 提示）、`pnpm type-check` 与最终 `pnpm build` 均通过；构建生成 128 页，Pagefind 索引 98 页。相对本轮修图前的基线，仅两张 WebP、两条 LQIP 以及本记录和修图指令清单有变化；Linux/Shell 的 30 条 LQIP 与其余条目保持原值。浏览器已分别打开两篇文章并放大封面，确认加载最终的新图文件；截图为本地 `outputs/hdfs-hive-cover-repair/screenshots/hdfs-scaling.jpg` 与 `hive-numbers-conditions.jpg`，技术核查结果为同目录上一层的 `verification.json`。初版技术检查通过不作为初版视觉验收通过的依据。
