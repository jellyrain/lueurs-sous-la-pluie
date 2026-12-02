---
title: Java 21 新特性
image: ./images/java-21-cover.webp
published: 2026-12-02
description: 用正式虚拟线程并发处理订单，以 record patterns 和模式 switch 读取结果，并体验有序集合统一接口。
tags: [Java, Java 21, 虚拟线程, 模式匹配]
category: Java
slug: java/java-21
series: Java 版本新特性
seriesOrder: 14
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-21.html
---

同时等待多个网络或数据库响应时，代码往往希望保持顺序直观的阻塞写法，却又不想为每个等待任务占用昂贵的平台线程。Java 21 正式提供虚拟线程，让这种任务可以采用“一任务一线程”的结构。同版正式定稿的模式匹配与有序集合 API，则帮助整理输入和结果。

虚拟线程主要改善大量等待任务的扩展性，不会让 CPU 密集计算自动变快。下面先用不访问外部服务的小例子观察线程类型和结果顺序。

## 完整示例：提交任务，再按顺序读取

保存为 `VirtualOrders.java`：

```java
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class VirtualOrders {
    record Order(String item, int quantity) {}

    static String label(Object value) {
        return switch (value) {
            case Order(String item, int quantity) -> item + " x " + quantity;
            case null -> "missing";
            default -> "unsupported";
        };
    }

    public static void main(String[] args) throws Exception {
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            System.out.println(executor.submit(
                    () -> Thread.currentThread().isVirtual()).get());
            List<Future<String>> tasks = new ArrayList<>();
            for (int id = 1; id <= 3; id++) {
                int number = id;
                tasks.add(executor.submit(() -> {
                    Thread.sleep(10);
                    return "order-" + number;
                }));
            }
            List<String> results = new ArrayList<>();
            for (Future<String> task : tasks) {
                results.add(task.get());
            }
            System.out.println(results);
        }
        var queue = new LinkedHashSet<String>();
        queue.addFirst("first");
        queue.addLast("last");
        System.out.println(queue);
        System.out.println(label(new Order("tea", 2)));
    }
}
```

编译与运行：

```bash
javac -encoding UTF-8 --release 21 VirtualOrders.java
java VirtualOrders
```

输出：

```text
true
[order-1, order-2, order-3]
[first, last]
tea x 2
```

任务可以以任意顺序完成，打印顺序却由 `tasks` 列表中的读取顺序决定。try-with-resources 在退出时关闭执行器并等待已提交任务完成。这个几毫秒等待只是模拟阻塞，没有测量吞吐或证明更快。

## 虚拟线程需要什么资源边界

虚拟线程由 JDK 调度到载体平台线程。许多阻塞操作可以在等待时卸载虚拟线程，让载体执行其他任务；这正是大量 I/O 等待场景的价值。CPU 计算始终需要实际 CPU 时间，并不会因为线程更容易创建而变快。

`newVirtualThreadPerTaskExecutor` 为每个任务创建线程，不是传统固定大小线程池。数据库连接数、远程接口并发数仍然有限；可以用连接池、信号量或入口限流控制下游，不要用平台线程池大小当作唯一保护。

在 Java 21 中，虚拟线程在 `synchronized` 内执行某些阻塞操作可能发生 pinning，使载体不能释放。Java 24 改善了监视器相关的这种情况；本机调用等场景仍需区分。不要把 24 的改进当成 21 已有行为，也不要为了所有代码都“虚拟化”而无条件替换锁。

## record patterns 和模式 switch

`case Order(String item, int quantity)` 同时检查类型和解构组件，避免先强转再逐个取值。record patterns 依赖 record 的组件模型，不能任意解构普通 JavaBean。类型模式 switch 也在 21 正式，可以针对不同类型处理分支。

模式分支需要考虑覆盖关系：宽泛类型放在前面可能支配后面的具体类型，编译器会拒绝不可达分支。`when` 可以给模式加守卫。`null` 也有显式处理方式，示例写 `case null` 表明缺失输入的业务结果；不要把 `default` 当成自动处理 null 的保证。

## Sequenced Collections 和其他正式变化

`SequencedCollection`、`SequencedSet`、`SequencedMap` 为有明确遇到顺序的集合提供统一首尾访问与反向视图，例如 `getFirst`、`getLast`、`reversed`。示例对 `LinkedHashSet` 使用 `addFirst`、`addLast` 调整位置；并非所有有序集合都允许这样插入，排序集合受自身排序规则约束。

`reversed()` 是反向视图，不应当作独立快照。修改底层集合可能反映到视图，是否支持修改取决于原集合契约。KEM API 也在本版正式，为密钥封装机制提供接口；具体算法可用性仍需查询安全提供者。

## 定义失败、取消和结果顺序

示例按提交顺序调用 get，所以一个较慢的首任务会阻挡后续结果的读取，即使后面的任务已经完成。若业务要尽快处理最先完成的结果，可考虑完成服务等结构；如果输出必须保持原顺序，等待就可能是有意选择。任务调度顺序与业务结果顺序应分开设计。

某个 Future 失败时，get 会抛异常，其他已提交任务不会因此自动全部取消。执行器的 close 负责生命周期收尾，也不等于业务上的“一项失败立即撤回所有工作”。需要这种策略时，应明确取消任务、处理中断与部分结果；结构化并发正在探索更统一的表达，但在本版仍为预览。

ThreadLocal 在虚拟线程中仍可使用，不过海量线程里每线程缓存大对象可能迅速放大内存占用。过去为了复用平台线程而放进去的数据库连接或昂贵缓存，需要重新评估；线程便宜不意味着挂在每个线程上的资源也便宜。

对外部服务应同时设置时间预算和并发上限。三个任务的演示没有这些压力，但生产场景不能只提交更多任务来追赶积压，否则会把等待搬到数据库或远程系统。可在受限资源入口使用信号量，并用 finally 保证许可归还。

验证虚拟线程改造时，关注同等负载下的吞吐、延迟、载体占用和内存；同时检查取消后是否还有工作继续运行。只看到 `isVirtual()` 为 true，只能证明线程类型，无法证明资源策略已经合适。

## 预览、GC 和升级事项

Scoped Values 与 Structured Concurrency 在 21 转为预览，FFM 是第三次预览，String Templates、未命名模式变量和简化入口也仍为预览；Vector 为第六次孵化。它们均不属于本文主例的正式依赖。String Templates 后来在 23 撤回，不能把它当成会一直保留的语法。

分代 ZGC 在 21 交付，但当时不是 ZGC 的默认模式，更不代表它是所有应用默认 GC。动态加载 agent 开始发出警告，和启动时 `-javaagent` 的行为需要分开判断。升级时核对监控工具、连接池与上下文传递，尤其避免在海量虚拟线程中为每线程缓存昂贵资源。

参阅 [Java 21 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-21.html)、[Java 21 虚拟线程指南](https://docs.oracle.com/en/java/javase/21/core/virtual-threads.html) 与 [Java 21 语言变化](https://docs.oracle.com/en/java/javase/21/language/java-language-changes.html)。源码：[VirtualOrders.java](/lueurs-sous-la-pluie/examples/java/features/java-21/VirtualOrders.java)。
