---
title: Java 19 新特性
image: ./images/java-19-cover.webp
published: 2026-12-02
description: 用按预期元素数创建的集合统计库存，辨清容量与大小，并了解虚拟线程等特性的首次预览状态。
tags: [Java, Java 19, HashMap]
category: Java
slug: java/java-19
series: Java 版本新特性
seriesOrder: 12
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-19.html
---

知道即将放入多少条数据时，常会预先设置 HashMap 容量。不过 `new HashMap<>(n)` 的参数表示初始容量，并不直接表示“预计保存 n 个映射”；负载因子会影响何时扩容。Java 19 新增按预期映射数创建集合的工厂方法，让这个意图更直接。

Java 19 也是虚拟线程等现代能力的重要试验版本，但其中多项尚未定稿。本篇先用正式小 API 写一个完整库存统计，再列清本版的预览和孵化边界。

## 完整示例：按预期数量创建计数表

保存为 `StockCount.java`：

```java
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.TreeMap;

public class StockCount {
    public static void main(String[] args) {
        List<String> deliveries = List.of("tea", "cake", "tea");
        HashMap<String, Integer> counts = HashMap.newHashMap(deliveries.size());
        HashSet<String> kinds = HashSet.newHashSet(deliveries.size());
        for (String item : deliveries) {
            counts.merge(item, 1, Integer::sum);
            kinds.add(item);
        }
        System.out.println(new TreeMap<>(counts));
        System.out.println(kinds.size());
    }
}
```

编译与运行：

```bash
javac -encoding UTF-8 --release 19 StockCount.java
java StockCount
```

输出：

```text
{cake=1, tea=2}
2
```

工厂方法接收预期条目数，替调用者考虑默认负载因子；它不会预先创建三个键，`size()` 仍从零开始。输入有三条记录但只有两种商品，所以最后只有两个映射。示例用 `TreeMap` 排序输出，避免把 HashMap 的偶然迭代顺序当成规范。

## 容量、大小和约束各是什么

预分配是性能意图，不是业务上限。后面继续 `put` 新键时，HashMap 仍可增长；需要限制商品种类时，应另外编写业务校验。负数的预期大小会被拒绝，不能把未校验的外部数字直接当成可靠的容量提示。

过度预估也有成本。较大的内部表可能增加内存占用和遍历代价，实际条目远少于估计时尤其明显。优先使用可信的规模信息，再以实际数据测量；不要为了“绝不扩容”无条件分配极大集合。

同版还为 `LinkedHashMap`、`LinkedHashSet` 提供相应工厂，适合需要保留遇到顺序的场景。这些集合都不是并发容器；预估容量不会让多个线程同时修改它们变得安全。共享计数应选择同步策略或并发集合，并明确复合操作的原子性。

`merge` 在本例中将缺失键初始化为 1，已有键则执行 `Integer::sum`。对于更大的计数范围应考虑 long 或溢出策略。把容量选对和把统计业务做对是两件分别需要验证的事。

## Locale 与其他正式 API

`Locale.of` 在 Java 19 提供静态工厂，用于构造语言地区对象。地区标识会影响数字、日期和文本处理，面向交换格式的代码应明确选择 Locale，避免开发机默认设置渗入数据协议。需要解析 BCP 47 标签时仍可考虑 `forLanguageTag`。

`Future` 也增加了观察任务状态、取得已完成结果等便利操作，适合在已经明确完成条件的流程里减少样板。状态观察并不替代任务间同步，也不应把一次状态读取当成之后永远不变的承诺；异常和取消仍要各自处理。

## 本版重点试验功能

| 功能 | Java 19 状态 | 后续正式边界 |
| --- | --- | --- |
| 虚拟线程 | 首次预览 | Java 21 正式 |
| record patterns | 首次预览 | Java 21 正式 |
| switch 模式匹配 | 继续预览 | Java 21 正式 |
| Foreign Function & Memory API | 首次预览 | Java 22 正式 |
| Structured Concurrency | 首次孵化 | 截至 Java 24 仍为预览 |
| Vector API | 第四次孵化 | 截至 Java 24 仍为孵化 |

预览和孵化意味着设计可能改变。若要复现 Java 19 的虚拟线程试验，需要保留相应 JDK，并按该版文档启用编译、运行参数。Java 24 的最终虚拟线程 API 或第四预览结构化并发，不能冒充 Java 19 的原接口。

主例完全不依赖这些试验功能，所以能在较新 JDK 中用 `--release 19` 编译。这个选项验证目标平台公开 API，却不会恢复旧预览；运行时仍是你实际执行的 `java`。

## 统计代码还要检查哪些边界

本例的计数对象是商品名称字符串，空白和大小写不同会成为不同键。若业务要求合并 `tea` 与 `Tea`，应在计数前按明确规则规范化；若它们是不同的商品编码，则不能因为看起来相似而合并。键的语义比容量估算更先决定结果是否正确。

当输入很大时，也应先判断是否真需要把每个唯一键都保留在内存里。有限商品字典适合 Map；无界日志中的任意标识可能让集合持续增长，需要分批处理、窗口统计或外部存储。预估构造器只减少部分扩容成本，不会改变空间复杂度。

若把循环改成并行流，不可直接让多个任务同时更新同一个 HashMap。可以选择合适的并发收集器，或让各分区各自统计后再合并；合并函数还必须满足对应执行模型。仅仅把 merge 放进 Lambda，不会赋予 HashMap 线程安全。

可以围绕业务结果构造几组小输入验证：空清单得到空表，重复商品累计，多个不同商品分别计数，不合法名称按约定拒绝。无需检测内部桶数，因为它不是这个程序对调用方的输出契约；需要性能验证时再用代表性负载测量。

这些边界确认后，再根据可靠规模选择工厂参数。新方法让代码表达“预计多少条目”，而清晰的输入和结果约束让这段代码真正可维护。

## 升级检查怎么安排

从既有正式 API 升到 19 时，先检查构建工具、字节码处理库和监控 agent 是否识别 class 文件版本，再运行服务启动与关键任务。如果应用此前使用了 17 或 18 的预览特性，需要单独检查该轮语法变化，不能只换 JDK 路径。

从试验走向稳定时，应按最终版重新编译并执行。尤其虚拟线程、FFM 和结构化并发涉及线程生命周期、资源关闭与本机访问边界，不能只凭一个演示成功就推断所有服务负载都适用。

参阅 [Java 19 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-19.html)、[Java 19 HashMap API](https://docs.oracle.com/en/java/javase/19/docs/api/java.base/java/util/HashMap.html#newHashMap(int)) 与 [Java 19 Locale API](https://docs.oracle.com/en/java/javase/19/docs/api/java.base/java/util/Locale.html)。源码：[StockCount.java](/lueurs-sous-la-pluie/examples/java/features/java-19/StockCount.java)。
