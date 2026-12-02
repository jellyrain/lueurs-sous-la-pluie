---
title: Java 9 新特性
image: ./images/java-9-cover.webp
published: 2026-12-02
description: 用不可修改集合表达固定配置，理解模块边界、JShell、运行时镜像与 Java 8 升级断点。
tags: [Java, Java 9, JPMS]
category: Java
slug: java/java-9
series: Java 版本新特性
seriesOrder: 2
showLicense: false
sourceLink: https://docs.oracle.com/javase/9/whatsnew/toc.htm
---

一份菜单配置经常只在启动时定义，后续业务只读。Java 8 通常先构造集合，再包一层不可修改视图。Java 9 的集合工厂方法可以直接表达这个意图；与此同时，模块系统开始把“哪些包可被访问”变成显式边界。

本篇先运行一个不需要构建工具的集合例子，再把应用升级到模块化 JDK 时最容易遇到的变化串起来。所有主示例使用 Java 9 正式能力。

## 用集合工厂定义固定数据

保存为 `CollectionDemo.java`：

```java
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class CollectionDemo {
    public static void main(String[] args) {
        List<String> menu = List.of("tea", "cake");
        Map<String, Integer> prices = Map.of("tea", 1, "cake", 2);
        System.out.println(menu);
        System.out.println(new TreeMap<>(prices));
        try {
            List.of("tea", null);
        } catch (NullPointerException exception) {
            System.out.println("List.of rejects null");
        }
        try {
            menu.add("milk");
        } catch (UnsupportedOperationException exception) {
            System.out.println("List.of is unmodifiable");
        }
    }
}
```

在 JDK 9 或更高版本编译；若使用 JDK 24，以下命令也会检查是否误用了 Java 9 以后才有的公开 API：

```bash
javac -encoding UTF-8 --release 9 CollectionDemo.java
java CollectionDemo
```

输出：

```text
[tea, cake]
{cake=2, tea=1}
List.of rejects null
List.of is unmodifiable
```

`List.of`、`Set.of`、`Map.of` 都拒绝 `null`，结果不可增删或替换。`Set.of` 的重复元素、`Map.of` 的重复键会抛异常。Map 最多十个键值对的重载之外，可用 `Map.ofEntries(Map.entry(...))`。示例用 `TreeMap` 排序后输出，因为不能依赖 `Map.of`、`Set.of` 的迭代顺序。

“不可修改”约束集合结构，不会冻结元素对象。把可变订单对象放进去，订单内部字段仍可能变化。需要可修改副本时用 `new ArrayList<>(menu)`；需要不可修改快照的 `List.copyOf` 是 Java 10 的 API，不能在 Java 9 示例中混用。

## 模块把依赖和出口写出来

命名模块用 `module-info.java` 声明自身依赖和公开包：

```java
module com.example.menu {
    requires java.logging;
    exports com.example.menu.api;
}
```

`requires` 表示读取另一个模块，`exports` 允许其他模块正常访问该包中的公开类型。深反射还涉及 `opens`，它与正常类型访问的出口用途不同。`java.base` 隐式可读，通常不必写。

并非所有应用升级后都必须立刻写模块描述符：传统 class path 应用仍可运行，代码属于未命名模块。放到 module path 的无描述符 JAR 可能成为自动模块，依赖命名和访问规则与 class path 不同。先检查库是否使用 JDK 内部包，再决定迁移方式，能避免把依赖整理与运行环境更新混成一次难以定位的变更。

## 语言、API 与工具重点

| 范围 | Java 9 正式变化 | 适用问题 |
| --- | --- | --- |
| 语言 | 接口私有方法、已有资源变量参与 try-with-resources | 在接口内部提取默认方法共用逻辑，简化资源关闭 |
| 流与可选值 | `takeWhile`、`dropWhile`、`ofNullable`、`Optional.stream` | 处理有序前缀或把缺失值接入流 |
| 进程与并发 | `ProcessHandle`、`VarHandle`、Flow 接口 | 观察进程、声明字段访问语义、表达发布订阅协议 |
| 交互工具 | `jshell` | 不写完整类也能试验表达式和 API |
| 交付工具 | `jlink`、多版本 JAR、`javac --release` | 生成所需模块的镜像，为不同 JDK 提供不同实现 |

Flow 提供发布者、订阅者等接口，并不是完整的业务消息中间件。`VarHandle` 是受支持的访问机制，但仍需理解内存顺序。`jshell` 适合试验，正式交付代码仍应保存、编译并检查依赖。

HTTP Client 在这一版还位于孵化模块，API 随后变动。需要稳定 HTTP 教程时，应采用 Java 11 的 `java.net.http`，不要把 Java 9 孵化示例换一个 import 就当作正式版本。

## 遇到访问错误时，先分清所在路径

同一份 JAR 放在 class path 和 module path 上，可能获得不同身份。排查时先打印实际启动命令，确认依赖在哪一条路径上、目标模块叫什么，再看错误涉及普通类型访问还是深反射。只根据包名猜测，容易误把缺失依赖当成封装问题。

“找不到模块”通常先检查 module path 是否包含目标模块以及名称是否正确；“某包未导出”则需要检查提供方的 exports；反射访问私有成员失败，还要检查 opens。临时参数 `--add-exports` 扩展普通访问，`--add-opens` 面向反射，二者用途不同。把参数贴进启动脚本前，应记录是哪一个库需要它，并把升级该库列为后续动作。

模块边界也不等于一个进程内的强安全沙箱。它主要改善依赖表达和封装；加载了什么外部代码、允许访问哪些系统资源，仍有其他部署与隔离边界。不要把“拆成很多模块”当成天然安全或天然更快。

日常改造可以先选择一个依赖较少的库声明模块，把公开 API 放到明确导出的包里，把实现细节留在内部包。应用整体仍走 class path 时，也能先检查它是否触碰实现包。这样每个模块描述符都对应实际可解释的接口，而不是为了目录整齐把每个包都开放。

最后，用新 JDK 运行旧 class，并不等于已经重新编译到新平台；用新编译器编译，也不等于已经变成命名模块。编译目标、运行时版本与模块身份应分别记录，出现问题时才能逐层定位。

## JVM 与升级时必须检查的变化

模块化运行时不再有 `rt.jar` 和 `tools.jar`；扫描这些固定文件路径的脚本需要更新。应用类加载器也不应被强转成 `URLClassLoader` 来推断实现细节。`jdeps` 可帮助分析依赖，但实际反射路径仍需运行验证。

服务器配置的默认 GC 从 Parallel 改为 G1；统一 JVM 日志使用 `-Xlog` 体系，旧 GC 日志参数需要查对应替代。Compact Strings 改善字符串内部表示，通常不要求业务修改，但不要依赖 `String` 私有字段类型或对象布局。

升级步骤可以从 class path 启动、运行主要业务、检查反射与内部 API 警告开始，再单独推进命名模块。Java 9 的过渡性放宽并不承诺未来一直有效；尤其从 Java 17 开始，`--illegal-access` 不再能作为总开关放开 JDK 内部封装。

参阅 [JDK 9 新功能](https://docs.oracle.com/javase/9/whatsnew/toc.htm)、[集合工厂说明](https://docs.oracle.com/javase/9/core/creating-immutable-lists-sets-and-maps.htm) 和 [从 JDK 8 升级的官方指南](https://docs.oracle.com/en/java/javase/24/migrate/migrating-jdk-8-later-jdk-releases.html)。源码：[CollectionDemo.java](/lueurs-sous-la-pluie/examples/java/features/java-9/CollectionDemo.java)。
