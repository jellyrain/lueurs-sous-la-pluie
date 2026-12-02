---
title: Java 12 新特性
image: ./images/java-12-cover.webp
published: 2026-12-02
description: 用紧凑数字格式显示统计值，认识 teeing 收集器、Constants API 与 switch 首轮预览的边界。
tags: [Java, Java 12, 国际化]
category: Java
slug: java/java-12
series: Java 版本新特性
seriesOrder: 5
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-12.html
---

统计卡片上的数字过长时，直接显示 `12000` 会挤占空间，但自己除以一千再拼字母又容易忽略语言地区、舍入和小数位。Java 12 正式加入紧凑数字格式，让“按地区把数字缩写”成为标准库能力。

这一版还首次预览 switch 表达式。为了避免把当年试验语法误当成稳定功能，本篇主示例选择正式的 `CompactNumberFormat`，switch 的最终用法放在 Java 14 篇。

## 完整示例：生成统计卡片的数字

保存为 `CompactNumbers.java`：

```java
import java.text.NumberFormat;
import java.util.Locale;

public class CompactNumbers {
    public static void main(String[] args) {
        NumberFormat shortNumbers = NumberFormat.getCompactNumberInstance(
                Locale.US, NumberFormat.Style.SHORT);
        shortNumbers.setMaximumFractionDigits(0);
        System.out.println(shortNumbers.format(1_200));
        System.out.println(shortNumbers.format(12_000));
        System.out.println(shortNumbers.format(1_000_000));
        shortNumbers.setMaximumFractionDigits(1);
        System.out.println(shortNumbers.format(1_200));
    }
}
```

在 JDK 12 或更高版本编译运行：

```bash
javac -encoding UTF-8 --release 12 CompactNumbers.java
java CompactNumbers
```

输出：

```text
1K
12K
1M
1.2K
```

`SHORT` 选择短形式，`LONG` 选择更完整的地区化形式。示例显式指定 `Locale.US`，避免开发机默认地区不同造成输出难以对照。改变最大小数位会改变展示精度：前面的 `1K` 是对 1200 的紧凑显示，不能再拿这个字符串当成精确金额或存储值。

## 把数据和展示分开

紧凑格式用于阅读，不应改变原始数据。数据库、计算过程和 API 契约继续使用精确数值，显示层再格式化。货币计算通常还需要 `BigDecimal` 与明确的舍入规则，不能先缩写为 K 再参与计算。

不同地区会采用不同单位、词形与分组规则，同一个数在英文和中文界面不一定按同样的千倍层级展示。国际化数据也可能随 JDK 更新，因此对外协议不要依赖某一条本地化字符串永远不变。测试展示效果时应固定 Locale，并覆盖进位边界、负数、零和接近下一档的值。

`NumberFormat` 是可变对象，修改小数位、分组和舍入设置会影响后续调用。不要把一个共享实例交给多个线程同时改配置；可在请求内创建，或按线程管理已配置实例。避免为了少分配一个格式器而引入并发错误。

## teeing：一次收集出两种统计

`Collectors.teeing` 是同版正式 API。它把每个输入交给两个下游收集器，最后用合并函数组合两个结果。例如一边求和、一边计数，最后计算平均数；也可以一边求最小值、一边求最大值，再组成范围。

使用它前先问：两个统计是否确实来自同一组输入，空输入该得到什么，合并后的类型是什么？平均数需要明确空集合策略，最小值和最大值则通常包含 `Optional`。如果只需要平均值，已有的 `averagingInt` 会更直观；已有 `summarizingInt` 也能同时提供计数、总和、最小和最大。新 API 的价值是组合确有需要的两个下游操作，而非把每个简单统计都改成更复杂的组合。

## Constants API 与语言预览

`java.lang.constant` 提供 JVM 常量的名义描述，例如类型、方法类型与动态常量描述符。它面向字节码与运行时工具开发，不是替代业务里的 `static final`。描述某个类型和真正加载、链接它是不同步骤，工具可以先操作描述，再由合适的查找上下文解析。

Java 12 的 switch 表达式属于**首次预览**，当时的语法和最终版有差别，后续 Java 13 引入 `yield`，Java 14 才正式。旧预览示例必须使用对应 JDK 和预览参数；在 JDK 24 上加 `--release 12` 不能重新启用 Java 12 的旧预览语法。本文不需要任何预览开关。

## 格式边界要用真实数值验证

最容易出错的是缩写档位附近，例如接近一千、一百万的数字。最大小数位设置可能把结果舍入到更接近下一档的形式，因此界面需要提前决定：允许近似表达，还是必须让读者看到精确数量。库存为零、负增长和异常大值也需要各自合适的文案。

如果用户需要核对精确值，可以在详情页、悬停说明或下载数据里提供未缩写数字。不要试图从 `1.2K` 反推出原始的精确数，它可能代表一段数值范围。相同原因也不应把格式化后的字符串写回数据库作为统计依据。

解析外部数值时，要先确定输入协议。面向人输入的本地化数字可以采用相应解析器并检查是否完整消费；接口 JSON 中的数值则应按协议解析。一个为了好看而生成的展示字符串，不应悄悄成为另一个系统依赖的交换格式。

设计共享格式化工具时，可以把 Locale 和显示精度作为明确参数，并在内部创建格式器。若将一个可变 NumberFormat 缓存在全局，还允许调用者调整小数位，就会让不同页面相互影响。与其让每个调用方重新约定，不如让工具只返回最终字符串，并保持配置边界清楚。

Java 12 的其他新 API 也适用同一原则：先找到具体问题，再选择组合。已经能由一个标准收集器清楚表达的统计，不需要为了展示 teeing 而增加复杂的中间结果类型。

## JVM 与升级事项

Shenandoah 在 JDK 12 首次进入主线，状态仍是实验 GC，且实际发行版是否包含它需要单独确认。G1 也有改进，包括在空闲时更及时归还未用内存，以及改进混合回收的执行策略。它们是特定条件下的运行时改进，不能据此声称应用已经没有停顿或一定减少固定比例的内存。

升级时应先用原业务输入测量启动、吞吐、延迟分位与堆占用，再决定是否改 GC 参数。依赖编译器内部类、字节码版本或旧预览 switch 的工具链需要额外检查。`--release 12` 验证公开 API 与语言目标，无法替第三方构建插件证明兼容性。

参阅 [Java 12 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-12.html)、[Java 12 NumberFormat API](https://docs.oracle.com/en/java/javase/12/docs/api/java.base/java/text/NumberFormat.html) 和 [Java 语言版本表](https://docs.oracle.com/en/java/javase/24/language/java-language-changes-release.html)。源码：[CompactNumbers.java](/lueurs-sous-la-pluie/examples/java/features/java-12/CompactNumbers.java)。
