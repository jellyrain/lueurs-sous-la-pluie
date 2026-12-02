---
title: Java 17 新特性
image: ./images/java-17-cover.webp
published: 2026-12-02
description: 用 sealed 限定图形类型的继承边界，选择增强随机数生成器，并检查强封装与安全管理器的变化。
tags: [Java, Java 17, sealed]
category: Java
slug: java/java-17
series: Java 版本新特性
seriesOrder: 10
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-17.html
---

一个图形模型只允许圆和矩形时，普通公开接口会让任意代码继续增加实现。Java 17 正式提供 sealed classes 与 sealed interfaces，让类型作者声明允许的直接子类型，从模型入口控制继承范围。

这个能力适合有限的业务分支，例如支付结果、表达式节点和状态类型。它不自动保证对象不可变，也不意味着所有业务变化都必须改成封闭继承树；先确定哪些扩展确实应由模型作者控制。

## 完整示例：限定图形的直接实现

保存为 `ShapeDemo.java`：

```java
import java.util.Locale;
import java.util.random.RandomGeneratorFactory;

public class ShapeDemo {
    sealed interface Shape permits Circle, Rectangle {}

    record Circle(double radius) implements Shape {}
    record Rectangle(double width, double height) implements Shape {}

    static double area(Shape shape) {
        if (shape instanceof Circle circle) {
            return Math.PI * circle.radius() * circle.radius();
        }
        if (shape instanceof Rectangle rectangle) {
            return rectangle.width() * rectangle.height();
        }
        throw new IllegalArgumentException("unknown shape");
    }

    public static void main(String[] args) {
        System.out.printf(Locale.ROOT, "%.3f%n", area(new Circle(2)));
        System.out.printf(Locale.ROOT, "%.3f%n", area(new Rectangle(3, 4)));
        var random = RandomGeneratorFactory.of("L64X128MixRandom").create(42);
        System.out.println(random.ints(100, 0, 10)
                .allMatch(value -> value >= 0 && value < 10));
    }
}
```

编译与运行：

```bash
javac -encoding UTF-8 --release 17 ShapeDemo.java
java ShapeDemo
```

输出：

```text
12.566
12.000
true
```

`Circle`、`Rectangle` 是隐式 final 的 record，满足 sealed 对直接子类型的要求。`instanceof` 模式已经在 Java 16 正式，因而这里没有预览语法。三位小数的输出显式使用 `Locale.ROOT`，避免地区设置把小数点换成别的符号。

## permits 控制的是直接子类型

sealed 类型允许的直接子类型必须声明为 final、sealed 或 non-sealed：final 停止继承，sealed 继续列出下一层许可，non-sealed 主动重新开放该分支。类型在命名模块中时，许可子类型需要位于同一模块；在未命名模块中，则需要位于同一包。

`permits` 不是运行时权限清单，不能用它控制用户、网络请求或反射安全。它约束 Java 类型继承。增加新分支会影响处理这些分支的业务逻辑，需要在模型变更时一起审查。

Java 17 还没有正式的模式 switch，所以示例使用 if 分支，并保留失败路径。虽然 sealed 限制了非 null 的实现类型，方法参数依然可能是 null。这里 null 会落到最后抛出异常；真实接口应明确是拒绝 null，还是赋予它单独含义。

## 增强随机数生成器

`java.util.random` 提供统一的 `RandomGenerator` 等接口和算法工厂。示例通过名称创建算法，并检验生成值位于 `[0,10)`；它没有依赖某个随机序列恰好长什么样。复现模拟时，还应记录算法、种子与调用顺序，而不只记录种子。

这些生成器面向模拟、采样等用途，不应替代密码学场景的 `SecureRandom`。并行任务也应按算法的 split/jump 能力选择用法，避免多个线程竞争一个可变实例。旧 `Random` 仍可用，是否替换取决于分布、性能和可复现需求。

同版还恢复始终严格的浮点语义，让浮点表达式采用统一规则；这不消除二进制浮点的舍入误差。金融金额仍需按业务精度与舍入策略选择数值类型。

## 正式能力与预览范围

上下文相关的反序列化过滤器是正式能力，可以按上下文选择过滤策略。它不是“启用后任意反序列化都安全”，仍需定义允许类型、深度、数组长度和数据来源。

switch 模式匹配在 Java 17 是首次预览；FFM 与 Vector API 仍为孵化。本文没有启用这些功能。要试 Java 17 的预览，必须使用该版 JDK 及对应编译、运行参数，不能把 Java 21 的最终模式 switch 复制进来再称为 Java 17 代码。

## 选择封闭边界前先看扩展方式

如果第三方插件需要增加任意图形，公开普通接口通常更合适；如果所有图形都由同一个模块维护，并且每种图形都影响面积、导出和展示规则，sealed 能让新增分支变得显式。判断依据是扩展责任属于谁，而不是某种语法是否更新。

即使采用 sealed，也可以只封闭核心分支，再让某个明确的 non-sealed 子接口承接外部扩展。这样既能保留一部分有限模型，也清楚指出哪一支不具备穷尽保证。处理外部扩展的代码仍要有失败或委托策略，不能假定所有实现都在当前源码可见。

示例没有验证半径和边长。真实模型应在构造器中拒绝负数，并判断是否允许 NaN、无穷大或退化的零面积形状。封闭继承树不会替代数值域验证；面积公式正确，也不等于所有 double 输入都符合业务。

对随机模拟，还需要分清可复现与不可预测。固定种子适合调试回归，却会让序列可预测；安全令牌需要相反的性质。并行执行时，即使种子不变，任务分配和调用顺序也可能改变每个业务对象得到的结果，测试应控制这些条件，或只检验范围与统计性质。

模型改动最好沿数据入口到处理出口检查一次：构造约束、允许子类型、运算分支、序列化和展示都要有对应策略。sealed 提供的是其中一条可由编译器检查的边界，价值在于让遗漏更容易显露。

## 升级断点：强封装和旧安全机制

Java 17 强化 JDK 内部封装，`--illegal-access` 不再作为放宽全部内部访问的开关。碰到 `InaccessibleObjectException` 时，先定位是哪一个依赖反射访问了哪个包；优先升级依赖，临时措施才是对准确目标增加 `--add-opens`。把所有包无差别打开会掩盖真正的兼容性问题。

Security Manager 在这一版弃用待删除，RMI Activation 被移除。需要沙箱隔离的系统应规划替代边界；不能把 Security Manager 的弃用误写成 Java 17 已经删除所有相关 API。它要到 Java 24 才永久禁用。

参阅 [Java 17 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-17.html)、[sealed 官方说明](https://docs.oracle.com/en/java/javase/17/language/sealed-classes-and-interfaces.html) 和 [随机数生成器 API](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/random/package-summary.html)。源码：[ShapeDemo.java](/lueurs-sous-la-pluie/examples/java/features/java-17/ShapeDemo.java)。
