---
title: Java：用判断和循环计算订单
image: ./images/operators-and-control-flow-cover.webp
published: 2026-12-02
description: 从读取票数到计算总价，练习算术、短路判断、switch 表达式与循环，并分清 continue、break 和输入读取的边界。
tags: [Java, Java SE]
category: Java
slug: java/operators-and-control-flow
series: Java 语言基础
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E8%BF%90%E7%AE%97%E7%AC%A6/
---

售票程序需要读取一组年龄：幼儿免费，未成年人半价，成年人全价，输入负数就停止。一段看起来简单的计价逻辑，已经包含表达式、条件和重复执行。把规则逐步翻译成代码，比先背完运算符优先级更容易发现错误。

本文采用 JDK 24 的正式语法；完整示例使用 **Java 14 正式引入的 switch 表达式**，因此最低版本为 14，不需要 `--enable-preview`。

## 用表达式表达一次计算

`+ - * / %` 分别表示加、减、乘、除和求余。整数相除会向零截断，`5 / 2` 是 2，`5 / 2.0` 是 2.5；整数除以零会失败。`%` 是余数运算，负数参与时不要直接把它等同于数学中总为非负的模，循环下标需要非负结果时可以考虑 `Math.floorMod`。

`total += price` 将结果存回左边变量。复合赋值包含隐式转换，所以 `byte b = 1; b += 1000;` 仍可能编译成功并丢失范围信息。`i++` 先产生旧值再增加，`++i` 先增加再产生新值；作为单独语句效果相同。不要在一个复杂表达式中反复修改同一个变量。

当 `+` 的一边是字符串时会拼接；`"sum=" + 1 + 2` 得到 `sum=12`。需要先求和就加括号：`"sum=" + (1 + 2)`。混合表达式优先写清分组，不要让读者猜计算顺序。

## 先运行一组确定的输入

保存为 `TicketCounter.java`。这里让 `Scanner` 从固定文字读取，便于每次得到相同结果：

```java
import java.util.Scanner;

public class TicketCounter {
    public static void main(String[] args) {
        int total = 0;
        try (Scanner input = new Scanner("3 12 20 17 -1 99")) {
            while (input.hasNextInt()) {
                int age = input.nextInt();
                if (age < 0) {
                    break;
                }
                if (age < 6) {
                    continue;
                }
                int group = age < 18 ? 1 : 2;
                int price = switch (group) {
                    case 1 -> 20;
                    case 2 -> 40;
                    default -> throw new IllegalArgumentException("unknown group");
                };
                total += price;
                System.out.println("age=" + age + ", price=" + price);
            }
        }
        String name = "Mio";
        boolean eligible = name != null && !name.isEmpty() && total >= 60;
        int flags = 0b1010;
        System.out.println("total=" + total);
        System.out.println("eligible=" + eligible);
        System.out.println("readFlag=" + ((flags & 0b0010) != 0));
    }
}
```

运行命令：

```shell
javac -encoding UTF-8 TicketCounter.java
java TicketCounter
```

输出：

```text
age=12, price=20
age=20, price=40
age=17, price=20
total=80
eligible=true
readFlag=true
```

年龄 3 被跳过，负数 −1 结束处理，所以后面的 99 没有进入统计。`continue` 结束本次循环，`break` 结束当前循环；它们不等价。

## 把条件写成真正的布尔表达式

比较运算 `> >= < <= == !=` 产生 `boolean`。`if` 的条件必须是布尔值，不能用整数的零与非零代替。`else if` 按顺序选择第一个满足的分支；范围判断要避免把宽范围放在前面，导致后面的细分永远不能命中。

`&&` 在左侧为 `false` 时不计算右侧，`||` 在左侧为 `true` 时不计算右侧。示例用 `name != null && !name.isEmpty()` 先排除空引用，因此不会对 `null` 调用方法。`!` 取反，布尔运算 `& | ^` 则都计算两侧；它们不是短路版本。

三元表达式 `condition ? a : b` 适合选出一个值，不适合装进一大串副作用。其两个分支的类型也会影响整体结果，不能只根据最终选中的分支猜类型。

整数上的 `& | ^ ~` 操作二进制位，`<< >> >>>` 移位；`>>` 保留符号扩展，`>>>` 用零补高位。示例的 `0b1010 & 0b0010` 检查某一位是否置位。左移可能溢出，负数右移也不等于一般意义上的向零除法，不能无条件把移位当作乘除的替代。

## 选择 switch 的形式

示例把年龄先归成组号，再用 `switch` 表达式计算票价。箭头规则不会像传统冒号 `case` 那样自然贯穿到下一组；一个块需要返回结果时用 `yield`。表达式必须覆盖所有可能的情况，所以这里给出 `default`。

传统 `switch` 语句仍然有效，但冒号标签后若缺少 `break`，会继续执行后续语句。Java 24 正式语法还支持已经定型的引用类型模式匹配，但这里的整数分类无需使用它；不要把需要额外预览开关的基本类型模式特性混进基础示例。`long`、`float`、`double`、`boolean` 也不能直接当作本例这种正式整数 `switch` 的选择类型。

## 跳转只影响它所属的控制结构

嵌套循环中的普通 `break` 只结束最内层循环；`switch` 内的 `break` 结束该 `switch`，并不自动结束外面的循环。需要退出整个计算过程时，提取方法并用 `return` 往往比多层跳转更容易理解。Java 也支持带标签的 `break`、`continue`，但应只在层次确实清楚时使用。

循环里的更新位置也很重要。`for` 遇到 `continue` 后仍会进入更新表达式；手写 `while` 若把更新放在循环体末尾，提前 `continue` 可能跳过更新并反复处理同一个状态。设计循环时逐条检查正常路径、跳过路径和退出路径是否都会向结束推进。

## 根据重复条件选择循环

`while` 先检查条件，可能一次都不执行；适合“还有输入就继续”。`for` 将初始化、条件、更新放在一起，适合已知范围的索引遍历，例如 `for (int i = 0; i < 7; i++)`。`do ... while` 先执行再判断，至少执行一次，注意末尾分号。更新语句或退出条件遗漏，会形成无限循环。

将 `new Scanner("...")` 改为 `new Scanner(System.in)` 就能接收键盘输入。`next()` 读取一个 token，`nextLine()` 读取剩余一行；`nextInt()` 后紧接 `nextLine()`，可能先读到数字后剩下的空行。要按行处理可统一用 `nextLine()` 再解析。`hasNextInt()` 为 `false` 也可能表示下一个 token 不是整数，而不只是输入结束，真实程序应明确决定报错还是跳过。关闭包装 `System.in` 的扫描器也会关闭输入流，后续还要读取时应统一管理它的生命周期。

分支、循环和 switch 的细节见 [Java SE 24 语句规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-14.html)。
