# Java 旧站来源清单

清点日期：2026-12-02。本文件保留初查时的固定来源范围、内容形态与拆篇依据；本轮已实施 37 页覆盖，落实为 39 篇有旧来源的文章，并独立补写 Java 9–24 共 16 篇与 Maven 4 候选版 1 篇，总计 56 篇。用户已明确要求 Java 8–24 逐版 17 篇专篇，主线采用 JDK 24 正式能力并标明最低版本，预览内容单独说明。当前目录、来源映射与验证状态见 [Java 与 Maven 迁移记录](java-migration.md)；封面、生产构建与浏览器交付验收均已通过，结果见迁移记录。

## 快照与核对方法

来源固定为 [jellyrain/learn 的 gh-pages 快照 `254f4d7a7849bcfd8001771e8bb89d899a74f238`](https://github.com/jellyrain/learn/tree/254f4d7a7849bcfd8001771e8bb89d899a74f238/Java)。实际读取仓库现有的 `outputs/hadoop-migration/snapshot/learn-254f4d7a7849bcfd8001771e8bb89d899a74f238`，没有以在线站点当前版本代替固定快照。

已核对同一快照的 `sitemap.xml`、`Java/**/index.html`、栏目侧栏和逐页 Previous/Next 导航。37 个 HTML 与 37 条 sitemap 路由集合完全一致，无漏页或额外页；导航能连续覆盖全部 37 页。下表保留旧导航顺序，旧站先列 Maven，再列基础课程；后续读者顺序可调整为基础先行。旧页链接保留原始 URL，快照内容以本节的固定提交为准。

正文限定为 `.theme-doc-markdown`，同时检查 `img[src]`、图片链接 `a[href]`、其他文件附件和嵌入媒体，排除复制代码按钮中的界面 SVG。正文计量沿用初始提取规则：去除 h1、按钮、脚本、样式及空白后的字符数，包含代码文字，因此只用于比较体量。

## 范围与当前状态

| 核对项 | 结果 |
| --- | --- |
| 旧页面 | 37 页，合计约 128,000 个非空白字符 |
| 旧目录分布 | Maven 5；基础概览 1；基础直系页面 12；面向对象 12；异常 5；Java 8 新特性 2 |
| 当前实施情况 | 37/37 旧页已实施覆盖，映射到 39 篇文章；另有 17 篇独立补写，共 56 篇，Java 50 / Maven 6，四系列顺序已落实；最终交付验收已通过，详见 [迁移记录](java-migration.md) |
| 空白 / 仅标题 / 纯外链页 | 均为 0；最短的《声明异常（throws）》仍有 239 个非空白字符和 1 个代码块 |
| 正文技术图片 | 11 处，SHA-256 去重后仍为 11 张；9 张仓库文件与 2 张内嵌 PNG，均可取得 |
| 图片附件链接 / 其他文件附件 | 0 / 0 |
| 内容嵌入媒体 | 0；没有 iframe、视频、音频、object、embed、canvas 或正文 SVG |
| 正文外链 | Maven 配置页 2 条（下载目录、CSDN），网络编程页 1 条示例域名链接；均不是纯外链页面 |

`sourceLink` 比较时解码 URL 路径并统一末尾斜杠，没有使用 2026-11-30 清单中的迁移状态代替当前文章检查。旧 URL 的 `Java8新特性`、`String类`、全角括号和省略号等原拼写均保留。

## 按学习主题分组的清单

这里的 11 行保留初查主题分组与编排建议，旧页面总数仍为 37；它们不代表当前文章目录。本轮篇数已落实为四系列 18 / 15 / 17 / 6，共 56 篇，阅读顺序和逐页关系见 [迁移记录](java-migration.md)与[来源映射](java-migration/source-map.json)。

| 主题 | 旧页数 | 文章组织建议 |
| --- | ---: | --- |
| 入门语法 | 5 | 运行环境、变量/类型、表达式、判断/循环、数组 |
| 面向对象 | 12 | 类与方法、封装、初始化、继承/多态、接口、嵌套类、枚举/注解、包装类；合并短页 |
| 字符串与常用类 | 2 | 字符串、精确数值/工具类、日期时间，按任务拆成数篇 |
| 泛型与集合 | 2 | 泛型；集合选择/遍历；List；Set/排序；Map；实现原理 |
| 异常 | 5 | 合并为异常处理、失败接口设计两条主线，与资源关闭衔接 |
| 文件与 IO | 1 | 按文件路径、流、编码/缓冲、资源关闭、对象持久化拆篇 |
| 多线程 | 1 | 线程/任务、同步/协作、状态/死锁；另补当前并发 API |
| 网络编程 | 1 | TCP 与 UDP 分开；补完整客户端/服务端 |
| 反射 | 1 | 类加载/初始化与反射分开 |
| Java 8 新特性 | 2 | Lambda/函数式接口与 Stream；作为现代 Java 常用能力组织 |
| Maven | 5 | 安装/构建、依赖管理、多模块项目；继承与聚合在同篇辨析 |
| **合计** | **37** | 保留逐页来源映射，允许按读者任务合并和拆分 |

## 37 个旧页的精确清单

“字符 / 代码 / 图”分别表示初查非空白字符数、pre 代码块数、img 数；只反映固定快照的呈现形式，不是本轮示例执行结果。37 页当前均已实施覆盖，表中的处理建议保留为初查历史，实际文章映射以 [source-map.json](java-migration/source-map.json) 为准；封面、生产构建与浏览器交付验收均已通过，结果见迁移记录。

| 旧序 | 旧页（相对 Java 栏目） | 主要内容 | 字符 / 代码 / 图 | 初查处理建议 | 当前状态 |
| ---: | --- | --- | ---: | --- | --- |
| 1 | [Maven/简介](https://jellyrain.github.io/learn/Java/Maven/%E7%AE%80%E4%BB%8B) | 构建动机、依赖与构建环节 | 405 / 0 / 0 | 并入 Maven 入门 | 已实施覆盖 |
| 2 | [Maven/配置](https://jellyrain.github.io/learn/Java/Maven/%E9%85%8D%E7%BD%AE) | 安装、JAVA_HOME、本地仓库、镜像、IDEA 2021.1 | 1,393 / 9 / 0 | 重写安装与项目起步；移除旧机器固定路径 | 已实施覆盖 |
| 3 | [Maven/核心概念](https://jellyrain.github.io/learn/Java/Maven/%E6%A0%B8%E5%BF%83%E6%A6%82%E5%BF%B5) | POM、目录、坐标、依赖范围/传递/排除、仓库、生命周期、插件 | 3,784 / 4 / 0 | 拆为项目构建、依赖管理两篇 | 已实施覆盖 |
| 4 | [Maven/继承](https://jellyrain.github.io/learn/Java/Maven/%E7%BB%A7%E6%89%BF) | 父子 POM、统一依赖版本与属性 | 861 / 4 / 0 | 与聚合合为多模块项目一篇，区分两个机制 | 已实施覆盖 |
| 5 | [Maven/聚合](https://jellyrain.github.io/learn/Java/Maven/%E8%81%9A%E5%90%88) | modules 与反应堆构建 | 285 / 1 / 0 | 并入多模块项目 | 已实施覆盖 |
| 6 | [基础/简介](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E7%AE%80%E4%BB%8B) | Java 平台、语言特点、跨平台原理 | 1,187 / 0 / 0 | 补齐 JDK 24 安装、编译、运行的第一份完整程序 | 已实施覆盖 |
| 7 | [基础](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/) | 注释、常量、标识符、数据类型、变量、输出、转义、类型转换 | 2,692 / 8 / 0 | 变量与类型；与运算符衔接 | 已实施覆盖 |
| 8 | [基础/运算符](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E8%BF%90%E7%AE%97%E7%AC%A6) | 算术、赋值、比较、逻辑、条件与位运算 | 1,898 / 8 / 0 | 表达式与运算符 | 已实施覆盖 |
| 9 | [基础/流程控制](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E6%B5%81%E7%A8%8B%E6%8E%A7%E5%88%B6) | Scanner、if、switch、循环、break/continue | 3,558 / 10 / 0 | 判断与循环；更新 switch 讲法 | 已实施覆盖 |
| 10 | [基础/数组](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E6%95%B0%E7%BB%84) | 一维/二维数组、初始化、默认值、遍历 | 2,387 / 11 / 0 | 数组与遍历 | 已实施覆盖 |
| 11 | [基础/常用类](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%B8%B8%E7%94%A8%E7%B1%BB) | Arrays、System、Math、BigInteger/BigDecimal、Random、旧日期 API、java.time | 6,977 / 4 / 0 | 按数值与日期任务拆篇，日期以 java.time 为主线 | 已实施覆盖 |
| 12 | [基础/String类](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/String%E7%B1%BB) | 创建、常量池与拼接、比较、常用方法、编码、正则、可变字符序列 | 5,808 / 10 / 0 | 字符串操作；对象比较/拼接原理另设小节或拆篇 | 已实施覆盖 |
| 13 | [基础/多线程](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%A4%9A%E7%BA%BF%E7%A8%8B) | Thread/Runnable、调度、守护线程、同步、wait/notify、生产者消费者、生命周期、死锁 | 10,143 / 11 / 2 | 拆为线程与任务、同步与协作、生命周期与死锁；另补现代并发入口 | 已实施覆盖 |
| 14 | [基础/泛型](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E6%B3%9B%E5%9E%8B) | 泛型类/接口/方法、上限、擦除、通配符 | 1,580 / 6 / 0 | 泛型与通配符 | 已实施覆盖 |
| 15 | [基础/集合](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9B%86%E5%90%88) | 数据结构、Collection、迭代器、List/Set/Map、排序、fail-fast、HashMap、Collections | 14,802 / 12 / 6 | 按集合选择、List/遍历、Set/排序、Map、实现原理拆篇 | 已实施覆盖 |
| 16 | [基础/文件与IO](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E6%96%87%E4%BB%B6%E4%B8%8EIO) | File、字节/字符/缓冲/转换流、编码、数据流、序列化、打印流、try-with-resources | 17,664 / 18 / 1 | 拆为文件路径、字节/字符流、编码与缓冲、资源关闭、对象持久化；补 Path/Files | 已实施覆盖 |
| 17 | [基础/网络编程](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E7%BD%91%E7%BB%9C%E7%BC%96%E7%A8%8B) | InetAddress、Socket、TCP 客户端/服务端、UDP、组播 API | 5,058 / 1 / 1 | 拆为 TCP 与 UDP；补齐两端可运行例子，HTTP 客户端另补 | 已实施覆盖 |
| 18 | [基础/反射](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%8F%8D%E5%B0%84) | 加载/连接/初始化、类加载器与双亲委派、Class、构造器、字段、方法 | 8,472 / 12 / 1 | 拆为类加载与初始化、反射操作；按 JDK 24 核对模块访问 | 已实施覆盖 |
| 19 | [基础/Java8新特性/Lambda表达式](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/Java8%E6%96%B0%E7%89%B9%E6%80%A7/Lambda%E8%A1%A8%E8%BE%BE%E5%BC%8F) | 函数式接口、Consumer/Supplier/Predicate/Function、Lambda、方法/构造器引用 | 6,326 / 7 / 0 | Lambda 与函数式接口；方法引用视篇幅合并或独立 | 已实施覆盖 |
| 20 | [基础/Java8新特性/StreamAPI](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/Java8%E6%96%B0%E7%89%B9%E6%80%A7/StreamAPI) | 流创建、中间操作、终结操作、收集器的 API 表格 | 2,618 / 0 / 0 | 流式数据处理；补完整流水线与结果，不沿用只有表格的呈现 | 已实施覆盖 |
| 21 | [基础/异常/异常概述](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%BC%82%E5%B8%B8/%E5%BC%82%E5%B8%B8%E6%A6%82%E8%BF%B0) | 异常体系、分类、常见异常、传播机制 | 1,848 / 1 / 0 | 与捕获部分合为异常处理主篇 | 已实施覆盖 |
| 22 | [基础/异常/抛出异常（throw）](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%BC%82%E5%B8%B8/%E6%8A%9B%E5%87%BA%E5%BC%82%E5%B8%B8%EF%BC%88throw%EF%BC%89) | throw 与异常对象 | 703 / 2 / 0 | 与 throws、自定义异常合为失败接口设计篇 | 已实施覆盖 |
| 23 | [基础/异常/声明异常（throws）](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%BC%82%E5%B8%B8/%E5%A3%B0%E6%98%8E%E5%BC%82%E5%B8%B8%EF%BC%88throws%EF%BC%89) | 方法声明中的 throws | 239 / 1 / 0 | 并入失败接口设计篇 | 已实施覆盖 |
| 24 | [基础/异常/捕获异常（try…catch）](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%BC%82%E5%B8%B8/%E6%8D%95%E8%8E%B7%E5%BC%82%E5%B8%B8%EF%BC%88try%E2%80%A6catch%EF%BC%89) | try/catch、finally | 884 / 2 / 0 | 并入异常处理主篇，与 IO 的资源关闭衔接 | 已实施覆盖 |
| 25 | [基础/异常/自定义异常](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%BC%82%E5%B8%B8/%E8%87%AA%E5%AE%9A%E4%B9%89%E5%BC%82%E5%B8%B8) | 自定义异常的用途和类定义 | 484 / 1 / 0 | 并入失败接口设计篇 | 已实施覆盖 |
| 26 | [基础/面向对象编程/面向对象描述](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E6%8F%8F%E8%BF%B0) | 对象思维、与过程思维比较、三大特性 | 508 / 3 / 0 | 并入类和对象的开篇问题 | 已实施覆盖 |
| 27 | [基础/面向对象编程/类和对象](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E7%B1%BB%E5%92%8C%E5%AF%B9%E8%B1%A1) | 类、实例、成员变量/方法、可变参数、重载、传值、命令行参数、递归、对象数组 | 4,171 / 16 / 0 | 类与对象；方法与参数可另拆篇 | 已实施覆盖 |
| 28 | [基础/面向对象编程/封装](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E5%B0%81%E8%A3%85) | 访问权限、构造器、this、JavaBean、包 | 3,170 / 7 / 0 | 构造器与封装；包与访问控制 | 已实施覆盖 |
| 29 | [基础/面向对象编程/静态变量和静态方法（static）](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E9%9D%99%E6%80%81%E5%8F%98%E9%87%8F%E5%92%8C%E9%9D%99%E6%80%81%E6%96%B9%E6%B3%95%EF%BC%88static%EF%BC%89) | static 成员与静态导入 | 555 / 2 / 0 | 与初始化块合讲实例和类的生命周期 | 已实施覆盖 |
| 30 | [基础/面向对象编程/继承](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E7%BB%A7%E6%89%BF) | 继承、字段、重写、构造器、super、final、Object | 2,658 / 5 / 0 | 继承与重写 | 已实施覆盖 |
| 31 | [基础/面向对象编程/初始化块](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E5%88%9D%E5%A7%8B%E5%8C%96%E5%9D%97) | 实例代码块、静态代码块、初始化次序 | 817 / 4 / 0 | 并入 static 与初始化；和类加载篇交叉引用 | 已实施覆盖 |
| 32 | [基础/面向对象编程/抽象类](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E6%8A%BD%E8%B1%A1%E7%B1%BB) | 抽象类定义与使用限制 | 886 / 2 / 0 | 与多态合讲或与接口比较 | 已实施覆盖 |
| 33 | [基础/面向对象编程/多态](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E5%A4%9A%E6%80%81) | 动态派发、类型转换、instanceof、静态成员边界 | 1,078 / 4 / 0 | 抽象与多态；更新模式匹配衔接 | 已实施覆盖 |
| 34 | [基础/面向对象编程/接口](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E6%8E%A5%E5%8F%A3) | 实现/继承、多接口冲突、默认方法、Comparable/Comparator/Cloneable | 3,784 / 8 / 0 | 接口与行为契约；排序接口移到集合篇 | 已实施覆盖 |
| 35 | [基础/面向对象编程/内部类](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E5%86%85%E9%83%A8%E7%B1%BB) | 匿名、成员、静态嵌套、局部类 | 3,665 / 10 / 0 | 嵌套类与匿名实现，衔接 Lambda | 已实施覆盖 |
| 36 | [基础/面向对象编程/枚举与注解](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E6%9E%9A%E4%B8%BE%E4%B8%8E%E6%B3%A8%E8%A7%A3) | 枚举、构造参数/接口、基础注解 | 2,229 / 5 / 0 | 枚举与状态；注解基础可另篇 | 已实施覆盖 |
| 37 | [基础/面向对象编程/包装类](https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E5%8C%85%E8%A3%85%E7%B1%BB) | 装箱拆箱、解析、最大最小值、进制、缓存 | 2,423 / 10 / 0 | 包装类型、空值与比较；连接泛型 | 已实施覆盖 |

## 体量与补写边界

| 旧页 | 具体原因与后续处理 |
| --- | --- |
| 文件与 IO（17,664 字符） | 一个页面同时承载文件操作、各类流、编码、资源关闭、序列化，宜按任务拆篇；Path/Files 不在原页主线，应明确计为补写。 |
| 集合（14,802 字符） | 数据结构、容器使用、排序和 HashMap 实现混在一起，宜把日常使用与实现原理分别组织。6 张图包含 2 张 data 内嵌图，迁移时不能只复制 assets 文件。 |
| 多线程（10,143 字符） | 从 Thread/Runnable 一直讲到同步、wait/notify、状态与死锁，应拆分；仅靠原页不构成现代并发完整课程。 |
| 反射（8,472 字符） | 类加载与初始化占据相当篇幅，应与反射操作分开；原文出现 `jre/rt.jar` 和扩展类加载器，迁移时需针对 JDK 24 重新核对。 |
| 常用类（6,977 字符） | 混合数学、随机数、精确数值与两套日期时间 API，适合按问题拆篇。 |
| StreamAPI | 有 2 张 API 表，pre 代码块为 0，缺完整数据、操作链和输出；需要补成可运行示例。 |
| 网络编程 | 仅 1 个 pre 代码块，主要是地址查询测试；TCP/UDP 以步骤和 API 说明为主，应补齐客户端与服务端及运行结果。 |
| Maven 配置 | 明确绑定 JDK 8、Maven 3.6.3、IDEA 2021.1 与个人磁盘路径，不能原样复制为 JDK 24 起步步骤。 |

以上保留初查识别的体量与补写边界。本轮已补齐完整教程、官方事实核对和示例执行；Java 9–24 独立专篇属于补写，仍不计入旧页数量。实际结果与运行环境边界见 [迁移记录](java-migration.md)。

## 原技术图片台账

以下共 11 张，逐张文件摘要不同，无重复图片；不是文章封面。静态路径相对于快照根目录，内嵌数据应从该页 HTML 取出。所有图片链接附件数为 0。

| 旧页 | 图片来源 |
| --- | --- |
| 基础/多线程 · 1 | `assets/images/1563282798989-1364c876358b8ca48e7d9338887822d7.png` |
| 基础/多线程 · 2 | `assets/images/1563381997032-a7b87f9910ea3ccea7faae6ab5c3098b.png` |
| 基础/集合 · 1 | HTML 中的内嵌 PNG，SHA-256 `875565b3875d92c05079de968c7fb02e5a3c0b69f849763d7477060f69640bdf` |
| 基础/集合 · 2 | `assets/images/1563432696340-b6d1bd0dc733e5e2fb42b9d854b31ccd.png` |
| 基础/集合 · 3 | `assets/images/1563448858180-c5c5eb0225b062d964895968f35ed18c.png` |
| 基础/集合 · 4 | `assets/images/1563449427345-32747e467d28f9ff3190c226433891db.png` |
| 基础/集合 · 5 | `assets/images/迭代器原理图-c82bc1b3e981cf71d4c22a339aa1dde5.bmp` |
| 基础/集合 · 6 | HTML 中的内嵌 PNG，SHA-256 `3b731cb7115328dec70c3ff88c5ace6c2a53e848668e2fedb06c3ce4559864a4` |
| 基础/文件与IO · 1 | `assets/images/1_charset-8ee816a3c9956edd324c4a3d96ee0081.jpg` |
| 基础/网络编程 · 1 | `assets/images/1564024229499-89954a09cc456dc1eef67bffa47cac77.png` |
| 基础/反射 · 1 | `assets/images/1560767438339-351d8ac4940f25ec801df040beba2bdb.png` |

## 清点验证与本轮实施

初查提取结果：HTML 37 = sitemap 37 = 导航序列 37；集合差集为空；图片 11 = 去重图片 11；缺失图片 0；图片附件 0；其他附件 0；嵌入媒体 0。本轮内容审计已核实 37/37 旧路由覆盖、11/11 原图摘要与正文引用；旧页映射和独立补写分开计数。

初查复查脚本与逐页提取结果仍位于 `cache/java-inventory-20261202/extract.mjs` 和 `cache/java-inventory-20261202/source-inventory.json`，其中初查时的 migrated 字段不代表本轮状态。本轮来源与顺序以 [source-map.json](java-migration/source-map.json) 为准；示例、内容、56 张封面、生产构建与浏览器验收均已通过，结果见 [Java 与 Maven 迁移记录](java-migration.md)。
