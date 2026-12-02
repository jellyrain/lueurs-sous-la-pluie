---
title: Java：处理装箱、解析与空值
image: ./images/wrappers-cover.webp
published: 2026-12-02
description: 在对象 API 中使用基本数值，处理自动装箱、拆箱空值、字符串解析、进制转换与包装类型比较。
tags: [Java, Java SE]
category: Java
slug: java/wrappers
series: Java 语言基础
seriesOrder: 12
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E5%8C%85%E8%A3%85%E7%B1%BB/
---

配置文件中的数量是文字，集合里的数量必须是对象，而计费计算又希望使用整数。包装类型连接这些场景：`Integer` 表示一个整数对象，`int` 表示基本整数值。两者可以自动转换，但空值和对象比较也因此很容易被忽略。

本文以 JDK 24 为基线，示例最低支持 Java 8。现代代码使用 `valueOf` 或自动装箱，避免已经弃用的包装类构造器。

## 八个基本类型对应八个包装类

| 基本类型 | 包装类 |
| --- | --- |
| `byte`、`short` | `Byte`、`Short` |
| `int`、`long` | `Integer`、`Long` |
| `float`、`double` | `Float`、`Double` |
| `char`、`boolean` | `Character`、`Boolean` |

前六种数值包装类继承 `Number`，后两种不继承它。`Void` 用来表示特殊的 `void` 类型信息，并不是可以装入普通“空值数值”的第九种基本类型。

泛型类型参数必须是引用类型，所以集合写 `List<Integer>`，不能写 `List<int>`。大量纯数值计算仍可优先使用基本类型或基本类型数组，避免不必要的对象与空值语义。

## 跑通解析、计算和比较

保存为 `WrapperDemo.java`：

```java
import java.util.Objects;

public class WrapperDemo {
    public static void main(String[] args) {
        Integer quantity = Integer.valueOf("12");
        Integer missing = null;
        int safe = missing == null ? 0 : missing.intValue();
        Integer left = Integer.valueOf(128);
        Integer right = Integer.valueOf(128);
        System.out.println("quantity=" + quantity);
        System.out.println("missing=" + safe);
        System.out.println("equalValue=" + Objects.equals(left, right));
        System.out.println("sameSmall=" + (Integer.valueOf(12) == Integer.valueOf(12)));
        System.out.println("hex=" + Integer.toHexString(255));
        System.out.println("fromHex=" + Integer.parseInt("ff", 16));
        System.out.println("upper=" + Character.toUpperCase('a'));
        try {
            Integer.parseInt("12x");
        } catch (NumberFormatException e) {
            System.out.println("invalid=12x");
        }
        System.out.println("enabled=" + Boolean.parseBoolean("yes"));
    }
}
```

运行：

```shell
javac -encoding UTF-8 WrapperDemo.java
java WrapperDemo
```

输出：

```text
quantity=12
missing=0
equalValue=true
sameSmall=true
hex=ff
fromHex=255
upper=A
invalid=12x
enabled=false
```

`Integer.valueOf(128)` 返回对象，`Integer.parseInt("12")` 返回 `int`。`quantity + 2` 先把包装值拆成整数，完成加法；赋给包装变量时又发生装箱。这是编译器提供的转换，不表示 `Integer` 对象内部的数值被原地修改。

## 先处理 null，再拆箱

`Integer missing = null` 是合法声明，但 `int count = missing` 会在拆箱时抛出 `NullPointerException`。常见隐藏拆箱还包括 `missing + 1`、与基本整数比较，以及混合基本类型和包装类型的条件表达式。

示例用明确的空值分支得到默认 0。默认值是否合理要由业务决定：库存未知与库存为零并不相同，不能为消除异常就一律转成零。若方法必需数量，直接要求非空或接收 `int`，通常比在深层运算时才失败更清楚。

自动装箱与拆箱只在允许的对应类型和转换组合内发生，`Double d = 1` 并不会把任意整数自动变成 `Double`；可以写 `1.0` 或显式转换为 `double` 后再装箱。不要依赖多层隐式变化掩盖类型选择。

## 比较数值时不要观察缓存身份

两个 `Integer` 都是引用时，`==` 判断是否是同一个对象，`equals` 判断对应包装类型的值。`Objects.equals(a,b)` 还可安全处理空值。若一个操作数是基本整数，另一个可能先被拆箱，这时既改变比较语义，也引入空指针风险。

`Integer.valueOf` 至少缓存 −128 到 127，具体实现还可以缓存更大范围。示例中小值的身份比较展示了这种共享，但范围外的身份结果不应写进业务逻辑。`Byte`、`Short`、`Long`、`Character`、`Boolean` 也存在相应的共享或装箱保证，`Float`、`Double` 没有同样的小整数缓存约定。

不同包装类型之间的 `equals` 不会自动跨类型转换，例如 `Integer.valueOf(1).equals(Long.valueOf(1))` 是 `false`。需要大小比较可用 `Integer.compare(a,b)` 或合适的比较器，不要用减法结果避免溢出。包装类型属于值对象使用场景，不宜把它们当锁对象，也不该让缓存身份决定程序行为。

## 浮点对象比较还有特殊值

浮点类型允许 `NaN` 和无穷大。基本类型中 `NaN == NaN` 为假，`0.0 == -0.0` 为真；包装类的 `equals` 为了对象与集合契约，会把相应的 NaN 视为相等，却区分正零与负零。排序方法又按规定建立可用的顺序，不能把它们全部当成同一种数学比较。

如果某个输入必须是有限温度或金额，解析成功后仍需用有限性检查和业务范围检查排除这些特殊值。`Double.parseDouble` 能接受的格式不等于界面允许用户提交的格式。数值对象的不可变性也意味着 `quantity++` 会经历拆箱、运算和重新装箱，而不是修改共享缓存对象；频繁统计时保留基本类型计数器更容易理解。

## 把外部文本当成需要验证的输入

`parseInt` 不会自动去掉前后空格，输入范围超限或格式非法会抛出 `NumberFormatException`；`parseLong`、`parseDouble` 等也各有格式规则。`Character` 没有通用的 `parseChar`，通常需要先验证字符串长度及字符要求。

`Boolean.parseBoolean` 则只有忽略大小写的 `"true"` 得到真，其他字符串和 `null` 都得到假，不会像数值解析那样因 `"yes"` 报格式异常。若配置只允许 true/false，要额外检查，而不是把拼错的 `ture` 静默当作 false。

`Integer.toBinaryString`、`toOctalString`、`toHexString` 将数值格式化为相应进制，反向可用 `parseInt(text, radix)`。负整数的无符号二进制形式涉及补码表示，不等于简单加一个负号。字符大小写可以用 `Character` 工具，但一个 `char` 并不能表达所有 Unicode 字符。

范围常量也要读清：`Integer.MIN_VALUE` 是最小负整数，而 `Double.MIN_VALUE` 是最小正的非零值；浮点的最大负幅度是 `-Double.MAX_VALUE`。缓存与解析的准确约定见 [JDK 24 Integer 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/lang/Integer.html)。
