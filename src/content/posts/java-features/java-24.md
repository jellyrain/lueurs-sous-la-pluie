---
title: Java 24 新特性
image: ./images/java-24-cover.webp
published: 2026-12-02
description: 用正式 Gatherers 组织流窗口，用 Class-File API 读取字节码，并区分虚拟线程改进、第四轮并发预览与升级断点。
tags: [Java, Java 24, Gatherers, Class-File API]
category: Java
slug: java/java-24
series: Java 版本新特性
seriesOrder: 17
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-24.html
---

把数据流每三个元素分一组，或者为每个输入保留累计结果，过去常需要先收集到列表再写循环。Java 24 正式提供 Stream Gatherers，让这些有状态的中间转换直接接入流管道。同版正式的 Class-File API 则为字节码工具提供标准解析与生成接口。

本文以 JDK 24 为固定边界，不将后续版本的状态倒填进来。主示例都是正式能力；Scoped Values、结构化并发等试验功能另列，并给出匹配 Java 24 的参数。

## 正式 Gatherers：分批和累计

保存为 `WindowReport.java`：

```java
import java.util.List;
import java.util.stream.Gatherers;

public class WindowReport {
    public static void main(String[] args) {
        List<Integer> readings = List.of(2, 4, 6, 8, 10);
        var batches = readings.stream()
                .gather(Gatherers.windowFixed(3)).toList();
        System.out.println(batches);
        var totals = readings.stream()
                .gather(Gatherers.scan(() -> 0, Integer::sum)).toList();
        System.out.println(totals);
    }
}
```

使用 JDK 24 编译运行：

```bash
javac -encoding UTF-8 --release 24 WindowReport.java
java WindowReport
```

输出：

```text
[[2, 4, 6], [8, 10]]
[2, 6, 12, 20, 30]
```

`windowFixed(3)` 每三个元素产生一个列表，最后不足三个的窗口仍保留。窗口自身不可修改。`scan` 为每个输入产生一个累计值，初始值 `0` 参与计算但不作为额外首项输出。主例没有预览提示或开关，因为 Gatherers 在 **Java 24 已正式**。

`gather` 是中间操作，末尾的 `toList` 才触发管道求值。Collector 主要描述终止收集，Gatherer 描述可以继续接其他操作的中间转换，它们的角色不同。`windowSliding` 生成重叠窗口；`fold` 适合按顺序折叠；`mapConcurrent` 以受控并发执行映射并保持结果遇到顺序。

窗口可能占用额外内存，选择大小时要考虑输入规模。并发映射的上限也不等于远程系统一定承受得住；仍应按连接池、速率和超时约束设计。Gatherer 接口还允许自定义状态、集成器、合并器与收尾过程，但只有确实需要新中间语义时才值得自定义。

## 正式 Class-File API：不加载类也能检查

保存为 `ClassFileInspector.java`：

```java
import java.lang.classfile.ClassFile;
import java.nio.file.Files;
import java.nio.file.Path;

public class ClassFileInspector {
    public static void main(String[] args) throws Exception {
        var model = ClassFile.of().parse(
                Files.readAllBytes(Path.of("ClassFileInspector.class")));
        System.out.println(model.thisClass().asInternalName());
        model.methods().stream()
                .filter(method -> method.methodName().equalsString("main"))
                .forEach(method -> System.out.println(method.methodName().stringValue()));
    }
}
```

在源码所在目录执行：

```bash
javac -encoding UTF-8 --release 24 ClassFileInspector.java
java ClassFileInspector
```

输出：

```text
ClassFileInspector
main
```

程序读取磁盘上的 class 字节并解析模型，没有用 `Class.forName` 加载目标类。`thisClass` 返回 class 文件中的内部名称，方法模型可继续检查描述符、标志和代码元素。正式 API 位于 `java.lang.classfile`，在 22、23 的预览经历已经结束。

它还支持生成、转换 class 文件，但不等于自动证明转换后的业务行为正确。生成字节码后仍应验证、加载并执行相应路径；处理外部文件也要限制输入规模，并准备拒绝无效格式。

## 虚拟线程：改进 synchronized 阻塞

虚拟线程在 Java 21 已正式。Java 24 的重点是让虚拟线程在 `synchronized` 中阻塞时也能释放载体线程，减少由监视器导致的 pinning。不能写成“24 才提供虚拟线程”，也不能推论所有 pinning 都已消失，本机方法或 foreign function 场景仍需分别分析。

锁仍用于保护共享状态，不能因调度改进就删除必要同步。应用并发度仍受数据库、远程服务和 CPU 限制。升级时可保留业务锁语义，再用实际负载、线程诊断和延迟数据判断是否改善。

## 第四次预览：作用域值与结构化并发

