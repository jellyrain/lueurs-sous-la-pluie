---
title: Java：让不同对象响应同一种操作
image: ./images/inheritance-and-polymorphism-cover.webp
published: 2026-12-02
description: 用步行和自行车配送理解 extends、重写与动态派发，分清字段隐藏、静态方法、类型转换和 Object 的边界。
tags: [Java, Java SE]
category: Java
slug: java/inheritance-and-polymorphism
series: Java 语言基础
seriesOrder: 7
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E7%BB%A7%E6%89%BF/
---

订单可以步行送达，也可以骑车送达。调用者只想知道“执行配送会得到什么结果”，不想在每个地方写一遍交通方式判断。把共同的调用入口放在父类型，再让不同子类型提供实现，就能在同一段遍历代码里处理不同对象。

本文以 JDK 24 为基线；示例使用 **Java 16 正式支持的 `instanceof` 模式变量**，最低版本为 16，不启用预览。

## 先判断是否真有可替换关系

`BikeDelivery extends Delivery` 表示自行车配送是一种配送。继承不只是复用几行代码，还承诺子类能放进父类型的位置，继续满足调用者对该行为的预期。如果只是两种对象恰好都需要一个计费函数，提取独立对象或方法可能比继承更合适。

Java 的类只能直接继承一个父类，可以形成多层继承，也可以有多个兄弟子类。没有显式写 `extends` 的普通类通常直接继承 `Object`。父类的构造器不会被继承，父类的私有成员也不成为子类继承的可访问成员；父类定义的那部分状态仍由其自己的方法和构造过程维护。

## 通过同一个类型调用不同实现

保存为 `DeliveryDemo.java`：

```java
import java.util.Objects;

public class DeliveryDemo {
    static class Delivery {
        String label = "base";
        private final int distance;
        Delivery(int distance) { this.distance = distance; }
        String description() { return ":" + distance; }
        static String kind() { return "base"; }
        @Override public boolean equals(Object other) {
            if (other == null || getClass() != other.getClass()) { return false; }
            return distance == ((Delivery) other).distance;
        }
        @Override public int hashCode() { return Objects.hash(getClass(), distance); }
    }

    static final class BikeDelivery extends Delivery {
        String label = "bike";
        BikeDelivery(int distance) { super(distance); }
        @Override String description() { return "bike" + super.description(); }
        String basket() { return "flowers"; }
    }

    static final class WalkDelivery extends Delivery {
        WalkDelivery(int distance) { super(distance); }
        @Override String description() { return "walk" + super.description(); }
    }

    public static void main(String[] args) {
        Delivery selected = new BikeDelivery(5);
        Delivery[] deliveries = {selected, new WalkDelivery(2)};
        for (Delivery delivery : deliveries) {
            System.out.println(delivery.description());
        }
        System.out.println("field=" + selected.label);
        System.out.println("kind=" + Delivery.kind());
        if (selected instanceof BikeDelivery bike) {
            System.out.println("basket=" + bike.basket());
        }
        System.out.println("same=" + selected.equals(new BikeDelivery(5)));
    }
}
```

运行：

```shell
javac -encoding UTF-8 DeliveryDemo.java
java DeliveryDemo
```

输出：

```text
bike:5
walk:2
field=base
kind=base
basket=flowers
same=true
```

数组元素的声明类型都是 `Delivery`，但调用 `description()` 时分别执行骑车和步行对象的实现。这是实例方法的动态派发。`super.description()` 让子类复用父类那部分描述，再增加自己的内容。

## 重写、重载和隐藏各不相同

重写要有相匹配的方法签名。`@Override` 让编译器帮忙检查拼写和参数是否正确；如果误写成带额外参数的 `description(int)`，那是另一个重载，并未替代原方法。

重写后的方法不能缩小访问权限。引用返回类型可以协变为更具体的类型，基本类型与 `void` 则不能随便改。受检异常也不能比父方法承诺的范围更宽；运行时异常没有同样的声明限制。`private` 方法不参与子类重写，`final` 方法禁止重写。

字段不是动态派发。示例中 `selected.label` 根据变量的声明类型找到父字段，因此是 `base`，即使对象是自行车配送。子类的同名字段叫隐藏，不是覆盖，容易造成误读，应尽量避免。

静态方法同样不按对象实际类型派发，示例明确使用 `Delivery.kind()`。若允许同名静态方法，称为隐藏。不要通过对象表达式调用静态方法来暗示存在多态。

## 构造链保证父类先建立自己的部分

子类构造器通过 `super(distance)` 选择直接父类的构造器。本文采用无需预览的传统结构，将它放在构造器首条语句。没有显式委托时，编译器通常尝试 `super()`；父类没有可访问的无参构造器，就需要显式传入必要参数。

`super` 不是“另一个独立父对象”，而是访问当前对象父类成员与构造过程的语言形式。`this` 代表当前对象，两者都不能直接用于静态上下文。访问父类私有字段应通过其允许的方法，不能因为继承关系就绕开封装。

## 转换不会改变对象本身

`Delivery selected = new BikeDelivery(5)` 是向上转换，不创建第二个对象。反方向的强制转换也不会把步行对象变成自行车对象，类型不匹配时会抛出 `ClassCastException`。

`selected instanceof BikeDelivery bike` 在匹配成功时得到已验证的变量 `bike`，只在其有效作用域内使用。`null instanceof BikeDelivery` 为 `false`。若每次执行共同操作都必须先检查所有子类型再强转，通常说明父类型缺少真正需要的契约；这里的额外检查只是读取自行车独有的篮筐信息。

## 子类仍要满足父类型的承诺

调用者若按“任何非负距离都可配送”使用父类型，某个子类就不应无说明地只允许偶数距离。子类可以更高效或采用不同路线，但不能让公共契约忽然失效。字段隐藏和到处强制转换经常是这种不匹配的信号。只有确实存在稳定的可替换关系时再引入继承，能比事后不断补类型判断更好地控制复杂度。

## Object、相等与 final

示例中的 `equals` 以具体类型和距离定义值相等，相应的 `hashCode` 使用相同字段。这两个方法应成对维护：相等对象必须有相同哈希值，但相同哈希值不保证相等。`Object` 默认的 `equals` 比较对象身份，`toString` 的默认形式也不是领域摘要，可按实际需要重写。

`final class` 不能再被继承，`final` 方法不能重写，`final` 变量不能重新赋值；三者约束的对象不同。`native` 则表示方法实现由本地代码提供，并不改变使用父类型调用的基本规则，也不保证实现语言一定是 C。业务建模不需要靠它实现多态。

继承与方法重写的正式规则见 [Java SE 24 类规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-8.html)。
