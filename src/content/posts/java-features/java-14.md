---
title: Java 14 新特性
image: ./images/java-14-cover.webp
published: 2026-12-02
description: 用正式 switch 表达式计算配送价格，理解穷尽性、yield、空指针诊断与本版预览功能。
tags: [Java, Java 14, switch]
category: Java
slug: java/java-14
series: Java 版本新特性
seriesOrder: 7
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-14.html
---

根据配送方式计算价格时，老式 switch 往往先声明变量，再在每个分支中赋值，并记得写 `break`。Java 14 正式定稿 switch 表达式，可以让整个选择过程直接产生一个值。编译器也会检查是否存在没有结果的路径。

这项能力在 Java 12、13 经历过预览。本文采用 Java 14 的最终语法，不需要 `--enable-preview`，也不使用后续版本才正式的类型模式匹配。

## 完整示例：每个分支都返回价格

保存为 `DeliveryPrice.java`：

```java
import java.util.Locale;

public class DeliveryPrice {
    static int price(String size) {
        return switch (size.toLowerCase(Locale.ROOT)) {
            case "pickup" -> 0;
            case "standard", "small" -> 5;
            case "express" -> {
                int handling = 2;
                yield 10 + handling;
            }
            default -> throw new IllegalArgumentException("unknown size");
        };
    }

    public static void main(String[] args) {
        System.out.println(price("STANDARD"));
        System.out.println(price("pickup"));
        try {
            price("oversized");
        } catch (IllegalArgumentException exception) {
            System.out.println(exception.getMessage());
        }
    }
}
```

编译与运行：

```bash
javac -encoding UTF-8 --release 14 DeliveryPrice.java
java DeliveryPrice
```

输出：

```text
5
0
unknown size
```

`case "standard", "small"` 把两个输入合并到一条规则。箭头分支不会向下贯穿；带多条语句的分支用块，最后用 `yield` 给 switch 提交值。`throw` 分支直接异常退出，因此不需要产生价格。

## 表达式与语句各自的边界

switch 表达式可以出现在赋值、返回值或方法参数位置，结尾要遵守外层表达式语句的分号要求。上例中 `return switch (...) { ... };` 最后的分号不能省。`yield` 只退出当前 switch 表达式，不等同于从整个方法 `return`。

表达式必须覆盖所有可能输入。对 enum，可以逐一列出全部枚举常量，让编译器检查遗漏；对一般字符串或整数选择通常要有 `default`。不要为了编译通过随便返回 `0`，如果输入不在业务定义内，抛异常常常更清楚。

箭头规则也可用于不产生值的 switch 语句。传统冒号形式仍然存在，而且可以有贯穿行为；同一个 switch 块不能任意混用两类分支风格。阅读旧代码时先判断它是表达式还是语句，再判断贯穿是否有意。

Java 14 的这个例子只匹配常量，不支持 Java 21 那样的类型模式 switch。字符串选择值为 `null` 时会抛空指针异常，上例甚至会先在 `toLowerCase` 处抛出；如果接口允许缺失，应在进入选择前定义处理策略，而不是假定 `default` 能捕获 null。

## 更有帮助的空指针信息

Helpful NullPointerExceptions 可以指出链式访问中哪一步为 null，减少只看到某一行却不知道哪一个对象为空的情况。Java 14 初始发行时该功能默认关闭，可用以下参数试验：

```bash
java -XX:+ShowCodeDetailsInExceptionMessages DeliveryPrice
```

本例的正常路径没有 NPE，因此命令仍输出同样三行。真正发生由 JVM 产生的 NPE 时，细节才有作用。错误消息格式不是业务协议，不能用完整文案匹配代替类型和上下文检查，也不应把后续版本默认开启的行为倒填到初始 Java 14。

## 把分支结果设计成明确的类型

价格例子使用 int，因为所有分支都是同一类整数结果。真实业务如果同时返回价格、原因和是否可配送，不宜靠特殊负数编码状态，可以先定义结果类型，再让每个分支构造结果。switch 表达式让结果位置集中，也更容易发现某个分支遗漏字段。

枚举常量被逐一列出时，可以让编译器帮助发现新增分支。随手增加一个“默认正常”的 default 虽然省事，却可能掩盖未来枚举变化；需要默认拒绝还是穷尽列出，应由接口对未知值的策略决定。与此同时，持久化数据中的字符串转 enum 还可能失败，不能假定进入 switch 前输入已经合法。

避免把复杂副作用塞进产生值的分支。例如一个分支先扣库存、再发消息、最后 yield 价格，一旦其中一步失败，switch 本身不会提供事务回滚。应把计算与实际提交分开，让分支主要描述选择结果，外层再处理资源与事务。

测试重点也随之清楚：每个有效输入对应哪个值、边界大小写如何规范化、未知值是否抛出约定异常、null 在哪里处理。箭头语法避免了忘记 break 的贯穿问题，却不会自动发现业务定价写错。

对旧冒号 switch 的改写尤其要先确认贯穿意图。有些代码把多个分支累积执行作为算法的一部分，直接换成箭头会改变行为；先把预期输出列出来，再按目标结构重写更可靠。

## 正式、预览与孵化分开看

| 功能 | Java 14 状态 | 使用建议 |
| --- | --- | --- |
| switch 表达式 | 正式 | 可以按本文最终语法使用 |
| JFR Event Streaming | 正式 | 持续消费 JFR 事件，注意监控成本 |
| records | 首次预览 | 正式版本见 Java 16 |
| `instanceof` 模式匹配 | 首次预览 | 正式版本见 Java 16 |
| 文本块 | 第二次预览 | 正式版本见 Java 15 |
| `jpackage`、Foreign-Memory Access API | 孵化 | 不能当作此版已定稿的接口 |

预览语言需要同版编译器和运行时以及相应开关。`--release 14` 能限制正式 API，却不能让 JDK 24 编译器恢复 Java 14 的预览 records。孵化模块有自己的模块启用方式，不能与语言预览混为一种状态。

## 升级与移除事项

CMS 垃圾收集器和 Pack200 工具/API 在 Java 14 被移除。仍配置 `-XX:+UseConcMarkSweepGC` 或执行 `pack200`、`unpack200` 的部署脚本需要修改。GC 替换要根据延迟和吞吐目标测量，不应只换一个参数名。

采用 switch 表达式时，可以先重写那些“根据输入计算单个值”的分支。带大量副作用、多个变量交叉更新的逻辑，应先拆清楚行为，避免只把旧代码包进一个大块再到处 `yield`。

参阅 [Java 14 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-14.html)、[Java 14 发布说明](https://www.oracle.com/java/technologies/javase/14-relnote-issues.html) 与 [语言变化表](https://docs.oracle.com/en/java/javase/24/language/java-language-changes-release.html)。源码：[DeliveryPrice.java](/lueurs-sous-la-pluie/examples/java/features/java-14/DeliveryPrice.java)。
