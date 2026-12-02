---
title: Java：为一张订单选择数据类型
image: ./images/variables-and-types-cover.webp
published: 2026-12-02
description: 用订单金额、数量和状态理解八种基本类型、引用、字面量、作用域与类型转换，避免整数溢出和字符编码误区。
tags: [Java, Java SE]
category: Java
slug: java/variables-and-types
series: Java 语言基础
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/
---

一张订单同时包含数量、金额、买家名字和付款状态。把它们全部存成字符串，计算时会不断解析；全部存成整数，又无法表达名字和真假。类型的作用是让编译器知道一个值能做哪些操作，以及哪些赋值需要明确转换。

本文以 JDK 24 为基线，完整示例最低支持 Java 8，不使用预览功能。

## 先给不同数据选择类型

Java 有八种基本类型。数量通常用 `int`，很大的计数用 `long`，逻辑条件用 `boolean`；金额可以先用整数分表示，涉及小数舍入时使用后续的 `BigDecimal`。

| 类型 | 含义和范围要点 | 示例 |
| --- | --- | --- |
| `byte` | 8 位有符号整数，−128 到 127 | 小范围协议字段 |
| `short` | 16 位有符号整数 | 有明确范围的数值 |
| `int` | 32 位有符号整数，−2³¹ 到 2³¹−1 | 数量和数组下标 |
| `long` | 64 位有符号整数 | 大计数，字面量 `4_000_000_000L` |
| `float` | 32 位 IEEE 754 浮点数 | 字面量 `1.5F` |
| `double` | 64 位 IEEE 754 浮点数 | 一般近似数值计算 |
| `char` | 16 位无符号 UTF-16 代码单元 | `'A'`、`'雨'` |
| `boolean` | 只有 `true`、`false` | 是否付款 |

语言规范没有为 `boolean` 规定一个统一的存储字节数。`char` 的 16 位也不随 UTF-8、GBK 等文件编码改变；一个 Unicode 字符可能要用两个 `char` 表示，例如许多 emoji。文件编码负责字符与字节之间的转换，是另一层问题。

`String`、数组以及自己定义的类属于引用类型。变量保存对对象的引用，可以是 `null`；基本类型不能接收 `null`。空字符串 `""`、一个空格 `" "`、文字 `"null"` 与空引用 `null` 是四种不同情况。

## 保存并计算一张订单

保存为 `OrderValues.java`：

```java
public class OrderValues {
    public static void main(String[] args) {
        final int unitPriceCents = 1325;
        int quantity = 3;
        long totalCents = (long) unitPriceCents * quantity;
        long orderId = 4_000_000_000L;
        boolean paid = false;
        String buyer = "Mio";
        byte narrowed = (byte) 130;
        System.out.println("totalCents=" + totalCents);
        System.out.println("orderId=" + orderId);
        System.out.println("paid=" + paid);
        System.out.println("buyer=" + buyer);
        System.out.println("narrowed=" + narrowed);
        System.out.println("tab=A\tB");
    }
}
```

编译与运行：

```shell
javac -encoding UTF-8 OrderValues.java
java OrderValues
```

输出：

```text
totalCents=3975
orderId=4000000000
paid=false
buyer=Mio
narrowed=-126
tab=A	B
```

最后一行的 `A` 和 `B` 之间是制表符，显示宽度由终端决定，不是固定的“几个汉字”。`println` 在输出后换行，`print` 则保留当前位置；`\n`、`\t`、`\"`、`\\` 分别表达换行、制表符、双引号和反斜杠。

## 字面量与变量声明各负责什么

`int quantity = 3` 同时声明并初始化变量：`int` 是类型，`quantity` 是标识符，`3` 是整数字面量。整数字面量默认按 `int` 处理，超出范围时应加大写 `L`；浮点字面量默认是 `double`，赋给 `float` 要加 `F`。下划线可提高数字可读性，但不能随意放在开头、结尾或小数点旁。

`final int unitPriceCents` 只允许赋值一次。它约束变量再次赋值；如果是引用变量，并不自动冻结被引用对象。比如 `final int[] values` 不能改指向，仍可以修改数组元素。

局部变量必须在读取前完成赋值，不能依赖“默认是零”。字段和新数组元素才由语言提供默认值。块中的局部变量在该块外不可见，内层块也不能重新声明仍在作用域中的同名局部变量。

标识符区分大小写，不能以数字开头，也不能使用关键字。Java 允许的 Unicode 标识符范围比英文字母更广；实际项目通常采用 `OrderValues` 这样的类名、`unitPriceCents` 这样的变量名和 `MAX_ITEMS` 这样的常量名。单个 `_` 已不能作为普通标识符。

## 转换成功不代表数值完整

`long totalCents = (long) unitPriceCents * quantity` 在乘法前把一个操作数提升到 `long`，因此乘法按 `long` 进行。若先用两个很大的 `int` 相乘再赋给 `long`，溢出已经发生，接收变量变大也救不回来。

从 `byte`、`short`、`char` 等参与整数运算时，通常先提升为 `int`。从 `int` 到 `long` 可隐式转换；从 `long` 到 `float` 也允许隐式转换，但后者可能失去低位精度，因此“允许扩大转换”不等于“所有值都精确”。`boolean` 不参与数字转换。

示例把 130 强制转成 `byte` 后得到 −126。窄化转换可能截去高位，浮点转整数还会向零截断；它通常不会帮你验证业务范围。若数据必须处于 0 到 100，应先检查条件，再决定是否转换。需要检测整数运算溢出时，可使用 `Math.addExact`、`multiplyExact` 等方法。

## 让字面量和单位保持一致

`0b1010`、`0x0A` 都表示十进制的 10；前导零形式可能被解释为八进制，因此业务编号最好保存成字符串，不要用补零整数字面量表达。数字中的小数点使用英文句点，千位分隔可用合法位置的下划线，而不是逗号。

变量名还应写出单位：`timeoutMillis` 与 `timeoutSeconds` 虽然同为 `long`，混用后仍会产生严重逻辑错误。类型检查不会自动识别这类量纲差异。局部类型推断 `var` 从 Java 10 起可用，但它仍然在编译时得到固定类型，也不是任意值容器；入门示例显式写类型更便于看出数据流向。

## 用注释解释原因

`//` 注释到本行末尾，`/* ... */` 可以跨行但不能嵌套。`/** ... */` 用于可被 `javadoc` 处理的文档注释，适合描述公共类、方法参数和返回约定。注释应解释为什么使用整数分、允许什么范围，不必逐字复述赋值语句。

八种基本类型、默认值和 `final` 的完整规则见 [Java SE 24 类型、值和变量规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-4.html)。实际建模时，先决定数据的含义，再为它选择可表达该含义的类型。
