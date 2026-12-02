---
title: Java 15 新特性
image: ./images/java-15-cover.webp
published: 2026-12-02
description: 用正式文本块编写邮件模板，掌握缩进和末尾换行，并检查 ZGC、Shenandoah 与旧脚本引擎变化。
tags: [Java, Java 15, 文本块]
category: Java
slug: java/java-15
series: Java 版本新特性
seriesOrder: 8
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-15.html
---

在 Java 源码中写邮件、SQL 或 JSON 时，连续的双引号、加号与 `\n` 很容易遮住真正内容。Java 15 正式提供文本块，让多行文本在源码里接近最终排版，同时保留普通 `String` 的类型和能力。

文本块经过 Java 13、14 两轮预览后定稿。本篇主例使用最终语法，不需要预览参数。它主要改善字面量书写，不会自动执行变量插值，也不会让拼接 SQL 获得参数化查询的效果。

## 完整示例：一封有空行的邮件

保存为 `MailTemplate.java`：

```java
public class MailTemplate {
    public static void main(String[] args) {
        String template = """
                Dear %s,

                Your order: %s
                Total: %d
                """;
        String mail = template.formatted("Mei", "tea", 12);
        System.out.print(mail);
    }
}
```

编译与运行：

```bash
javac -encoding UTF-8 --release 15 MailTemplate.java
java MailTemplate
```

输出：

```text
Dear Mei,

Your order: tea
Total: 12
```

输出最后有一个换行，来自独占一行的结束分隔符前的换行。`print` 没有额外补一行，因此最终邮件的换行来自模板自身。`String.formatted` 也是 Java 15 加入的便利方法，按格式占位符替换参数，不是 String Templates。

## 缩进和换行如何确定

开始的三个双引号之后必须换行，不能直接紧接正文。编译器会移除公共的附带缩进，让为了 Java 排版而缩进的空格不必全部进入最终字符串。结束分隔符所在位置也会影响公共缩进的计算，因此调整它之前应检查最终输出。

如果把结束分隔符放在 `Total: %d` 后面同一行，末尾换行就不进入字符串。内容中的普通双引号通常可以直接写，连续三个双引号则要考虑转义。文本块仍处理转义序列，`\s` 明确保留一个空格，行末反斜杠可以抑制源码中的换行。

对于精确协议，建议用测试比较实际字符串或显式打印长度，不能只观察编辑器里看起来是否对齐。文本块的换行规范化也意味着它不适合作为不经处理的任意二进制容器。需要特定协议行结束符时，应按协议转换。

## 格式化与安全边界

`formatted` 沿用 `Formatter` 的格式规则。文本里字面百分号要写 `%%`，数字格式还可能受默认 Locale 影响。示例只插入字符串与整数；对货币和小数，需要明确 Locale、精度与舍入方式。

如果正文来自外部输入，不应把它直接当作格式字符串。SQL 模板中的用户输入仍应使用预编译语句参数；HTML 内容仍需按输出上下文转义。文本块让模板更易读，不会改变这些接口的解释规则。

同样，放在 Java 源码里的 JSON 仍需满足 JSON 语法，编译器不会验证其中的字段和逗号。较大、经常由内容人员维护的模板也可以放入资源文件，文本块适合规模可控、紧贴代码的小型常量。

## 从旧字符串迁入时检查真实内容

将 `"a\n" + "b\n"` 改成文本块时，可以先保留旧值作为对照，比较长度与逐字符结果。最常见的差异在末尾换行、公共缩进和行尾空格；源码看起来更整齐，并不保证生成的协议文本字节完全一致。

不要用编辑器的视觉宽度判断空格数量，尤其是混用制表符和空格的内容。对需要严格对齐的纯文本，最好统一缩进字符，并在必要处显式保留空格。对 HTML 或 SQL，排版中的空白可能由下一层解析器再次解释，最终仍要以那一层规则为准。

动态字段较多时，应区分模板和数据。固定模板交给 formatted 或明确模板引擎，外部值作为参数；如果模板本身也由外部维护，就需要定义允许的占位符与错误提示，避免运行到用户请求时才发现格式项数量不一致。

输出文件时还要选择字符集，文本块并没有指定文件编码。Java 源码如何被 javac 解码、String 内部表示、最终写入网络的字节，是不同环节。本文命令指定源码为 UTF-8，真正发送邮件或保存文件时也要按目标协议声明编码。

当一段 SQL 或 JSON 已经长到需要频繁独立修改，资源文件通常比在类里继续堆文本块更容易维护。新语法改善短内容的可读性，但内容规模与维护方式仍需根据项目决定。

## 本版其他重点与状态

| 功能 | Java 15 状态 | 适用范围 |
| --- | --- | --- |
| 文本块 | 正式 | 多行字符串字面量 |
| Hidden Classes | 正式 | 框架动态生成、生命周期较短的实现类 |
| ZGC、Shenandoah | 转为正式产品功能 | 仍需确认发行版和负载适配 |
| sealed classes | 首次预览 | 正式版本见 Java 17 |
| records、`instanceof` 模式匹配 | 继续预览 | 正式版本见 Java 16 |

Hidden Classes 面向运行时框架，并不是让业务类“无法被看见”的安全功能。低停顿 GC 转为正式，也不代表它成为所有平台默认 GC，或不再需要堆容量和系统资源规划。

## 升级、移除与锁行为

Nashorn JavaScript 引擎及 `jjs` 工具在 Java 15 移除。依赖 `ScriptEngineManager` 找到 Nashorn 的程序，需要显式选择独立引擎并验证语言兼容性；不能认为所有 JDK 都天然带一个 JavaScript 执行环境。

偏向锁在这一版默认关闭并弃用。旧资料里围绕 Java 8 对象头和偏向锁的默认状态图，不能直接用来解释 Java 15 乃至 Java 24 的实际锁实现。若应用依赖某个历史调优参数，升级时先检查参数是否仍存在，以及是否还有测量价值。

把字符串拼接改为文本块后，重点验证缩进、空行、末尾换行和转义。比较最终字符串比只看源码差异更有意义；对邮件和页面，还应打开真实输出检查呈现。本文不使用 sealed、record 或类型模式预览，所有代码都可以按 `--release 15` 编译。

参阅 [Java 15 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-15.html)、[Java 15 官方特性说明](https://blogs.oracle.com/java/the-arrival-of-java-15) 和 [移除工具清单](https://docs.oracle.com/en/java/javase/24/migrate/removed-tools-and-components.html)。源码：[MailTemplate.java](/lueurs-sous-la-pluie/examples/java/features/java-15/MailTemplate.java)。
