---
title: Java 20 新特性
image: ./images/java-20-cover.webp
published: 2026-12-02
description: 用 AccessFlag 检查反射对象的访问标志，避免手写位掩码，并厘清 Scoped Values 与并发预览的版本状态。
tags: [Java, Java 20, 反射]
category: Java
slug: java/java-20
series: Java 版本新特性
seriesOrder: 13
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-20.html
---

编写小型反射检查器时，经常需要判断一个字段是否 final、一个方法是否可变参数。过去会把 `getModifiers()` 返回的整数交给 `Modifier` 或自己解码。Java 20 引入 `AccessFlag` 及反射对象的 `accessFlags()`，让这些 JVM 标志以枚举集合呈现。

这一版不少热门功能仍在迭代，没有必要把每轮预览当成已稳定的新语法。下面选择本版正式的反射 API 作为可执行主例，再说明预览与孵化功能各自处在哪一步。

## 完整示例：检查字段和方法

保存为 `FlagInspector.java`：

```java
import java.lang.reflect.AccessFlag;
import java.util.Set;

public final class FlagInspector {
    public final int limit = 3;

    static String names(Set<AccessFlag> flags) {
        return flags.stream().map(Enum::name).sorted().toList().toString();
    }

    public static void main(String... args) throws Exception {
        var field = FlagInspector.class.getDeclaredField("limit");
        var method = FlagInspector.class.getDeclaredMethod("main", String[].class);
        System.out.println(names(field.accessFlags()));
        System.out.println(names(method.accessFlags()));
        System.out.println(method.accessFlags().contains(AccessFlag.VARARGS));
    }
}
```

编译与运行：

```bash
javac -encoding UTF-8 --release 20 FlagInspector.java
java FlagInspector
```

输出：

```text
[FINAL, PUBLIC]
[PUBLIC, STATIC, VARARGS]
true
```

`String... args` 编译后的参数类型仍为 `String[]`，所以反射查找时使用 `String[].class`。可变参数的信息单独以 `VARARGS` 标志记录。示例把名称排序后再输出，不依赖集合的遍历顺序。

## JVM 标志不完全等于源码修饰符

某些标志和关键字直接对应，例如 PUBLIC、FINAL；另一些标志由编译器生成，例如 SYNTHETIC 或桥接方法 BRIDGE。反过来，sealed 的信息也不是一个简单的同名访问标志位。工具应按 class 文件和 API 的语义解释，不能机械地从一个枚举集合重建所有源码。

位掩码在不同位置可能重复：同一个数值可以表示字段的 VOLATILE，也可以表示方法的 BRIDGE；另一个位置可以是字段的 TRANSIENT 或方法的 VARARGS。只拿整数脱离上下文解释，容易把标志读错。`AccessFlag.Location` 和对应反射方法保留了这个语义背景。

`accessFlags()` 返回不可修改集合，适合检查和过滤。知道一个方法是 PUBLIC，也不等于可以无条件跨模块调用：声明类可见性、模块读取和包导出、接收者与调用方式都可能影响访问。访问元数据与突破访问边界是不同事情。

## 在工具里怎样使用

一个 API 扫描器可以先筛选 PUBLIC 方法，再排除不打算展示的合成成员；一个规则检查器可以要求某类字段为 FINAL。这样可以把业务规则写成集合判断，避免散布没有说明的十六进制常量。

不过反射获得的是已加载类的运行时视图。要在不加载目标类的情况下批量分析 class 文件，应考虑字节码解析工具；标准 Class-File API 到 Java 24 才正式，不能把它作为 Java 20 主例依赖。反射也不会自动提供源码注释与变量原始写法。

如果目标需要兼容 Java 17，这个新 API 无法直接调用。可以保留旧 `Modifier` 路径，或按部署最低版本决定是否升级，而不是只把编译器换新却仍宣称程序能在 17 运行。

## 预览与孵化进展

| 功能 | Java 20 状态 |
| --- | --- |
| Scoped Values | 首次孵化 |
| 虚拟线程 | 第二次预览 |
| record patterns | 第二次预览 |
| switch 模式匹配 | 第四次预览 |
| FFM API | 第二次预览 |
| Structured Concurrency | 第二次孵化 |
| Vector API | 第五次孵化 |

Scoped Values 研究的是有作用域的数据绑定，目标之一是更好地支持线程间上下文传递；不能把首次孵化状态写成已稳定替代所有 ThreadLocal。虚拟线程同样仍需 Java 20 的预览参数，正式使用边界见 Java 21。

孵化模块通常通过 `--add-modules` 参与编译运行，预览语言与 API 还涉及 `--enable-preview`；具体组合按同版文档处理。本文主例只有正式 API，不需要这些开关，也不会调用任何并发试验接口。

## 为反射扫描器定义输出规则

扫描工具通常不应直接把“所有反射能看到的成员”都展示给用户。桥接方法、合成成员和继承方法可能导致重复条目；需要先明确要的是当前类声明、整个继承层次，还是对外可调用的 API。`getDeclaredMethods` 与 `getMethods` 的结果范围不同。

本例查找固定名称和参数类型，因而无需处理重载歧义。一般扫描器还要记录返回类型、参数类型和声明类，不能只用方法名当唯一键。即使两个成员名相同，描述符和桥接标志也可能不同，报告应提供足够信息供人理解。

读取标志不需要调用方法，也不应为了检查可见性就执行目标代码。若工具开始加载来自外部的类，还要考虑类加载器、依赖与初始化行为；只分析字节码与在进程中实际加载是不同边界。选择标准反射或文件解析应按所需信息决定。

规则输出也应稳定。示例按名称排序，真实工具还可按类名、成员名和参数排序，让报告便于比较。把集合偶然遍历顺序写进快照，只会制造无意义差异。需要指明目标 JDK 时，也应记录它，因为 class 文件格式和可识别标志会随版本演进。

保留这些规则后，AccessFlag 才不只是把整数换成枚举，而是帮助工具以明确语义处理成员。没有用到新 API 的旧检查器，也可以继续使用 Modifier；是否改写取决于需要检查的标志与最低运行版本。

## 升级检查

Java 20 对依赖前一轮预览代码的项目尤其需要重新编译和审查 API 变化。保存旧示例时同时记录 JDK 版本与参数，比只保存一份 `.class` 更可靠；新 JVM 不承诺运行旧版预览 class。

对正式业务，检查反射库、序列化库、字节码增强与监控 agent 的兼容性，并在实际模块配置下启动验证。`--release 20` 可以发现误用更新 API，却不能代替完整运行，也不能让内部反射绕过 Java 17 以来的强封装。

参阅 [Java 20 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-20.html)、[AccessFlag API](https://docs.oracle.com/en/java/javase/20/docs/api/java.base/java/lang/reflect/AccessFlag.html) 和 [语言变化表](https://docs.oracle.com/en/java/javase/24/language/java-language-changes-release.html)。源码：[FlagInspector.java](/lueurs-sous-la-pluie/examples/java/features/java-20/FlagInspector.java)。
