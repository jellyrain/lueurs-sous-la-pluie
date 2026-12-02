---
title: Java：把数据和操作放进类
image: ./images/classes-and-methods-cover.webp
published: 2026-12-02
description: 围绕花店订单定义对象、字段和方法，理解重载、可变参数、传值、命令行参数及递归的结束条件。
tags: [Java, Java SE]
category: Java
slug: java/classes-and-methods
series: Java 语言基础
seriesOrder: 5
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E6%8F%8F%E8%BF%B0/
---

花店要同时处理几份订单。每份订单有花名和数量，也可以追加数量、生成摘要。若用两个平行数组存名字和数量，就必须处处保证相同下标仍代表同一份订单。用类把一份订单的数据和操作放在一起，能让这个关系由代码结构表达出来。

本文以 JDK 24 为基线，示例最低支持 Java 8。先观察对象如何工作，再在下一篇给状态加上访问控制和有效性检查。

## 类描述结构，对象保存各自状态

`Order` 是一种类型，声明有哪些字段、方法和构造器；`new Order("Lily", 1)` 创建它的一个实例。创建第二个对象，不会自动共享第一个对象的实例字段。变量 `first` 则保存对象引用，不是把整个对象直接装进变量。

字段声明在类中、方法外；局部变量声明在方法或语句块中，形参也是方法自己的变量。字段有默认值，局部变量必须在读取前赋值。字段的生命周期与对象有关，局部变量的作用域由声明所在结构决定，不能把变量的作用域简单理解成“那块内存永远存在”。

## 运行一个包含多个订单的程序

保存为 `FlowerShop.java`。为了能单文件编译，订单类放在主类中，写成静态嵌套类；当前先关注它的字段和方法。

```java
public class FlowerShop {
    static class Order {
        String flower;
        int quantity;

        Order(String flower, int quantity) {
            this.flower = flower;
            this.quantity = quantity;
        }

        void add() { add(1); }
        void add(int amount) { quantity += amount; }
        String summary() { return flower + ":" + quantity; }
    }

    static void changeNumber(int number) { number = 100; }

    static void addOne(Order order) {
        order.add();
        order = new Order("Ignored", 100);
    }

    static int total(int... quantities) {
        int sum = 0;
        for (int quantity : quantities) { sum += quantity; }
        return sum;
    }

    static int factorial(int n) {
        if (n < 0 || n > 12) {
            throw new IllegalArgumentException("n must be between 0 and 12");
        }
        return n == 0 ? 1 : n * factorial(n - 1);
    }

    public static void main(String[] args) {
        Order first = new Order("Lily", 1);
        Order second = new Order("Rose", 2);
        first.add();
        addOne(first);
        for (Order order : new Order[]{first, second}) {
            System.out.println(order.summary());
        }
        int outside = 9;
        changeNumber(outside);
        System.out.println("outside=" + outside);
        System.out.println("varargs=" + total(1, 2, 3));
        System.out.println("factorial=" + factorial(5));
        System.out.println("args=" + args.length);
    }
}
```

编译与运行：

```shell
javac -encoding UTF-8 FlowerShop.java
java FlowerShop
```

输出：

```text
Lily:3
Rose:2
outside=9
varargs=6
factorial=120
args=0
```

`first.add(2)` 只改变百合订单。`new Order[]{first, second}` 创建对象数组，里面保存两个引用；如果只写 `new Order[2]`，两个元素起初都是 `null`，并不会替你创建订单对象。

## 方法的输入、返回值与调用

`void add(int amount)` 接收一个整数，不返回值；`String summary()` 无形参，返回字符串。返回类型不是 `void` 时，所有能够正常结束的路径都必须提供兼容的返回值。`return` 会结束当前方法，不能在它后面无条件再写可执行语句。

实例方法需要对象作为调用目标，例如 `first.summary()`；它可以直接访问当前对象的实例字段。`main`、`total`、`factorial` 是静态方法，不需要某个订单对象。方法可以调用源码中写在自己后面的另一个方法，编译器并不要求方法按照调用顺序排列。

`add()` 与 `add(int)` 是重载：同名而参数列表不同。编译器根据实参的数量、类型和可用转换决定选哪个；只改返回类型无法构成重载。重载选择不是运行时根据对象内容猜测，也要避免同时设计太多装箱、可变参数和近似类型的重载，使调用产生歧义。

## Java 只有传值

调用 `changeNumber(outside)` 时，形参获得数值 9 的副本。形参变成 100，不会改变调用者的局部变量，所以输出仍是 9。

引用同样按值复制。`addOne(first)` 获得的是引用的副本，两边起初指向同一对象，因此 `order.add()` 可以改变调用者看到的对象。接着给形参重新赋一个新对象，只改变方法内部引用，调用者的 `first` 仍指向原订单。

不要把后一种情况叫“按引用传递”。若把数组传给方法，修改数组元素同样可见，重新给数组形参赋一个新数组则不可见。`String`、`Integer` 的不可变性意味着无法通过方法改变对象内容，但它们没有采用另一套参数传递规则。

## 可变参数仍然是数组

`total(int... quantities)` 可以接收 `total(1, 2, 3)`，也能接收已有的 `int[]`；方法体里 `quantities` 就是数组。一个参数列表只能有一个可变参数，并且必须排在最后。它也允许零个值，此时是空数组，循环不会执行。

`main(String[] args)` 则由启动器接收命令行参数。运行 `java FlowerShop morning "two roses"` 会让 `args.length` 变成 2；引号把含空格的文字组成一个参数，引号本身通常由终端处理。参数仍是字符串，若需要整数，必须解析并处理非法输入。

## 递归必须逐步接近结束条件

`factorial` 通过 `n * factorial(n - 1)` 把问题缩小到 `n == 0`。没有结束条件会不断调用自己，最终可能触发 `StackOverflowError`；有结束条件但输入过大，也可能先耗尽调用栈。示例限制在 0 到 12，既保持递归很浅，也避免 `int` 阶乘溢出。直接递归和 A 调 B、B 再调 A 的间接递归，都需要这样的终止论证。

把任务分给对象并不消除步骤：`add` 里仍然有顺序计算。封装负责隐藏和保护状态，继承表达合适的类型关系，多态让相同操作有不同实现；是否使用这些结构，要看它们是否让问题更清楚。方法、字段和构造器规则见 [Java SE 24 类规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-8.html)。
