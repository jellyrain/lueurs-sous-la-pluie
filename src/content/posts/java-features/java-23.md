---
title: Java 23 新特性
image: ./images/java-23-cover.webp
published: 2026-12-02
description: 用 Markdown 文档注释生成 Javadoc，确认注解处理器显式配置要求，并检查 ZGC 与撤回预览功能。
tags: [Java, Java 23, Javadoc]
category: Java
slug: java/java-23
series: Java 版本新特性
seriesOrder: 16
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-23.html
---

为一个工具类写使用说明时，传统 Javadoc 里的段落标签和列表标签容易打断阅读。Java 23 的标准文档工具支持 Markdown 文档注释，可以用 `///` 行注释表达段落、列表、行内代码与链接，让源码中的说明更接近日常写作。

它是本版正式工具能力，不是语言预览。Java 编译器仍把注释当作注释，真正解释 Markdown 的是 Javadoc 工具；因此只编译成功，还不能证明文档排版也正确。

## 完整示例：同时生成程序和文档

保存为 `Greeting.java`：

```java
/// A small greeting utility.
///
/// Usage:
///
/// - Pass a non-empty name to [#message(String)].
/// - Print the returned text.
public class Greeting {
    private Greeting() {}

    /// Creates a greeting for `name`.
    ///
    /// @param name the name to display
    /// @return a greeting without a trailing newline
    public static String message(String name) {
        return "Hello, " + name;
    }

    /// Runs the example.
    /// @param args unused command-line arguments
    public static void main(String[] args) {
        System.out.println(message("Java 23"));
    }
}
```

使用 JDK 23 或更高版本的工具：

```bash
javac -encoding UTF-8 --release 23 Greeting.java
java Greeting
javadoc -encoding UTF-8 -d api-docs Greeting.java
```

程序输出：

```text
Hello, Java 23
```

最后一条命令在 `api-docs` 下生成 HTML。打开 `api-docs/Greeting.html`，应看到类说明中的 Usage 列表，以及指向 `message(String)` 的链接。工具可能另外报告文档完整性警告，这与程序的标准输出分开看。源码：[Greeting.java](/lueurs-sous-la-pluie/examples/java/features/java-23/Greeting.java)。

## 文档注释怎么写才有用

相邻 `///` 行组成一段文档注释，空行写成单独的 `///`。行内代码用反引号，列表和段落遵守工具支持的 Markdown 规则；链接 Java 元素时可以使用 Javadoc 的引用形式，例如本例的 `[#message(String)]`，而不是猜测生成页面的锚点。

`@param`、`@return` 等块标签仍然有用，负责说明 API 契约。Markdown 只改善内容书写，不替代参数范围、异常条件、线程安全和资源所有权说明。若方法拒绝空值或空字符串，文档与实现也应该同步表达，不能只说一句“创建问候”。本例刻意只示范文档结构，没有额外校验策略。

文档示例应该能复制运行。生成 HTML 时要检查链接、列表和代码块，改动 public API 后也应重新生成。由 Java 24 工具处理这个注释，证明的是该工具仍支持这项正式能力；`javac --release 23` 只约束代码平台，不能让 Javadoc 工具自动退回 Java 23 的全部实现细节。

## 注解处理器不再默认自动发现执行

Java 23 对 `javac` 注解处理的默认行为作出重要调整：只有显式配置或请求时才执行注解处理，不再仅因 class path 上碰巧发现处理器就自动运行。

依赖生成代码的项目，升级后可能出现找不到映射实现、字段或方法等编译错误。应在 Maven、Gradle 或实际构建配置中明确声明所需处理器和路径，或按工具文档显式启用处理；不要把所有生成代码缺失都误判成业务源码错误。

直接使用 `javac` 时，`-processor`、处理器路径或 `-proc:full` 等方式会影响执行选择，具体应与构建目标一致。显式声明也让审查者知道编译期间会运行哪些代码。本文没有注解处理器，因此不会受到这个默认变化影响。

## GC、Unsafe 与地区数据

ZGC 在 Java 23 默认采用分代模式。这句话说的是选择 ZGC 之后的内部模式，不意味着 Java 全平台默认 GC 改成 ZGC。若监控、参数或容量规划依赖非分代模式，需要在升级时重新测量；Java 24 会移除非分代 ZGC。

`sun.misc.Unsafe` 的内存访问方法在 23 弃用待删除，不能概括为整个类已经删掉。应识别依赖究竟使用字段访问、数组访问还是外部内存，再评估 VarHandle 或 FFM。旧的 COMPAT Locale provider 也被移除，依赖历史日期、货币与地区展示的测试需要核对 CLDR 结果。

## 让源码说明与生成页面一起接受检查

文档首先应该说明调用者需要知道的契约，然后再选择排版。列表适合列步骤或条件，代码块适合展示完整调用；如果只是把实现逐行翻译成文字，即使排版清楚，也不能回答何时使用、失败会怎样和谁负责资源关闭。

传统 `/** ... */` 注释仍然支持，不必一次性改写整个代码库。同一项目可以先在新 API 或需要整理的说明中采用 Markdown，并保持统一的文档构建参数。转换已有注释时，要检查原来的 HTML、引用和标签在新写法下是否仍然正确。

本例使用私有构造器，表示这个工具类只提供静态操作，避免暴露没有用途的默认公共构造器。生成文档时，能够顺便发现这类意外公开的 API；因此检查结果不只是看 Markdown 是否好看，也应看公开成员是否符合设计。

注解处理同样需要从最终产物验证。处理器配置写入构建后，检查生成源码是否出现、是否被编译和打包，而不只是构建日志有没有处理器名称。清理后完整构建还可避免旧生成文件掩盖缺失配置。

把工具输出纳入日常检查，可以更早发现 JDK 升级带来的默认行为变化。对单个小示例，一次清晰的生成和检查已经足够；对大型项目，则应让发布流水线使用固定配置生成文档与生成源码。

## 预览与撤回功能

基本类型模式和模块导入在 Java 23 首次预览；Gatherers、Class-File API 是第二次预览；Scoped Values、Structured Concurrency 是第三次预览，Vector 为第八次孵化。它们不会因为教程标题写了“新特性”就自动成为稳定接口。

String Templates 在 Java 21、22 曾预览，但在 **Java 23 撤回**，本版不交付。迁移曾使用 `STR` 模板的试验代码，应改回正式字符串处理或其他模板方案。文本块和 `String.formatted` 仍是正式能力，但它们与被撤回的语法不是一回事。

升级检查可以从显式注解处理、Javadoc 输出、GC 参数和本机访问依赖开始；使用过预览的项目，再逐项核对语法与 API 是否仍然存在。不要用全局打开所有开关来掩盖具体变化。

参阅 [Java 23 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-23.html)、[Java 23 发布说明](https://www.oracle.com/java/technologies/javase/23-relnote-issues.html) 与 [JEP 467：Markdown 文档注释](https://openjdk.org/jeps/467)。
