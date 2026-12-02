---
title: Java：用类型参数连接输入与输出
image: ./images/generics-cover.webp
published: 2026-12-02
description: 通过盒子、求和与复制方法理解类型参数、上界、通配符和擦除，让编译器检查输入输出之间的类型关系。
tags: [Java, Java SE]
category: Java
slug: java/generics
series: Java 语言基础
seriesOrder: 18
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E6%B3%9B%E5%9E%8B/
---

一个盒子可以装字符串，也可以装整数。如果字段统一写成 `Object`，每次取出都要强制转换，放错内容也要到运行时才发现。泛型让“放进去的类型”和“取出来的类型”在声明中关联起来，并由编译器检查这种关系。

本文以 JDK 24 为基线，完整示例最低支持 Java 8。泛型是编译期的类型工具，不是为每个类型参数都生成一套完全独立的运行时类。

## 用类型参数保留输入输出关系

`Box<T>` 中的 `T` 是类型变量。声明 `Box<String>` 后，构造器接收字符串，`get()` 返回字符串；调用者无需再把结果从 `Object` 转回 `String`。实际参数必须是引用类型，因此整数使用 `Box<Integer>`，不能使用 `Box<int>`。

保存为 `GenericBoxes.java`：

```java
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class GenericBoxes {
    interface Source<T> { T get(); }

    static final class Box<T> implements Source<T> {
        private final T value;
        Box(T value) { this.value = value; }
        @Override public T get() { return value; }
    }

    static <T> T first(List<T> values) {
        if (values.isEmpty()) { throw new IllegalArgumentException("empty values"); }
        return values.get(0);
    }

    static double sum(List<? extends Number> values) {
        double total = 0;
        for (Number value : values) { total += value.doubleValue(); }
        return total;
    }

    static <T> void copy(List<? extends T> source, List<? super T> target) {
        for (T value : source) { target.add(value); }
    }

    static <T extends Number & Comparable<T>> T larger(T left, T right) {
        return left.compareTo(right) >= 0 ? left : right;
    }

    public static void main(String[] args) {
        Box<String> text = new Box<>("rain");
        Box<Integer> number = new Box<>(1);
        List<Integer> source = Arrays.asList(1, 2, 3);
        List<Number> target = new ArrayList<>();
        copy(source, target);
        System.out.println("first=" + first(Arrays.asList(text.get(), "sun")));
        System.out.println("total=" + sum(source));
        System.out.println("copied=" + target);
        System.out.println("larger=" + larger(2, 4));
        System.out.println("sameRuntimeClass=" + (text.getClass() == number.getClass()));
    }
}
```

编译与运行：

```shell
javac -encoding UTF-8 GenericBoxes.java
java GenericBoxes
```

输出：

```text
first=rain
total=6.0
copied=[1, 2, 3]
larger=4
sameRuntimeClass=true
```

`Source<T>` 说明泛型也可用于接口，`Box<T>` 在实现它时继续传递类型变量。`new Box<>("rain")` 的菱形语法让编译器推断构造处参数，但变量左侧仍明确记录其类型。

## 泛型方法声明自己的参数

`static <T> T first(List<T> values)` 的 `<T>` 放在返回类型之前，这是该方法自己的类型变量，不需要外围类先声明 `T`。调用者传入 `List<String>`，返回类型就对应字符串。类型关系由参数和返回值共同约束，并不是看到变量名 `T` 就自动推断所有含义。

泛型类上的类型参数属于实例类型，不能直接用在静态字段或静态方法签名中表达“所有实例的那个 T”，因为不同实例可以有不同类型参数。静态方法需要时应像 `first` 一样声明自己的参数。多个类型变量可写成 `<K,V>`，名称只是约定，复杂含义适合用更清楚的名字。

## 上界允许方法使用哪些操作

没有显式上界的 `T` 上界是 `Object`，所以只能依赖其公共能力。`<T extends Number>` 限定为数值类型，方法体才能调用 `doubleValue()`。这里的 `extends` 同时用于类或接口上界，不写 `implements`。