下面是独立的 **Java 24 预览示例**，不属于上面两个正式例子的依赖。保存为 `PreviewContext.java`：

```java
import java.lang.ScopedValue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.StructuredTaskScope;

public class PreviewContext {
    private static final ScopedValue<String> REQUEST = ScopedValue.newInstance();

    public static void main(String[] args) {
        ScopedValue.where(REQUEST, "req-7").run(() -> {
            try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
                var item = scope.fork(() -> REQUEST.get() + ":tea");
                var count = scope.fork(() -> 2);
                scope.join().throwIfFailed();
                System.out.println(item.get() + " x " + count.get());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(exception);
            } catch (ExecutionException exception) {
                throw new RuntimeException(exception);
            }
        });
    }
}
```

必须使用 JDK 24，并同时启用编译与运行预览：

```bash
javac -encoding UTF-8 --enable-preview --release 24 PreviewContext.java
java --enable-preview PreviewContext
```

除编译器的预览提示外，程序输出：

```text
req-7:tea x 2
```

作用域绑定只在 `run` 的动态范围中有效；结构化任务在同一任务作用域中继承上下文，父任务 join 后读取子任务结果。`ShutdownOnFailure` 提供失败时取消其他任务的策略，真实业务还要定义超时、中断和错误转换。预览设计仍可变化，不能拿后续版 `StructuredTaskScope` 的创建方法混用。

## 先验证稳定路径，再试预览路径

升级到 24 的项目，可以先只使用正式 API 编译运行，把依赖、本机库、agent 和构建工具的问题逐项排除，再在独立模块中试验预览。这样每个预览调用都有明确版本和参数，后续更新时容易定位需要重新审查的范围。

Gatherers 的验证可以从空输入、单项、恰好一个窗口和不足窗口的尾批开始。Class-File 工具则要检查目标文件是否存在、格式是否有效，以及解析后的信息是否符合预期。若开始做字节码转换，还应运行转换后的程序，不能把“成功生成字节数组”当成最终正确性证明。

并发预览要额外验证失败和取消。一个子任务失败后，其他任务是否按策略结束；父线程被中断时，调用方能否收到明确结果；作用域关闭之后，有没有工作或资源继续存活。这些行为比示例成功打印一行更能说明结构是否满足业务需要。

无论采用正式还是预览能力，都应记录编译器、运行时与实际参数。`--release`、预览开关和模块启用解决不同问题；把整条命令保存在项目配置里，才能让团队与部署环境得到可重复的结果。

## 状态表与升级断点

| 功能 | 截至 Java 24 的状态 |
| --- | --- |
| Stream Gatherers、Class-File API | 正式 |
| ML-KEM、ML-DSA 实现 | 正式 |
| Scoped Values、Structured Concurrency | 第四次预览 |
| 基本类型模式、模块导入 | 第二次预览 |
| 灵活构造器体 | 第三次预览 |
| 简化源文件与实例 main | 第四次预览 |
| KDF API | 首次预览 |
| Vector API | 第九次孵化 |
| 紧凑对象头、分代 Shenandoah | 实验功能 |
| String Templates | 23 已撤回，24 不提供 |

Java 24 没有新的最终定稿语言特性。实验对象布局不是所有 JVM 的默认布局，GC 是否包含在发行版中也需要单独确认。AOT 类加载与链接、G1 屏障后期展开等运行时改进，应结合部署与负载测量。

Security Manager 在 24 永久禁用，不能靠启动参数恢复；这不代表所有相关 API 已全部删除。非分代 ZGC 被移除，ZGC 内部只保留分代模式，也不意味着默认 GC 变成 ZGC。

JNI 的本机访问开始纳入告警，按所属模块配置 `--enable-native-access`；默认告警不等于彻底禁止 JNI。Unsafe 内存访问方法首次使用会发出运行时警告，应推动依赖采用 VarHandle 或 FFM。升级还应保留 23 起显式配置注解处理器的要求，验证监控 agent 和本机库，不把所有变化归结为一个编译开关。

参阅 [Java 24 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-24.html)、[Gatherers API](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/stream/Gatherers.html)、[ClassFile API](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/lang/classfile/ClassFile.html)、[虚拟线程指南](https://docs.oracle.com/en/java/javase/24/core/virtual-threads.html) 和 [Java 24 预览 API 清单](https://docs.oracle.com/en/java/javase/24/docs/api/preview-list.html)。源码：[WindowReport.java](/lueurs-sous-la-pluie/examples/java/features/java-24/WindowReport.java)、[ClassFileInspector.java](/lueurs-sous-la-pluie/examples/java/features/java-24/ClassFileInspector.java)、[PreviewContext.java](/lueurs-sous-la-pluie/examples/java/features/java-24/PreviewContext.java)。
