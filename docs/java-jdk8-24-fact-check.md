# Java 8–24 官方资料核对与选题清单

内部编辑资料，初查核对日期：2026-12-02。本文保留前轮官方事实与当时的选题判断；初查仅列清单，随后本轮用户已明确要求 **Java 8–24 每版各一篇，共 17 篇，标题为“Java N 新特性”**，取代“不逐版写”的初查建议。本轮已写入全部 17 篇版本专篇及相关基础、标准库和 Maven 教程，当前目录与验证见 [Java 与 Maven 迁移记录](java-migration.md)。封面、生产构建与浏览器交付验收均已通过，结果见迁移记录。事实边界继续固定为 **JDK 24**，不把它称为当前最新版本，也不把 JDK 25 以后的正式状态倒填到 JDK 24。

主要依据为 Oracle 的固定版本 Java SE API、Language Updates、JDK Migration Guide 和首次发布说明；JEP 链接用于精确定位提案。初查时 OpenJDK 正站直接抓取返回 403，因此不能声称逐篇完整读取了所有 JEP；状态以可读取的固定版本官方文档交叉核对。以下事实表继续作为版本检查依据，初查的主题编排表仅保留作历史索引，不代表当前文章目录。

## 状态与写作口径

| 状态 | 清单含义 | 写作处理 |
| --- | --- | --- |
| 正式 | 该版本已经正式交付的语言、API、工具或 JVM 改动 | 主例采用相应正式语法和 API；逐版文章可说明当年的预览与后续正式归属，不能把预览能力当作当年定稿。 |
| 预览 | 设计、规范和实现可供试用，未来仍可能改动或撤回 | 与稳定教程明确分开；JDK 24 示例须用同版编译器及 `--enable-preview --release 24`，运行时也启用 `--enable-preview`。不能假定旧版预览 class 可直接由新版运行。[Preview Features](https://docs.oracle.com/en/java/javase/24/language/preview-language-and-vm-features.html) |
| 孵化 | 非最终 API 的孵化模块 | 独立标明模块和版本；不等同于正式 API，也不与语言预览混写。[JDK 24 版本说明](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-24.html) |
| 实验 | JVM 的实验功能 | 与正式 GC 和默认启用行为分开；不能仅因出现在 JDK 中就称生产默认。[JDK 24 发布说明](https://www.oracle.com/java/technologies/javase/24all-relnotes.html) |

## 按版本事实表

这是面向教程规划的重点选择，不是每版所有 JEP、补丁和安全更新的枚举。“未列”不表示该版本没有其他变化。

| JDK | 语言和常用 API 的重点 | JVM、工具和升级重点 | 状态与官方依据 |
| --- | --- | --- | --- |
| 9 | 模块系统；接口私有方法等小语法改进；`List.of` / `Set.of` / `Map.of`；`ProcessHandle`、`VarHandle`、Flow 发布订阅框架 | `jshell`、`jlink`、多版本 JAR、`javac --release`；模块化运行时不再有 `rt.jar` / `tools.jar`；统一 JVM/GC 日志；服务器配置默认 GC 改为 G1；Compact Strings | 上述均正式；HTTP Client 当时为孵化 API，主教程采用 11 正式版。[JDK 9 What's New](https://docs.oracle.com/javase/9/whatsnew/toc.htm)、[Java 语言按版本变化](https://docs.oracle.com/en/java/javase/24/language/java-language-changes-release.html) |
| 10 | 局部变量类型推断 `var`；集合 `copyOf`、Collectors 不可修改集合收集器；无参 `Optional.orElseThrow()` | G1 并行 Full GC；`javah` 删除，使用 `javac -h`；AppCDS 是这一版的重要 JEP（310），不应说此前从未有过 CDS | `var` 和上述 API 正式。[JDK 10 发布说明](https://www.oracle.com/java/technologies/javase/10-relnote-issues.html)、[语言版本表](https://docs.oracle.com/en/java/javase/24/language/java-language-changes-release.html)、[JDK 10 AppCDS 工具文档](https://docs.oracle.com/javase/10/tools/java.htm) |
| 11 | `var` 可写在隐式类型 Lambda 形参中；HTTP Client 正式为 `java.net.http`，包含 HTTP/2 和 WebSocket | 单源文件直接运行；TLS 1.3；ZGC、Epsilon 为实验 GC；Java EE/CORBA 模块和部署栈移除；JavaFX 独立分发 | 不把 9/10 的 `jdk.incubator.http` 示例带入正式教程；ZGC 此时不是正式生产功能。[JDK 11 发布说明](https://www.oracle.com/java/technologies/javase/11-relnote-issues.html)、[11 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-11.html) |
| 12 | JVM Constants API、紧凑数字格式化 | Shenandoah 首次进入主线，仍为实验 GC | switch 表达式首次预览，主教程采用 14 最终版。[12 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-12.html)、[Shenandoah 12→15 官方回顾](https://blogs.oracle.com/java/the-arrival-of-java-15) |
| 13 | 文本块首次预览；switch 第二次预览，引入 `yield` | 动态 CDS 归档；旧 Socket API 实现重写；ZGC 可归还未用堆内存 | 两项语言特性均未最终定稿；不按 12 的 `break value` 写现代 switch。[13 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-13.html) |
| 14 | switch 表达式正式；records 和 `instanceof` 模式匹配首次预览；文本块继续预览 | Helpful NullPointerExceptions；JFR Event Streaming；`jpackage` 和 Foreign-Memory Access API 孵化；CMS、Pack200 移除 | 主教程采用正式 switch；records 按 16 写；Helpful NPE 在 14 初始默认关闭，不能把后续默认值倒填。[14 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-14.html)、[14 发布说明](https://www.oracle.com/java/technologies/javase/14-relnote-issues.html) |
| 15 | 文本块正式；Hidden Classes；sealed classes 首次预览 | ZGC 与 Shenandoah 转为正式产品功能；Nashorn / `jjs` 移除；偏向锁默认关闭并弃用 | records、`instanceof` 模式匹配仍预览；sealed 按 17 最终版。[15 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-15.html)、[Java 15 官方特性说明](https://blogs.oracle.com/java/the-arrival-of-java-15)、[移除项](https://docs.oracle.com/en/java/javase/24/migrate/removed-tools-and-components.html) |
| 16 | records、`instanceof` 模式匹配正式；UNIX domain socket channels；`Stream.toList()` | `jpackage` 正式；Elastic Metaspace；JDK 内部默认强封装，但仍可用旧开关回退；ZGC 并发线程栈处理 | Vector API 首次孵化，Foreign Linker / Foreign-Memory API 仍孵化；sealed 第二次预览。[16 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-16.html)、[Stream API](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/stream/Stream.html#toList()) |
| 17 | sealed classes 正式；增强伪随机数生成器；上下文反序列化过滤器；始终严格的浮点语义 | JDK 内部强封装，`--illegal-access` 失去放宽作用；Security Manager 弃用待删除；RMI Activation 删除 | switch 模式匹配首次预览；FFM、Vector 仍孵化。[17 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-17.html)、[移除项](https://docs.oracle.com/en/java/javase/24/migrate/removed-tools-and-components.html) |
| 18 | 默认字符集改为 UTF-8；Internet-Address Resolution SPI | `jwebserver`；Javadoc `@snippet`；核心反射以 Method Handles 重实现；finalization 弃用待删除 | switch 模式匹配仍预览；FFM、Vector 仍孵化。[18 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-18.html)、[finalization 说明](https://docs.oracle.com/en/java/javase/24/migrate/removed-tools-and-components.html) |
| 19 | 虚拟线程、record patterns、FFM 进入预览；switch 模式继续预览 | Structured Concurrency 首次孵化；Vector 第四次孵化 | 此版的虚拟线程、FFM、record patterns 都不是最终 API/语法；正式教程分别按 21/22 写。[19 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-19.html) |
| 20 | Scoped Values 首次孵化；虚拟线程、record patterns、FFM 和 switch 模式继续预览 | Structured Concurrency 第二次孵化；Vector 第五次孵化 | 该版本重点是迭代；本轮《Java 20 新特性》单独记录这些当年状态，主例采用正式能力，不能把它们提前写成定稿。[20 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-20.html) |
| 21 | 虚拟线程、record patterns、switch 模式匹配正式；Sequenced Collections；KEM API | 分代 ZGC 交付，但当时不是 ZGC 默认模式；动态加载 agent 开始警告 | Scoped Values / Structured Concurrency 转预览；FFM 第三次预览；String Templates、未命名模式变量及简化入口预览；Vector 第六次孵化。[21 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-21.html) |
| 22 | FFM API 正式；未命名变量与模式 `_` 正式 | 支持直接运行多个 Java 源文件；G1 region pinning | Stream Gatherers、Class-File API 首次预览；构造器 `super(...)` 前语句首次预览；String Templates 第二次预览。[22 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-22.html) |
| 23 | Javadoc 支持 Markdown 文档注释；基本类型模式、模块导入首次预览 | ZGC 默认采用分代模式；Unsafe 内存访问方法弃用待删除；`javac` 注解处理改为须显式配置/请求 | Gatherers、Class-File API 第二次预览；Scoped Values、Structured Concurrency 第三次预览；String Templates 撤回，不在此版本交付。[23 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-23.html)、[23 发布说明](https://www.oracle.com/java/technologies/javase/23-relnote-issues.html) |
| 24 | **Stream Gatherers、Class-File API 正式**；ML-KEM / ML-DSA 实现 | 虚拟线程在 `synchronized` 中阻塞可释放载体线程；AOT 类加载与链接；G1 屏障后期展开；ZGC 非分代模式删除；Security Manager 永久禁用；JNI / Unsafe 新警告 | **Scoped Values、Structured Concurrency 第四次预览**；Vector 第九次孵化；基本类型模式第二次、模块导入第二次、灵活构造器第三次、简化源文件与实例 main 第四次预览；KDF 首次预览；紧凑对象头为实验功能。详见下表。[24 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-24.html)、[24 API 预览清单](https://docs.oracle.com/en/java/javase/24/docs/api/preview-list.html) |

## JDK 24 容易混淆的状态

| 项目 | 截至 JDK 24 的准确结论 | 精确来源 |
| --- | --- | --- |
| Stream Gatherers | 正式；用于自定义 Stream 中间操作。不是 Collector 的改名，也不把 `gather` 说成终止操作。22/23 专篇注明当年的预览状态，24 专篇采用正式 API。 | [JEP 485](https://openjdk.org/jeps/485)、[Gatherer API：Since 24](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/stream/Gatherer.html)、[Stream.gather](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/stream/Stream.html#gather(java.util.stream.Gatherer)) |
| Class-File API | 正式；`java.lang.classfile` 提供解析、生成和转换 class 文件的 API。22/23 的预览状态不应带进 24。 | [JEP 484](https://openjdk.org/jeps/484)、[ClassFile API：Since 24](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/lang/classfile/ClassFile.html) |
| 虚拟线程与监视器 | 虚拟线程本身在 21 已正式；24 的改进针对 `synchronized` 导致的载体线程 pinning。不能写成“24 才引入虚拟线程”，也不能写成“所有 pinning 都消失”；native / foreign function 场景仍需区分。 | [JEP 491](https://openjdk.org/jeps/491)、[24 虚拟线程指南](https://docs.oracle.com/en/java/javase/24/core/virtual-threads.html) |
| Scoped Values | 第四次预览，未正式；仍需预览开关。不能把后续版本的正式状态写成 24 的状态。 | [JEP 487](https://openjdk.org/jeps/487)、[24 ScopedValue API](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/lang/ScopedValue.html) |
| Structured Concurrency | 第四次预览，未正式；24 仍使用该版 `StructuredTaskScope` API，不能混入后续变更。 | [JEP 499](https://openjdk.org/jeps/499)、[24 StructuredTaskScope API](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/concurrent/StructuredTaskScope.html)、[24 指南](https://docs.oracle.com/en/java/javase/24/core/structured-concurrency.html) |
| 语言试验区 | 基本类型模式第二次预览（488）；模块导入第二次预览（494）；灵活构造器体第三次预览（492）；简化源文件与实例 main 第四次预览（495）。24 没有新最终定稿的语言特性。 | [24 Language Updates](https://docs.oracle.com/en/java/javase/24/language/java-language-changes-release.html) |
| KDF、Vector、紧凑对象头 | KDF 为首次预览（478）；Vector 为第九次孵化（489）；紧凑对象头为实验功能（450），不是所有 24 JVM 的默认对象布局。 | [24 API 预览清单](https://docs.oracle.com/en/java/javase/24/docs/api/preview-list.html)、[24 发布说明](https://www.oracle.com/java/technologies/javase/24all-relnotes.html) |
| 分代 Shenandoah | JEP 404 在 24 是实验功能；不能与 15 已转正式的非分代 Shenandoah 混为一谈。发行版是否包含某 GC 也要单独查证。 | [Oracle Java Platform Group / JCP 官方特性清单，第 36 页](https://jcp.org/aboutJava/communityprocess/ec-public/materials/2025-06-10/2025-06-10-Tip_and_Tail.pdf#page=36)、[JEP 404](https://openjdk.org/jeps/404) |
| String Templates | 21 首次、22 第二次预览；23 撤回；不属于 24 正式或预览功能。文本块和 `String.formatted` 不能与它混称。 | [23 发布说明：Withdrawn JEP](https://www.oracle.com/java/technologies/javase/23-relnote-issues.html)、[24 语言变更表的撤回说明](https://docs.oracle.com/en/java/javase/24/language/java-language-changes-release.html) |

官方文档本身也有需避开的残留文字：本次读取的 [24 Stream Gatherers 指南](https://docs.oracle.com/en/java/javase/24/core/stream-gatherers.html) 仍有“preview feature”提示，但同版迁移指南明确列为标准 API，`Gatherer` API 标为 `Since: 24` 且无 PREVIEW 标记，[24 预览 API 清单](https://docs.oracle.com/en/java/javase/24/docs/api/preview-list.html) 也不包含 Gatherer / ClassFile。本清单据后面三项一致证据记为正式。正式文章引用 API 与 JEP，避免复制残留提示。

## 从 Java 8 升到 24 的必查断点

| 检查项 | 应写入清单的修订 | 官方依据 |
| --- | --- | --- |
| JDK 布局、类加载器与模块 | 删除依赖 `rt.jar` / `tools.jar`、扩展目录和 endorsed 机制的说明；区分 class path、module path、自动模块和命名模块。Java 9 后不等于所有应用必须立刻写 `module-info.java`。 | [JDK 9 What's New](https://docs.oracle.com/javase/9/whatsnew/toc.htm)、[8→24 迁移指南](https://docs.oracle.com/en/java/javase/24/migrate/migrating-jdk-8-later-jdk-releases.html) |
| 强封装与深反射 | 9–15 放宽、16 默认强封装、17 无法再靠 `--illegal-access` 总开关放宽；优先升级依赖，必要时区分 `--add-exports` 与 `--add-opens` 的用途。`setAccessible(true)` 不保证成功。 | [16 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-16.html)、[17 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-17.html)、[强封装指南](https://docs.oracle.com/en/java/javase/24/migrate/migrating-jdk-8-later-jdk-releases.html) |
| Java EE / CORBA | JDK 11 移除 JAXB、JAX-WS、Activation、CORBA 等模块及相关工具；旧例不能仅靠 `--add-modules java.se.ee` 运行，需要明确外部依赖或替代路径。不要说整个 `javax.*` 命名空间都被移除。 | [移除模块列表](https://docs.oracle.com/en/java/javase/24/migrate/removed-tools-and-components.html)、[JEP 320](https://openjdk.org/jeps/320) |
| 桌面和旧工具 | JavaFX 在 11 不再随 JDK 分发；Applet/Web Start 部署栈 11 移除；Nashorn / `jjs` 在 15 移除；`javah` 10 删除，改 `javac -h`；VisualVM 不再随 JDK 捆绑。 | [工具和组件移除清单](https://docs.oracle.com/en/java/javase/24/migrate/removed-tools-and-components.html)、[11 升级摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-11.html) |
| 字符编码与本地化 | 18 起默认字符集为 UTF-8；文件、网络协议示例仍显式声明约定编码。控制台 I/O 有自身编码语义，不概括为“Windows 所有输入输出都变成 UTF-8”。日期、货币、Locale 示例还要注意 CLDR 数据及 23 移除旧 COMPAT provider。 | [国际化迁移](https://docs.oracle.com/en/java/javase/24/migrate/migrating-jdk-8-later-jdk-releases.html)、[23 移除项](https://docs.oracle.com/en/java/javase/24/migrate/removed-tools-and-components.html) |
| GC 与 JVM 参数 | 9 服务器配置默认 G1；CMS 14 删除；ZGC / Shenandoah 15 转正式；分代 ZGC 21 引入、23 成为 ZGC 默认、24 删除非分代模式。这里的“默认”是 ZGC 内部模式，不能写“24 默认 GC 是 ZGC”。统一日志使用 `-Xlog`；旧诊断旗标须逐项查替代。 | [9 GC 变化](https://docs.oracle.com/javase/9/whatsnew/toc.htm)、[15 GC 状态](https://blogs.oracle.com/java/the-arrival-of-java-15)、[21](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-21.html)、[23](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-23.html)、[24](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-24.html)、[移除旗标](https://docs.oracle.com/en/java/javase/24/migrate/removed-tools-and-components.html) |
| 对象、锁与内存模型 | 不再用 Java 8 的偏向锁状态图解释 24 默认锁实现；15 默认禁用偏向锁。紧凑对象头在 24 仍实验；records 只是浅层不可变数据载体，不保证成员引用指向的对象不可变。 | [偏向锁移除方向](https://docs.oracle.com/en/java/javase/24/migrate/removed-tools-and-components.html)、[24 实验对象头](https://www.oracle.com/java/technologies/javase/24all-relnotes.html)、[records 规范说明](https://docs.oracle.com/en/java/javase/24/language/java-language-changes-release.html) |
| Security Manager | 17 弃用待删除，24 永久禁用；不能靠参数重新启用。24 是禁用实现、降级 API 行为，不能笼统写“所有相关 API 在 24 已删”。 | [24 Security Manager 指南](https://docs.oracle.com/en/java/javase/24/security/security-manager-is-permanently-disabled.html)、[JEP 486](https://openjdk.org/jeps/486) |
| `finalize()` 与资源管理 | finalization 在 18 弃用待删除；24 的 `Object.finalize()` 仍存在但标记 for removal。主教程采用 `AutoCloseable` / try-with-resources；不要写 GC 保证及时调用 finalize，也不要写 24 已彻底删除它。 | [24 Object.finalize API](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/lang/Object.html#finalize())、[18 弃用说明](https://docs.oracle.com/en/java/javase/24/migrate/removed-tools-and-components.html) |
| `sun.misc.Unsafe` | 23 是其内存访问方法弃用待删除；24 首次调用此类方法会发出运行时警告。不是整个类已从 24 删除；字段/数组访问按 VarHandle，外部内存按 FFM 规划。 | [24 发布说明：Unsafe](https://www.oracle.com/java/technologies/javase/24all-relnotes.html)、[JEP 471](https://openjdk.org/jeps/471)、[JEP 498](https://openjdk.org/jeps/498) |
| JNI / FFM 与 agent | JNI 在 24 纳入本机访问告警，按模块配置 `--enable-native-access`；24 默认 `warn` 不等于彻底禁止 JNI。21 的动态 agent 加载警告也不等于所有 `-javaagent` 启动方式被禁用。 | [JNI/FFM 访问限制](https://docs.oracle.com/en/java/javase/24/migrate/migrating-jdk-8-later-jdk-releases.html)、[24 java 命令](https://docs.oracle.com/en/java/javase/24/docs/specs/man/java.html)、[21 agent 变化](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-21.html) |
| 注解处理、构建插件与交叉编译 | 23 起 `javac` 只在显式配置/请求时运行 annotation processor，旧的 class path 自动发现可能失效；涉及 Lombok、MapStruct 等的实际构建需单独验证兼容版本。编译目标采用 `--release` 的含义，不能只解释为 class 文件版本。 | [23 发布说明：Annotation processing disabled by default](https://www.oracle.com/java/technologies/javase/23-relnote-issues.html)、[24 javac](https://docs.oracle.com/en/java/javase/24/docs/specs/man/javac.html) |
| 集合 / Stream 返回值 | `List.of`、`copyOf`、`Stream.toList`、`Collectors.toList` 不写成完全相同。`Stream.toList()` 在 16 引入并保证结果不可修改；不能把 `collect(toList())` 的实现类型、可修改性视作规范承诺。 | [24 Stream.toList API](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/stream/Stream.html#toList())、[10 新集合 API](https://www.oracle.com/java/technologies/javase/10-relnote-issues.html) |

## 初查历史：建议的主题篇目

以下保留前轮的主题编排建议，属于当时的编辑判断，不是官方规定，也不是当前目录。本轮用户明确要求 Java 8–24 逐版 17 篇，已经替换“不逐版写”的初查建议；下表只作主题覆盖检查索引，不代表另行批准的后续任务。当前 56 篇四系列顺序见 [迁移记录](java-migration.md#56-篇阅读顺序)与[来源映射](java-migration/source-map.json)。

| 分组 | 建议篇目 | 覆盖与边界 | 建议优先级 |
| --- | --- | --- | --- |
| 基础与工具 | Java 24 环境、编译、运行与项目结构 | JDK / JVM / runtime、PATH、`javac` / `java`、`--release`、JShell、单/多源文件运行；正式 `main` 作为基础，简化入口预览另列 | 第一批 |
| 语言 | 现代 Java 语法：var、switch 表达式与文本块 | 按 10、14、15 正式语法合并讲解；连接旧控制流和字符串笔记 | 第一批 |
| 类型建模 | 用 records、sealed classes 与模式匹配处理数据 | 16 records / instanceof，17 sealed，21 record patterns / switch，22 `_`；明确浅不可变、穷尽性、null | 第一批 |
| 常用 API | 集合、Optional 与 Stream 的现代用法 | 8 基础延续；9 工厂、10 copyOf / 不可修改收集器、16 toList / mapMulti、21 sequenced；结果可修改性单独比较 | 第一批 |
| Stream 进阶 | 用 Stream Gatherers 实现窗口、扫描和自定义中间操作 | 固定 24 正式 API；先内置 Gatherers，再自定义；不复制 22/23 预览代码 | 第二批 |
| I/O 与网络 | 字符编码、Files 与 HTTP Client | 明确 UTF-8、资源关闭、阻塞 I/O；HTTP Client 用 11 正式 API；传统 Socket 与 NIO 可按原材料长度拆篇 | 第一批 |
| 并发基础 | Java 线程、任务、锁与并发工具 | 内存可见性、synchronized / Lock、ExecutorService、Future / CompletableFuture；删除过时线程控制写法 | 第一批 |
| 并发现代化 | 虚拟线程：阻塞式并发与资源边界 | 21 正式 API + 24 synchronized pinning 改进；并发吞吐与 CPU 加速区别、下游资源限流、ThreadLocal 使用边界 | 第二批 |
| 模块与交付 | Java 模块、依赖分析与应用打包 | JPMS、`jdeps`、`jlink`、`jpackage`、反射封装、JDK8→24 升级断点；按内容量拆模块/部署两篇 | 第二批 |
| JVM | JVM 内存、类加载与现代垃圾收集器 | 对象布局、metaspace、G1 / ZGC / Shenandoah 版本边界；实验项和默认参数清楚标记 | 第二批 |
| 诊断 | 用 jcmd、统一日志与 JFR 定位 Java 问题 | 不依赖 JDK8 自带 VisualVM / jhat；日志和线程 dump 使用固定 24 工具帮助 | 第二批 |
| JVM API 进阶 | 用 Class-File API 读取和生成字节码 | 固定 24 正式 API；与反射、Method Handles、类加载区分 | 后续进阶 |
| 本机互操作 | 用 FFM API 调用本机函数与管理外部内存 | 22 正式 FFM；24 本机访问告警；与 VarHandle / JNI 的适用边界 | 后续进阶 |
| 预览观察 | Java 24 的 Scoped Values 与结构化并发 | 两项均第四预览；固定 24 API 和启用参数，可合写；不作为稳定并发篇的必备前提 | 独立预览附篇 |
| 预览观察 | Java 24 的语言预览与实验 JVM 功能 | 基本类型模式、模块导入、灵活构造器、简化源文件；紧凑对象头 / 分代 Shenandoah 另设实验小节；String Templates 仅作为撤回提醒 | 可选附录 |

## 初查验证边界与本轮实施记录

初查只核对官方文本、API 状态和版本归属，当时未运行 Java 代码或站点构建。本轮已使用官方 OpenJDK 24.0.2 编译并运行文章示例，按最低 release 检查正式主例，Java 24 预览示例使用同版编译器与预览开关；Maven 3.10.2、4.0.0-rc-7 的选定项目、Wrapper 和 Toolchains 也已有执行记录。完整路径与交叉审阅见 [Java 与 Maven 迁移记录](java-migration.md#示例内容与站点验证)。

这些结果不等于逐个安装并测试所有 Java 8–23 运行时，也不构成全部 GC 发行版、Gradle、IDE 或第三方库兼容矩阵。Astro 诊断、TypeScript 检查、56 张封面全量审核、生产构建与桌面及手机浏览器验收均已通过；详细结果由迁移记录统一维护。