`larger` 使用 `<T extends Number & Comparable<T>>`，既要求是数值，又要求能与自身类型比较。多个上界里，若有类，上界列表只能有一个类且必须放在最前。约束越强，调用者可传的类型越少，应只表达方法真正需要的能力。

## 参数化类型不是自动协变

虽然 `Integer` 是 `Number` 的子类，`List<Integer>` 却不是 `List<Number>` 的子类。若允许这种赋值，拿到 `List<Number>` 的代码就能往原整数列表放入 `Double`，破坏整数列表的约束。`Box<Integer>` 与 `Box<Number>` 也遵循同样原则。

这与 Java 数组的协变模型不同：数组允许某些向上赋值，但运行时仍检查元素存储类型，错误时可能抛出 `ArrayStoreException`。不能拿数组的直觉套在泛型集合上。

## 用通配符表达读入与写出

`List<? extends Number>` 表示元素是某一种未知的 `Number` 子类型，可以安全读成 `Number`，却不能随意加入一个 `Integer`，因为实际对象可能是 `List<Double>`。`sum` 只读取数值，所以这个签名既接收整数列表，也接收其他数值列表。

`List<? super Integer>` 表示元素类型是 `Integer` 或其某个父类型，可以放入整数，但读取时通常只能安全视为 `Object`。复制方法因此让来源使用 `? extends T`，让目标使用 `? super T`：来源提供 `T`，目标接收 `T`。这就是常说的 producer extends、consumer super，前提是从当前方法的角度判断谁提供、谁接收。

`List<?>` 表示未知元素类型，可以遍历读取成 `Object`，一般不能加入除 `null` 外的任意非空对象。通配符不等于“关闭检查”，也不能在 `new` 表达式中随便写成 `new Box<?>`；它主要用于描述已存在的未知参数化类型。

## 泛型检查有明确的前提

示例的复制方法会向目标追加元素，因此目标必须支持修改；若传入不可变列表，类型完全正确仍会在操作时失败。来源和目标还应避免是同一个会在遍历时被扩展的列表，否则可能触发并发修改检测。泛型证明的是元素类型关系，不会自动证明容量、可变性、并发条件或业务内容正确，这些前提仍需要方法文档和实现共同维护。

## 擦除限制了哪些运行时操作

大多数泛型信息通过擦除转换为上界或 `Object`，编译器在需要处插入检查和转换。`Box<String>` 与 `Box<Integer>` 在本例中拥有同一个运行时类。从 `Object` 或未知类型实参的引用出发，不能用 `instanceof Box<String>` 动态验证元素类型；可以检查 `Box<?>`，但这只确认它是某种盒子，不证明里面是字符串。

这不表示 `instanceof` 右侧永远只能写可具体化类型。**Java 16 起**，在编译期已有足够类型关系、转换不需要未检查操作时，也允许下面的判定：

```java
List<Integer> values = new ArrayList<>();
boolean isArrayList = values instanceof ArrayList<Integer>;
```

这里编译器已经知道元素类型为 `Integer`，运行时只需确认具体列表实现；它没有重新检查每个元素或恢复被擦除的实参。本篇完整程序仍可用 Java 8 编译，这两行补充形式则需要 Java 16 或以上。准确限制见 [JLS 24 的 instanceof 规则](https://docs.oracle.com/javase/specs/jls/se24/html/jls-15.html#jls-15.20.2)。

同样不能直接 `new T()`、`new T[10]`，也不能让两个方法仅靠 `List<String>` 与 `List<Integer>` 区分重载，因为擦除后签名冲突。若需要构造对象，可显式接收工厂；需要存储元素，通常优先用集合而不是未经检查的泛型数组。

原始类型 `Box` 会绕过一部分检查，未检查强转可能造成堆污染，最终在看似无关的读取处触发 `ClassCastException`。保持编译器警告可见，优先修正接口关系，而不是大范围抑制警告。参数化类型、通配符与擦除规则见 [Java SE 24 类型规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-4.html#jls-4.5)。
