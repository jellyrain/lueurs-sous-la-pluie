---
title: Java 22 新特性
image: ./images/java-22-cover.webp
published: 2026-12-02
description: 用正式 FFM API 分配和访问堆外整数，明确 Arena 生命周期，并认识未命名变量、多源文件运行与本版预览。
tags: [Java, Java 22, FFM, 内存]
category: Java
slug: java/java-22
series: Java 版本新特性
seriesOrder: 15
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-22.html
---

与本机库交换数据时，常需要一块布局明确、生命周期可控制的内存。Java 22 正式定稿 Foreign Function & Memory API，放在 `java.lang.foreign` 中，提供内存段、布局、Arena 和函数链接等能力。

先不调用任何系统动态库，也能用标准 API 学会最重要的内存访问规则。下面创建三个本机整数、读取总和，并让 Arena 在作用域结束时释放内存。主例全是正式 API，不需要预览开关。

## 完整示例：管理一段堆外整数

保存为 `NativeScores.java`：

```java
import java.lang.foreign.Arena;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.ValueLayout;

public class NativeScores {
    public static void main(String[] args) {
        try (Arena arena = Arena.ofConfined()) {
            MemorySegment scores = arena.allocate(ValueLayout.JAVA_INT, 3);
            scores.setAtIndex(ValueLayout.JAVA_INT, 0, 10);
            scores.setAtIndex(ValueLayout.JAVA_INT, 1, 20);
            scores.setAtIndex(ValueLayout.JAVA_INT, 2, 30);
            int total = 0;
            for (int index = 0; index < 3; index++) {
                total += scores.getAtIndex(ValueLayout.JAVA_INT, index);
            }
            System.out.println(total);
            System.out.println(scores.getAtIndex(ValueLayout.JAVA_INT, 1));
        }
    }
}
```

编译与运行：

```bash
javac -encoding UTF-8 --release 22 NativeScores.java
java NativeScores
```

输出：

```text
60
20
```

`JAVA_INT` 表达整数大小、对齐与本机字节序。`setAtIndex`、`getAtIndex` 接收元素下标，和按字节偏移访问的方法不同。分配三个整数不等于三个字节，不能把这两种单位混用。

## Arena 定义资源寿命

`Arena.ofConfined()` 创建受限于当前线程的作用域，在 close 后释放其管理的本机内存。关联内存段即使还有 Java 引用，生命周期也已经结束；继续访问会失败。不要把 `scores` 保存到全局变量，随后假定 try 块结束后仍能使用。

跨线程共享需要选择合适 Arena，并同时设计线程同步。共享内存的可访问性与数据竞争是两个问题：允许另一个线程访问，并不自动让复合读写具有原子性。内存布局还要匹配目标 ABI，Java 的 `long` 与 C 的 `long` 不能脱离平台直接画等号。

这里的边界、对齐、线程和生命周期检查比手写裸地址更可控，但 FFM 不会让任意本机调用变得没有风险。把错误签名交给本机函数，仍可能破坏进程。调用真实动态库前，应先确认函数声明、平台、内存所有权与错误处理。

本例只有受管理分配与读写，不调用受限的本机链接操作，因此不需要 `--enable-native-access`。当使用 Linker 等受限能力时，应按所属模块授予本机访问；Java 24 还把 JNI 纳入相关告警机制。不要为了一个纯内存例子无条件添加宽泛授权参数。

## 未命名变量与模式正式交付

Java 22 允许用单独的 `_` 表示某些必须声明、但不需要名字的局部变量或模式变量，例如不使用的 catch 参数、循环变量或模式组件。它明确表达“这里不用这个值”，不会创建一个之后可以读取的普通变量。

这个能力从 Java 21 的预览转为正式，但适用位置受语法限制，不能把所有无用字段、方法参数都机械替换为 `_`。如果某个值虽然不读取，却参与资源管理或匹配结构，仍要保留正确的类型和作用域。良好的命名继续适合那些确实承载业务含义的变量。

## 工具、GC 与试验范围

Java 启动器在本版支持直接运行涉及多个源文件的程序，延续了 11 的单源文件能力。它方便试验小项目，但项目依赖、注解处理与可重复构建仍应有明确流程。不要把“可以直接运行源码”当成不再需要构建管理。

G1 region pinning 改善涉及 JNI 关键区域时的回收行为。它讨论的是 GC 区域固定，与虚拟线程的载体 pinning 属于不同机制，不能因同样出现 pinning 一词就混为一个特性。

| 功能 | Java 22 状态 |
| --- | --- |
| FFM、未命名变量与模式 | 正式 |
| Stream Gatherers、Class-File API | 首次预览 |
| String Templates | 第二次预览 |
| 灵活构造器体 | 首次预览 |
| Scoped Values、Structured Concurrency | 第二次预览 |
| Vector API | 第七次孵化 |

## 从内存布局推导访问方式

本例中每个元素布局相同，因此可以按整数下标访问。对本机结构体，应先用 MemoryLayout 描述字段、填充与序列顺序，再计算偏移；不能假定把几个 Java 字段连在一起就等于 C 编译器的布局。平台对齐和 ABI 可能影响大小与地址。

跨进程文件格式还需要固定字节序。`JAVA_INT` 使用本机字节序，适合与本机布局协作；如果协议指定大端或小端，应使用相应布局配置并覆盖读写测试。能在一台机器正确读取，不代表字节序不同的平台也相同。

选择 Arena 时，还要判断内存是谁释放。由 Arena 分配的内存适合由它关闭；本机库返回的地址可能需要调用库自己的释放函数。所有权不清时，重复释放和泄漏都可能出现。不要仅因为包装成 MemorySegment 就认为所有资源都会由 GC 自动解决。

如果目标只是普通 Java 数组计算，堆外内存未必更简单或更快。需要本机互操作、明确大块内存布局或特定生命周期时再引入，才能让额外的作用域和访问规则有实际价值。先选最简单正确的表示，再根据测量决定是否更换。

测试至少覆盖第一个与最后一个合法元素、越界、关闭后访问和线程限制。FFM 会在这些受管理操作中检查边界，但具体本机函数签名仍由调用者负责，不能拿受管理读写的安全性概括所有本机互操作。

## 升级事项

此前孵化或预览 FFM 的包名、方法与生命周期模型曾发生变化，迁到 22 应以正式 API 重新编译和审查。`sun.misc.Unsafe` 内存访问的替代规划，可按用途区分：字段与数组访问考虑 VarHandle，外部内存考虑 FFM。

Gatherers 和 Class-File API 在 Java 24 才正式；String Templates 在 Java 23 撤回。升级使用这些预览的项目时，不能只删掉编译开关，需要检查功能是否定稿、调整或撤回，并运行实际接口路径。

参阅 [Java 22 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-22.html)、[Java 22 FFM API](https://docs.oracle.com/en/java/javase/22/docs/api/java.base/java/lang/foreign/package-summary.html) 与 [语言变化表](https://docs.oracle.com/en/java/javase/24/language/java-language-changes-release.html)。源码：[NativeScores.java](/lueurs-sous-la-pluie/examples/java/features/java-22/NativeScores.java)。
