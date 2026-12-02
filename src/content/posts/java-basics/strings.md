---
title: Java：清理、比较并拼接文本
image: ./images/strings-cover.webp
published: 2026-12-02
description: 清理订单文本、比较内容、按规则拆分和替换，用显式编码与 StringBuilder 生成收据，并理解 UTF-16 下标。
tags: [Java, Java SE]
category: Java
slug: java/strings
series: Java 语言基础
seriesOrder: 13
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/String%E7%B1%BB/
---

用户输入的商品列表可能带空格、大小写和分隔符。程序需要把它清理成可比较的内容，再生成一张收据。字符串操作的关键不只是方法名称，还包括三个边界：对象不会原地改变，下标通常按 UTF-16 计数，拆分和替换有些接收正则而有些接收字面文字。

本文以 JDK 24 为基线；示例使用 Java 11 的 `strip`、`isBlank`，因此最低支持 **Java 11**。

## 清理文本时接住返回值

`String` 是不可变类型，调用 `strip()`、`replace()`、`toLowerCase()` 不会修改原对象，必须使用返回结果。它本身也是 `final` 类，不能通过子类改变这些约定。空引用与空串不同，对 `null` 调用任何实例方法都会失败；需要空安全内容比较时，可用 `"tea".equals(value)` 或 `Objects.equals(a,b)`。

保存为 `TextReceipt.java`：

```java
import java.nio.charset.StandardCharsets;
import java.util.Locale;

public class TextReceipt {
    public static void main(String[] args) {
        String raw = "  Tea,Cake  ";
        String cleaned = raw.strip().toLowerCase(Locale.ROOT);
        String copy = new String(cleaned.toCharArray());
        String[] items = cleaned.split(",", -1);
        StringBuilder receipt = new StringBuilder("[");
        for (int i = 0; i < items.length; i++) {
            if (i > 0) { receipt.append(','); }
            receipt.append(items[i]);
        }
        receipt.append(']');
        byte[] bytes = cleaned.getBytes(StandardCharsets.UTF_8);
        String restored = new String(bytes, StandardCharsets.UTF_8);
        String weather = "雨🌧";
        System.out.println("same=" + cleaned.equals(copy));
        System.out.println("items=" + String.join("|", items));
        System.out.println("receipt=" + receipt);
        System.out.println("literal=" + cleaned.replace(",", "+"));
        System.out.println("regex=" + "tea   cake".replaceAll("\\s+", "-"));
        System.out.println("roundTrip=" + cleaned.equals(restored));
        System.out.println("length=" + weather.length());
        System.out.println("codePoints=" + weather.codePointCount(0, weather.length()));
        System.out.println("emptyTail=" + "tea,cake,".split(",", -1).length);
    }
}
```

编译与运行：

```shell
javac -encoding UTF-8 TextReceipt.java
java TextReceipt
```

输出：

```text
same=true
items=tea|cake
receipt=[tea,cake]
literal=tea+cake
regex=tea-cake
roundTrip=true
length=3
codePoints=2
emptyTail=3
```

程序先规范大小写，再按逗号拆成两项。使用 `Locale.ROOT` 表示按与用户地区无关的规则处理程序标识内容，避免默认地区影响结果。人名或自然语言的排序、大小写比较，则可能需要地区相关规则，不能靠统一转小写解决全部问题。

## 比内容用 equals，排序看比较契约

`==` 比较是否是同一个字符串对象，`equals` 比较相同的字符内容。两个独立创建的对象也可以内容相等，所以示例使用 `cleaned.equals(copy)`。

字面量与编译期常量字符串通常会共享驻留对象，`"te" + "a"` 可在编译期折叠；普通运行时拼接没有同样的身份保证。`final String` 也不总是编译期常量，初始化表达式必须满足常量表达式要求。`intern()` 返回对应的规范化驻留引用，但日常内容判断不需要依赖它。

`equalsIgnoreCase` 是忽略大小写比较，不等同于严格区分大小写的 `equals`。`compareTo` 按 UTF-16 字符序列的字典顺序返回负、零或正，不能把结果大小当作“差几个字”，也不自动给中文提供符合语言习惯的排序。字符串池的具体存储区域、内部数组使用 `byte[]` 还是其他布局，都不是业务代码应依赖的相等依据。

