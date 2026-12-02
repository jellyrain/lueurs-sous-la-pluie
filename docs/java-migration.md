# Java 与 Maven 迁移记录

更新日期：2026-12-02。**状态：56 篇本地迁移、示例、56 张封面、生产构建与浏览器交付验收均已完成。** 本文件是内部交接记录，不能将其中的迁移过程说明放进读者文章。

## 本轮要求与实际范围

用户明确要求 Java 8 至 Java 24 **每版各写一篇**，标题依次为 `Java 8 新特性` 至 `Java 24 新特性`，共 17 篇。此前按主题合讲、不逐版展开的选题建议已被这条明确要求替换。逐版文章应说明当年的正式能力、预览轮次与升级边界，不能把后续定稿状态倒填进旧版。

本批共 56 篇，分为四个阅读系列：

| 系列 | 文章数 | 对旧页有覆盖的文章 | 独立补写 |
| --- | ---: | ---: | ---: |
| Java 语言基础 | 18 | 18 | 0 |
| Java 标准库与并发 | 15 | 15 | 0 |
| Java 版本新特性 | 17 | 1（Java 8） | 16（Java 9–24） |
| Maven 项目构建 | 6 | 5 | 1（Maven 4 候选版） |
| 合计 | **56** | **39** | **17** |

分类为 Java 50 篇、Maven 6 篇。37 个旧页经合并和拆分映射到 39 篇文章；其余 17 篇是独立补写，不参与旧页覆盖计数。已有来源的文章也包含 Path/Files、虚拟线程、完整网络两端、当前构建方式等必要补充，不能把“有旧来源”误解为逐字照录。

当前 `src/content/posts` 实际为 163 篇可发布文章，包含本批 56 篇和既有的管理专题等内容。此数来自实际目录与 frontmatter 审计，不沿用早期交接中的 97 篇计数；[总交接](learn-migration.md)已同步本批状态与实际文章总数。

## 固定来源与映射

