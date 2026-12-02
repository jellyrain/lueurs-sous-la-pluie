---
title: Java 10 新特性
image: ./images/java-10-cover.webp
published: 2026-12-02
description: 用 var 保持局部代码清楚，用 copyOf 建立配置快照，并区分集合快照与不可修改视图。
tags: [Java, Java 10, 集合]
category: Java
slug: java/java-10
series: Java 版本新特性
seriesOrder: 3
showLicense: false
sourceLink: https://www.oracle.com/java/technologies/javase/10-relnote-issues.html
---

把购物清单交给结算流程时，通常希望得到一份固定快照：调用者之后再加商品，不该悄悄改变已经确认的清单。Java 10 的 `List.copyOf` 可以直接表达这个约束，`var` 则帮助减少局部变量中重复的类型名称。

这两个变化解决不同问题：`var` 影响源码里的类型书写，`copyOf` 影响运行时的集合契约。它们都已在 Java 10 正式交付，不需要预览开关。

## 完整示例：冻结当前清单

保存为 `InventorySnapshot.java`：

```java
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public class InventorySnapshot {
    public static void main(String[] args) {
        var draft = new ArrayList<String>();
        draft.add("tea");
        draft.add("cake");
        var confirmed = List.copyOf(draft);
        draft.add("milk");
        System.out.println(confirmed);
        System.out.println(draft);

        var labels = confirmed.stream()
                .map(name -> name.toUpperCase(Locale.ROOT))
                .collect(Collectors.toUnmodifiableList());
        System.out.println(labels);
    }
}
```

使用 JDK 10 或更高版本：

```bash
javac -encoding UTF-8 --release 10 InventorySnapshot.java
java InventorySnapshot
```

输出：

```text
[tea, cake]
[tea, cake, milk]
[TEA, CAKE]
```

`confirmed` 保留复制时的两个元素，后面对 `draft` 的结构修改不会传过去。结果不能执行 `add`、`remove` 或 `set`，否则抛出 `UnsupportedOperationException`。`copyOf` 拒绝 `null`；如果输入已经是合适的不可修改集合，实现可以直接复用，所以不能依赖它一定创建新对象。

## var 推断的仍是静态类型

`var draft = new ArrayList<String>()` 中，编译器从初始化表达式推断 `ArrayList<String>`。之后 `draft` 不能被赋值成字符串，调用方法仍受静态类型检查。`var` 不意味着变量动态改变类型，也不会把对象自动变成不可变。

它适合带初始化表达式的局部变量、传统 for 的初始化变量和增强 for 的循环变量。字段、返回类型、普通方法参数都不能改成 `var`；`var x = null` 也没有足够信息供推断。Java 10 尚不支持在 Lambda 参数上写 `var`，那是 Java 11 的补充。

如果初始化表达式已经清楚展示类型，省去左侧重复信息通常有帮助。如果写成 `var result = service.load()`，读者却无法判断是列表、单个对象还是异步结果，就应保留明确类型或改进变量名。泛型工厂的推断还会受上下文影响，机械地把左侧类型换成 `var` 可能推断得更宽，需要检查编译结果和后续调用。

## 快照、视图与深层可变性

| 写法 | 后续能否改集合 | 原集合增删是否可见 |
| --- | --- | --- |
| `new ArrayList<>(source)` | 能 | 否 |
| `Collections.unmodifiableList(source)` | 不能通过该视图改 | 是 |
| `List.copyOf(source)` | 不能 | 否 |
| `collect(toUnmodifiableList())` | 不能 | 收集结束后固定 |

以上都不等于递归复制元素。若元素是可变商品对象，改变商品价格仍可通过多个集合引用观察到。需要历史快照时，应连同业务字段一起建立不可变值，而不只是冻结外层容器。

同版还加入 `Set.copyOf`、`Map.copyOf`，以及 `toUnmodifiableSet`、`toUnmodifiableMap` 收集器。Map 收集器遇到重复键时要选择拒绝还是提供合并函数；这个业务决策不能由“不可修改”三个字替代。

## 给集合选择可验证的契约

结算流程可以把 `List.copyOf` 放在输入边界：接收调用者清单、验证元素、建立快照，然后让后续计算只读取快照。这样调用方继续编辑草稿时，不会改变已经确认的集合结构。异常也在边界尽早出现，而不是计算到一半才发现 null。

但这不解决并发复制时的所有问题。若另一个线程在复制过程中修改普通 ArrayList，调用者需要先提供同步、稳定输入或其他一致性机制，不能期待 copyOf 自动得到某个业务事务时刻。浅复制和线程安全也不相互等同，文档应分别说明。

对返回值同样如此。方法如果承诺“返回可修改副本”，就不能突然换成 copyOf；如果承诺“返回不可修改快照”，则不能返回包装可变源的视图。名字相近的工厂方法背后有不同契约，升级 API 前先看调用者是否依赖增删、是否保留了源集合引用。

`var` 也可以从调用方角度判断。需要强调接口边界时，写 `List<String> confirmed` 能明确只依赖 List 能力；改成 var 后，推断类型由右侧决定。对于工厂返回的 List 差别不大，但右侧是具体构造器时，局部代码可能开始使用实现类特有方法。保持局部变量用途单一，通常比无条件统一写法更有帮助。

验证这类变化时，只需围绕真正的契约做检查：原集合新增后快照是否固定、返回结果是否按承诺允许修改、元素内部是否仍共享。检查对象地址是否不同或实现类名称是否固定，反而是在绑定规范没有承诺的细节。

## 其他 API、JVM 和工具变化

无参 `Optional.orElseThrow()` 在缺失时抛 `NoSuchElementException`，让“这里必须存在”的意图比裸 `get()` 更明确；如果缺失应带业务上下文，仍可使用带异常 Supplier 的重载。

G1 的 Full GC 在这一版改为并行执行，降低极端回退时单线程工作的成本；这不意味着所有停顿都消失，也不替代堆和负载测量。Application Class-Data Sharing 是同版的重要改进，用于共享应用类元数据、改善启动和占用；基础 CDS 早已存在，不能把 Java 10 说成第一次发明 CDS。

JNI 头文件工具 `javah` 被移除，应在编译时用 `javac -h` 生成头文件。升级流水线时要检查构建脚本有没有直接调用它，以及插件是否认识新的 JDK 版本号。对使用 JDK 内部类的依赖，继续执行 `jdeps` 与实际启动检查。

Java 10 没有需要主示例启用的语言预览。即使使用新编译器的 `--release 10` 成功，也只是验证目标语法和公开 API；第三方库字节码、资源、反射与部署环境仍需分别验证。

参阅 [JDK 10 发布说明](https://www.oracle.com/java/technologies/javase/10-relnote-issues.html)、[Java 语言版本变化表](https://docs.oracle.com/en/java/javase/24/language/java-language-changes-release.html) 和 [JDK 10 AppCDS 工具文档](https://docs.oracle.com/javase/10/tools/java.htm)。源码：[InventorySnapshot.java](/lueurs-sous-la-pluie/examples/java/features/java-10/InventorySnapshot.java)。