`compareToIgnoreCase` 提供忽略大小写的字典顺序比较，同样返回负、零或正；它不按某个用户地区的语言规则排序。需要自然语言排序时，应选择适合地区的规则，而不是把“不区分大小写”当作完整的语言比较。

## 查找和切片先确认边界

`contains` 判断是否包含文字，`indexOf` 和 `lastIndexOf` 返回首次、末次位置，未找到则返回 −1。拿到位置后先检查，再调用 `substring`，否则容易把“没找到”变成越界错误。

`substring(begin,end)` 使用左闭右开区间 `[begin,end)`，但 `new String(chars, offset, count)` 的第三个参数是数量，不是结束下标。`charAt(i)`、`toCharArray()` 按 `char` 工作。示例的 `"雨🌧"` 长度为 3，因为雨点 emoji 占两个 UTF-16 代码单元；`codePointCount` 得到两个码点。码点数量仍不等于用户看到的字形数量，组合符号和 emoji 序列可能更复杂。

`startsWith`、`endsWith` 适合检查前后缀。`isEmpty` 只检查长度为零；`isBlank` 还接受由其规定的空白代码点构成的字符串。`trim` 处理较早定义的小范围字符，`strip` 依据 Unicode 空白判断，但也不是“删除所有不可见符号”的通用工具。

## 正则与字面替换不要混用

`replace("+", "-")` 按普通文字替换。`replaceFirst`、`replaceAll`、`split` 接收正则，正则元字符需要转义；例如按普通句点拆分写 `split("\\.")`。外部字符串若要作为纯文字模式，可用 `Pattern.quote`，替换值里的 `$`、反斜杠则另有替换语法，需要时用 `Matcher.quoteReplacement`。

`matches` 要求整个字符串匹配，而不是只要其中一段满足。默认 `split(regex)` 会丢弃末尾空项，因此示例用 `split(",", -1)` 保留最后一列。解析真正的 CSV 时还要考虑引号和字段内逗号，不能只靠这一条拆分。

## 不可变不保证每次都创建一个全新对象

字符串方法可能在内容无需变化时返回原对象，也可能返回等值的新对象；这种身份差异不应决定程序结果。教学中数“执行某行一定创建几个对象”，容易混入驻留、编译期折叠和具体实现优化，无法代替可依赖的 API 契约。

`concat` 也可以连接字符串，但只接收字符串参数：`"tea".concat("cake")` 得到 `teacake`，传入 `null` 会失败。`"tea" + null` 则会得到 `teanull`，所以两种写法在允许输入与转换规则上并非完全等价。

外部文本的相等还可能涉及 Unicode 规范化。同样看起来像一个字母的文字，可能由不同代码点序列组成，`equals` 不会自动把它们统一。用户名、文件名或自然语言搜索是否需要规范化，应在输入边界明确决定，不能仅通过删除空格或忽略大小写获得完整语义。

## 编码是字符与字节的约定

`getBytes(StandardCharsets.UTF_8)` 编码为字节，`new String(bytes, UTF_8)` 反向解码。两端必须采用一致编码，不要因为本机默认值恰好相同就省略接口契约。字符数组构造和 `String.valueOf`、`copyValueOf` 也能创建字符串，`String.valueOf(Object)` 还会为 `null` 生成文字 `"null"`，它并不是空字符串。

循环累计文本时使用 `StringBuilder`，通过 `append`、`insert`、`delete`、`deleteCharAt`、`setCharAt` 等修改缓冲区，最后 `toString()`。`new StringBuilder("abc").reverse().toString()` 得到 `cba`；`reverse` 按其规定处理字符序列，不是按用户看到的完整字素簇反转，组合符号或 emoji 序列要另行处理。`StringBuilder` 不提供同步保证；`StringBuffer` 的相关方法有同步，但多步组合也不因此自动成为原子业务操作。短小、固定的 `+` 拼接通常直接写最清楚，无需为了实现细节过早改写。字符串的各项边界见 [JDK 24 String 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/lang/String.html)。