旧站来源固定为 [jellyrain/learn 的 gh-pages 提交 `254f4d7a7849bcfd8001771e8bb89d899a74f238`](https://github.com/jellyrain/learn/tree/254f4d7a7849bcfd8001771e8bb89d899a74f238/Java)。本地快照为 `outputs/hadoop-migration/snapshot/learn-254f4d7a7849bcfd8001771e8bb89d899a74f238`，读取正文限定 `.theme-doc-markdown`。

同一快照的 HTML、sitemap、侧栏和前后导航均为 37 页。来源匹配先解码 URL，再统一末尾斜杠；保留 `Java8新特性`、`String类`、全角括号与省略号等原路由拼写。每篇 `sourceLink` 只保留主要来源，完整合并/拆分关系见 [source-map.json](java-migration/source-map.json)，不能仅统计 `sourceLink` 的唯一值判断是否漏页。

映射文件记录全部 37 个旧路由、56 篇文章、四系列顺序、`covers-old` / `new` 状态、示例入口和原图保存关系。`new` 共 17 篇，不计作新增旧页。初查页面体量、代码块和附件形态保留在[旧站来源清单](java-source-inventory.md)；官方版本事实保留在[Java 8–24 资料核对](java-jdk8-24-fact-check.md)。

## 文章和运行环境约定

本批 `published` 统一为 2026-12-02，逐篇设置 `category`、`series`、连续的 `seriesOrder` 与 `showLicense: false`。基础与标准库文章采用任务式中文标题；Java 版本专篇使用用户指定的精确标题。源目录分别为 `java-basics`、`java-library`、`java-features`、`maven`，页面路由由 frontmatter `slug` 自动发现。

主线固定为 **JDK 24 正式能力**，实际验证工具为官方 OpenJDK 24.0.2。各篇标出完整示例所需的最低语言/API 版本，验证通过 `javac --release N` 约束目标；生成的 class 在 JDK 24 上运行。该结果不等于已经安装并实测 Java 8–23 的每一个运行时，也不代表所有操作系统、发行版、GC、IDE 与第三方生态的兼容矩阵。

预览、孵化与实验功能分别说明。Java 24 预览示例使用同版编译器和 `--enable-preview --release 24`，运行时同样启用预览；不是把旧版预览 class 交给 JDK 24 运行。Java 24 的 Gatherers、Class-File API 已正式，Scoped Values 与结构化并发仍为第四次预览。

Maven 主线固定 **3.10.2 稳定版**，Maven 4 专篇固定 **4.0.0-rc-7 候选版**。运行 Maven 的 JDK、编译工具链、目标 release 与插件版本分别说明；候选版不写成稳定版。版本事实及官方来源见 [Maven 资料核对](java-maven-fact-check.md)，实际构建组合另见下方验证记录。

读者文章包含具体问题、完整源码、运行命令、预期结果、适用边界和常见错误。示例保存在 `public/examples/java/{basics,library,features}/` 与 `public/examples/maven/`。部署 base 为 `/lueurs-sous-la-pluie/`，正文的 49 个下载链接已加此前缀；manifest 中的 `public/examples/...` 仍是本地文件路径。

## 原技术图片

原正文共 11 张技术图，9 张仓库文件、2 张 HTML 内嵌 PNG，SHA-256 去重后仍为 11 张。图片附件、其他文件附件和嵌入媒体均为 0。11 张图已提取到 `src/content/posts/java-library/images/`，在相关步骤旁引用并有解释图注。

| 序号 | 旧页 | 保留文件 | 展示文件 | 引用文章 |
| ---: | --- | --- | --- | --- |
| 1 | 基础/多线程 | [thread-lifecycle.png](../src/content/posts/java-library/images/thread-lifecycle.png) | 同原件 | [threads-and-tasks](../src/content/posts/java-library/threads-and-tasks.md) |
| 2 | 基础/多线程 | [thread-states.png](../src/content/posts/java-library/images/thread-states.png) | 同原件 | [synchronization-and-coordination](../src/content/posts/java-library/synchronization-and-coordination.md) |
| 3 | 基础/集合 | [array-values.png](../src/content/posts/java-library/images/array-values.png) | 同原件 | [collections](../src/content/posts/java-library/collections.md) |
| 4 | 基础/集合 | [array-references.png](../src/content/posts/java-library/images/array-references.png) | 同原件 | [collections](../src/content/posts/java-library/collections.md) |
| 5 | 基础/集合 | [linked-nodes.png](../src/content/posts/java-library/images/linked-nodes.png) | 同原件 | [collections](../src/content/posts/java-library/collections.md) |
| 6 | 基础/集合 | [binary-tree.png](../src/content/posts/java-library/images/binary-tree.png) | 同原件 | [collections](../src/content/posts/java-library/collections.md) |
| 7 | 基础/集合 | [iterator.bmp](../src/content/posts/java-library/images/iterator.bmp) | [iterator.png](../src/content/posts/java-library/images/iterator.png) | [lists-and-iteration](../src/content/posts/java-library/lists-and-iteration.md) |
| 8 | 基础/集合 | [double-linked-list.png](../src/content/posts/java-library/images/double-linked-list.png) | 同原件 | [lists-and-iteration](../src/content/posts/java-library/lists-and-iteration.md) |
| 9 | 基础/文件与IO | [charset.jpg](../src/content/posts/java-library/images/charset.jpg) | 同原件 | [encoding-and-resources](../src/content/posts/java-library/encoding-and-resources.md) |
| 10 | 基础/网络编程 | [tcp-model.png](../src/content/posts/java-library/images/tcp-model.png) | 同原件 | [tcp](../src/content/posts/java-library/tcp.md) |
| 11 | 基础/反射 | [class-lifecycle.png](../src/content/posts/java-library/images/class-lifecycle.png) | 同原件 | [class-loading](../src/content/posts/java-library/class-loading.md) |

完整原始来源与 SHA-256 见 [source-map.json 的 technicalImages](java-migration/source-map.json)和 [library-manifest.json](../outputs/java-migration/library-manifest.json)。原 `iterator.bmp` 的字节完整保留；因图像处理服务不支持 BMP，另存无损 `iterator.png` 用于正文展示，映射中分别记录 `preservedFile` 和 `displayFile`。两张内嵌图从 data URL 解码后保留摘要，没有只复制 assets 文件而漏掉它们。

线程图中概念化的“运行”与正式 `Thread.State` 六态已区分，旧控制 API 只作历史图示解读；字符集图、类加载阶段图等也有当前行为边界说明。

## 独立封面与逐张审核

56 篇各配一张独立原创 3:2 横向封面，使用[封面指南](cover-art/README.md)规定的两张参考图。场景来自各篇可见的日常动作，覆盖数据关系、交接、排序、状态等概念，不统一套用电脑或代码屏幕。

每篇生成请求的 prompt、参考图、原始输出与文章身份记录在 `outputs/java-migration/covers/*.json`，例如[集合篇生成记录](../outputs/java-migration/covers/collections.json)。[安装清单](../outputs/java-migration/covers-installed.json)记录源图和 WebP 摘要、尺寸、目标路径、缺图和重复检查；[逐张审核记录](../outputs/java-migration/cover-review.json)记录具体场景与人物肢体等检查结论。

当前 56 张封面全部为 1536×1024 WebP，SHA-256 各不相同。初次“全部通过”的人物结构审核漏掉了五张手部问题，对应结论已撤回；递票图与 Java 9 的第一轮修复也被用户指出仍有问题，已再次改变姿势。五张最终成品的完整 prompt、哈希、原尺寸与局部复核结果见[修复记录](java-migration/cover-repair-20261202.json)，其余逐张结论见[封面审核](java-migration/cover-review.json)。生成方式为内置 imagegen，每次编辑均提供指南中的两张参考图。[当前五张缩略图](../outputs/java-cover-repair-20261202/thumbnail-review.jpg)已与横版参考并排比较；早期 56 张总览保留为历史产物，修复后的图片以各文章当前文件为准。

## 示例、内容与站点验证

| 检查 | 当前记录与边界 |
| --- | --- |
| 基础 18 篇 | [foundations-validation.json](../outputs/java-migration/foundations-validation.json)：按最低 release 和 24 编译，JDK 24 运行；源码与正文输出核对。 |
| 标准库 15 篇 | [library-verification.json](../outputs/java-migration/library-verification.json)：15 组编译、运行、预期输出匹配；[library-audit.mjs](../outputs/java-migration/library-audit.mjs)检查正文源码、显示输出和 11 图摘要/引用。 |
| 版本 17 篇 | [features-validation.json](../outputs/java-migration/features-validation.json)与[features-crosscheck.json](../outputs/java-migration/features-crosscheck.json)：正式主例和 Java 24 指定预览例分开验证，逐篇检查版本边界。 |
| Maven 稳定版 | [maven-validation.json](../outputs/java-migration/maven-validation.json)：构建、测试、依赖树、运行结果及日志；下载失败的处理与重试保留在 validationNote 中。 |
| Maven 候选版 | [maven4-validation.json](../outputs/java-migration/maven4-validation.json)：原 POM 兼容构建和 POM 4.1.0 最小项目；不推广为全部插件兼容。 |
| Wrapper / Toolchains | [maven-tools-validation.json](../outputs/java-migration/maven-tools-validation.json)：Wrapper 生成与版本、隔离缓存、编译器选择 JDK 24 的记录。 |
| 独立交叉审阅 | [content-cross-review.json](../outputs/java-migration/content-cross-review.json)：基础与 Maven 的事实、旧要点、外链、XML；定向修正泛型 instanceof 现代限制、字符串遗漏操作、匿名类说明和指南现址。泛型补例用 JDK 24 `--release 16` 编译运行，未留测试源码。 |
| 源内容审计 | [audit-content.json](../outputs/java-migration/audit-content.json)：56 篇元数据、全站 slug、四系列顺序、37 旧路由、11 原图、下载与样例路径；最终严格模式通过，缺封面、重复封面与错误均为 0。 |
| Astro 诊断 | [check.log](../outputs/java-migration/check.log)：`pnpm check` 已通过，263 files，0 errors / 0 warnings / 0 hints；启动时空 projects/dynamic 集合提示单独保留。 |
| TypeScript | [type-check.log](../outputs/java-migration/type-check.log)：`pnpm type-check` 已通过。 |
| 生产构建与渲染审计 | **通过**。[build.log](../outputs/java-migration/build.log)：201 个 HTML 页面，Pagefind 索引 164 页；[render-audit.json](../outputs/java-migration/render-audit.json)：56 篇与封面、11 技术图、365 个正文本地链接（含 49 下载）、874 条系列目录行、56 对前后篇、文末许可隐藏、分类 Java 50 / Maven 6、首页 17 页分页与四系列入口均通过。 |
| 浏览器与截图 | **通过**。[browser-audit.json](../outputs/java-migration/browser-audit.json)：Chrome 158 桌面 1440px / 手机 390px，共 10/10 场景，58 张截图，运行时错误和 HTTP 错误均为 0。实际从分类和分页进入 Java 8 / Java 24、Maven 入门 / 候选版与迭代器原图文章；代码和宽表在自己的容器滚动，无整页横向溢出。 |

TCP 与 UDP 示例在一个进程中建立本机回环两端，系统分配临时端口，验证成功后关闭套接字和线程；受限环境阻止套接字时，已在授权环境完成真实收发。该验证不包含公网、局域网多播和不同系统的网络策略。文件示例使用临时目录并清理；并发与时间例子的可观察结果不依赖任意调度顺序或当天日期。

最终严格内容验收命令 `node outputs/java-migration/audit-content.mjs --strict` 已通过。封面、生产构建、构建产物与浏览器结果均已齐全，本文件与 `docs/learn-migration.md` 已同步完成状态；后续继续维护时仍须按实际改动核对相关结果。

## 56 篇阅读顺序

以下顺序直接来自 [source-map.json](java-migration/source-map.json)。`new` 表示无旧页来源的独立补写，不能计作覆盖旧页。

### Java 语言基础（18 篇）

| 顺序 | 文章 | slug | 来源性质 |
| ---: | --- | --- | --- |
| 1 | [Java：编译并运行第一份程序](../src/content/posts/java-basics/getting-started.md) | `java/getting-started` | 有旧来源 |
| 2 | [Java：为一张订单选择数据类型](../src/content/posts/java-basics/variables-and-types.md) | `java/variables-and-types` | 有旧来源 |
| 3 | [Java：用判断和循环计算订单](../src/content/posts/java-basics/operators-and-control-flow.md) | `java/operators-and-control-flow` | 有旧来源 |
| 4 | [Java：用数组整理一周的记录](../src/content/posts/java-basics/arrays.md) | `java/arrays` | 有旧来源 |
| 5 | [Java：把数据和操作放进类](../src/content/posts/java-basics/classes-and-methods.md) | `java/classes-and-methods` | 有旧来源 |
| 6 | [Java：让对象从创建起就保持有效](../src/content/posts/java-basics/constructors-and-encapsulation.md) | `java/constructors-and-encapsulation` | 有旧来源 |
| 7 | [Java：让不同对象响应同一种操作](../src/content/posts/java-basics/inheritance-and-polymorphism.md) | `java/inheritance-and-polymorphism` | 有旧来源 |
| 8 | [Java：用抽象类和接口约定行为](../src/content/posts/java-basics/abstract-classes-and-interfaces.md) | `java/abstract-classes-and-interfaces` | 有旧来源 |
| 9 | [Java：分清共享状态和初始化顺序](../src/content/posts/java-basics/static-and-initialization.md) | `java/static-and-initialization` | 有旧来源 |
| 10 | [Java：为局部任务组织嵌套类](../src/content/posts/java-basics/nested-classes.md) | `java/nested-classes` | 有旧来源 |
| 11 | [Java：用枚举表达状态并标注代码](../src/content/posts/java-basics/enums-and-annotations.md) | `java/enums-and-annotations` | 有旧来源 |
| 12 | [Java：处理装箱、解析与空值](../src/content/posts/java-basics/wrappers.md) | `java/wrappers` | 有旧来源 |
| 13 | [Java：清理、比较并拼接文本](../src/content/posts/java-basics/strings.md) | `java/strings` | 有旧来源 |
| 14 | [Java：精确计算金额并生成随机值](../src/content/posts/java-basics/numbers-and-random.md) | `java/numbers-and-random` | 有旧来源 |
| 15 | [Java：安排带时区的日期和时间](../src/content/posts/java-basics/date-time.md) | `java/date-time` | 有旧来源 |
| 16 | [Java：在失败处恢复并保留诊断信息](../src/content/posts/java-basics/exceptions.md) | `java/exceptions` | 有旧来源 |
| 17 | [Java：为失败设计清楚的方法契约](../src/content/posts/java-basics/exception-design.md) | `java/exception-design` | 有旧来源 |
| 18 | [Java：用类型参数连接输入与输出](../src/content/posts/java-basics/generics.md) | `java/generics` | 有旧来源 |

### Java 标准库与并发（15 篇）

| 顺序 | 文章 | slug | 来源性质 |
| ---: | --- | --- | --- |
| 1 | [Java：按数据关系选择容器](../src/content/posts/java-library/collections.md) | `java/collections` | 有旧来源 |
| 2 | [Java：整理清单并安全遍历](../src/content/posts/java-library/lists-and-iteration.md) | `java/lists-and-iteration` | 有旧来源 |
| 3 | [Java：去除重复并排好顺序](../src/content/posts/java-library/sets-and-ordering.md) | `java/sets-and-ordering` | 有旧来源 |
| 4 | [Java：按键查找并统计数据](../src/content/posts/java-library/maps-and-equality.md) | `java/maps-and-equality` | 有旧来源 |
| 5 | [Java：定位文件并整理目录](../src/content/posts/java-library/files-and-paths.md) | `java/files-and-paths` | 有旧来源 |
| 6 | [Java：复制文件并读写文本](../src/content/posts/java-library/byte-and-character-streams.md) | `java/byte-and-character-streams` | 有旧来源 |
| 7 | [Java：正确转换编码并关闭资源](../src/content/posts/java-library/encoding-and-resources.md) | `java/encoding-and-resources` | 有旧来源 |
| 8 | [Java：保存并恢复对象状态](../src/content/posts/java-library/serialization.md) | `java/serialization` | 有旧来源 |
| 9 | [Java：启动任务并等待线程完成](../src/content/posts/java-library/threads-and-tasks.md) | `java/threads-and-tasks` | 有旧来源 |
| 10 | [Java：保护共享数据并协调交接](../src/content/posts/java-library/synchronization-and-coordination.md) | `java/synchronization-and-coordination` | 有旧来源 |
| 11 | [Java：提交并发任务并收集结果](../src/content/posts/java-library/executors-and-futures.md) | `java/executors-and-futures` | 有旧来源 |
| 12 | [Java：建立连接并交换完整消息](../src/content/posts/java-library/tcp.md) | `java/tcp` | 有旧来源 |
| 13 | [Java：收发数据报并处理超时](../src/content/posts/java-library/udp.md) | `java/udp` | 有旧来源 |
| 14 | [Java：观察类的加载与初始化](../src/content/posts/java-library/class-loading.md) | `java/class-loading` | 有旧来源 |
| 15 | [Java：检查类型并动态调用成员](../src/content/posts/java-library/reflection.md) | `java/reflection` | 有旧来源 |

### Java 版本新特性（17 篇）

| 顺序 | 文章 | slug | 来源性质 |
| ---: | --- | --- | --- |
| 1 | [Java 8 新特性](../src/content/posts/java-features/java-8.md) | `java/java-8` | 有旧来源 |
| 2 | [Java 9 新特性](../src/content/posts/java-features/java-9.md) | `java/java-9` | new · 独立补写 |
| 3 | [Java 10 新特性](../src/content/posts/java-features/java-10.md) | `java/java-10` | new · 独立补写 |
| 4 | [Java 11 新特性](../src/content/posts/java-features/java-11.md) | `java/java-11` | new · 独立补写 |
| 5 | [Java 12 新特性](../src/content/posts/java-features/java-12.md) | `java/java-12` | new · 独立补写 |
| 6 | [Java 13 新特性](../src/content/posts/java-features/java-13.md) | `java/java-13` | new · 独立补写 |
| 7 | [Java 14 新特性](../src/content/posts/java-features/java-14.md) | `java/java-14` | new · 独立补写 |
| 8 | [Java 15 新特性](../src/content/posts/java-features/java-15.md) | `java/java-15` | new · 独立补写 |
| 9 | [Java 16 新特性](../src/content/posts/java-features/java-16.md) | `java/java-16` | new · 独立补写 |
| 10 | [Java 17 新特性](../src/content/posts/java-features/java-17.md) | `java/java-17` | new · 独立补写 |
| 11 | [Java 18 新特性](../src/content/posts/java-features/java-18.md) | `java/java-18` | new · 独立补写 |
| 12 | [Java 19 新特性](../src/content/posts/java-features/java-19.md) | `java/java-19` | new · 独立补写 |
| 13 | [Java 20 新特性](../src/content/posts/java-features/java-20.md) | `java/java-20` | new · 独立补写 |
| 14 | [Java 21 新特性](../src/content/posts/java-features/java-21.md) | `java/java-21` | new · 独立补写 |
| 15 | [Java 22 新特性](../src/content/posts/java-features/java-22.md) | `java/java-22` | new · 独立补写 |
| 16 | [Java 23 新特性](../src/content/posts/java-features/java-23.md) | `java/java-23` | new · 独立补写 |
| 17 | [Java 24 新特性](../src/content/posts/java-features/java-24.md) | `java/java-24` | new · 独立补写 |

### Maven 项目构建（6 篇）

| 顺序 | 文章 | slug | 来源性质 |
| ---: | --- | --- | --- |
| 1 | [Maven：安装并构建第一个 Java 项目](../src/content/posts/maven/getting-started.md) | `maven/getting-started` | 有旧来源 |
| 2 | [Maven：管理依赖、版本与仓库](../src/content/posts/maven/dependencies-and-repositories.md) | `maven/dependencies-and-repositories` | 有旧来源 |
| 3 | [Maven：用生命周期编译、测试与打包](../src/content/posts/maven/lifecycle-and-plugins.md) | `maven/lifecycle-and-plugins` | 有旧来源 |
| 4 | [Maven：用继承与聚合构建多模块项目](../src/content/posts/maven/multi-module.md) | `maven/multi-module` | 有旧来源 |
| 5 | [Maven：固定构建工具与 Java 编译版本](../src/content/posts/maven/toolchains-and-wrapper.md) | `maven/toolchains-and-wrapper` | 有旧来源 |
| 6 | [Maven 4 新特性：用候选版检查项目兼容性](../src/content/posts/maven/maven-4-preview.md) | `maven/maven-4-preview` | new · 独立补写 |

## 最终交付与预览

2026-12-02 本地交付验收完成。三个必需命令 `pnpm check`、`pnpm type-check`、`pnpm build` 均通过；构建在本次命令 PATH 中使用已有的 npx → pnpm exec 适配，未修改项目构建脚本。生产构建保留既有空集合、字体 600 字重不支持与包体积提示，未产生构建错误。LQIP 清单仅新增本批 56 封面和 11 展示技术图的 67 条，既有条目无删除或内容变化。

本地预览服务：[Java 分类](http://127.0.0.1:4343/lueurs-sous-la-pluie/archive/?category=Java)、[Java 24 新特性](http://127.0.0.1:4343/lueurs-sous-la-pluie/posts/java/java-24/)、[Maven 分类](http://127.0.0.1:4343/lueurs-sous-la-pluie/archive/?category=Maven)。服务需保持运行；原受限预览已关闭，当前使用允许浏览器访问的本机 4343 端口。

截图：[Java 24 桌面](../outputs/java-migration/screenshots/desktop-java-java-24-cover.png)、[手机代码](../outputs/java-migration/screenshots/mobile-java-java-24-code.png)、[手机原图](../outputs/java-migration/screenshots/mobile-java-lists-and-iteration-technical-image.png)、[Maven 桌面](../outputs/java-migration/screenshots/desktop-maven-getting-started-cover.png)、[Maven 4 手机表格](../outputs/java-migration/screenshots/mobile-maven-maven-4-preview-table.png)。完整状态见[交付摘要](../outputs/java-migration/delivery-summary.json)。

初次本地交付时已完成工作区内容、示例与验收；后续发布状态以仓库提交与 Pages 部署记录为准。下载、工具与构建缓存均在本批 outputs 隔离目录，Maven 4 产生的根目录临时 .mvn 已核对并清理。

## 五张封面手部修复（2026-12-02）

按用户反馈替换定位文件、Java 9、带时区日期时间、方法契约、Maven 4 五张封面。抱书、翻页与轨道接触重新绘制；递票图空闲手改扶既有挎包肩带，Java 9 改为单手拧螺丝、空闲手臂贴身体下垂，手被前景书本遮挡。旧通过结论与被否决的修复稿均在[记录](java-migration/cover-repair-20261202.json)中保留为撤回状态。

`pnpm check`、`pnpm type-check`、完整 `pnpm build` 均通过，严格内容及构建 HTML 审计通过。首轮受限构建在 Pagefind 写入索引时遇到权限错误，允许本项目构建写入后完整重跑成功。五张封面的 LQIP 已重新生成；清单键数不变，只变更这五个值，其他 51 张 Java/Maven 封面未变。

生产预览的桌面 1440px、手机 390px 共 10/10 页面通过，封面资源内容与构建文件相同，无页面错误、HTTP 错误或整页横向溢出。保留[页面封面截图总览](../outputs/java-cover-repair-20261202/site-cover-review.jpg)、[修复前后局部对比](../outputs/java-cover-repair-20261202/hands-comparison.jpg)和[浏览器记录](../outputs/java-cover-repair-20261202/preview-audit.json)。本轮只修改五张封面、对应占位图及内部记录。

## 定位文件封面的手臂后续返修（2026-12-02）

用户后续再次指出《Java：定位文件并整理目录》的整条取书手臂问题。该张旧通过结论及三张中间稿已撤回，最终改为左手掌侧朝镜头、食指沿书脊查找；完整 prompt、左右手复核、成品摘要与已完成的站点验证见[手臂返修记录](java-migration/cover-arm-repair-20261202.json)。前述五张修复记录作为历史保留，其余四张未改。

2026-12-03 完成后续验收：`pnpm check`、`pnpm type-check`、完整 `pnpm build`、严格内容审计及 6/6 内容排序回归均通过；构建为 201 个 HTML 页面、Pagefind 索引 164 页。桌面 1440px 与手机 390px 共 8/8 场景通过，确认 Java 分类 50 篇依次为语言基础、标准库与并发、Java 8–24 新特性，导航头像在亮暗主题均为彩色，最终封面资源与构建一致。截图已复核，运行时和 HTTP 错误均为零；LQIP 保持 289 个键，仅本张值变化。初次两次预览脚本因未考虑导航收起和菜单关闭方式而失败，按实际交互调整后通过，未为此新增产品修改。完整证据见[后续浏览器记录](../outputs/java-followup-20261202/preview-audit.json)，发布状态仍以 Git 历史与 Pages 部署为准。
