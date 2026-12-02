---
title: Java：分清共享状态和初始化顺序
image: ./images/static-and-initialization-cover.webp
published: 2026-12-02
description: 通过可观察输出区分类初始化和实例初始化，正确使用 static、初始化块、构造器与静态导入。
tags: [Java, Java SE]
category: Java
slug: java/static-and-initialization
series: Java 语言基础
seriesOrder: 9
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E9%9D%99%E6%80%81%E5%8F%98%E9%87%8F%E5%92%8C%E9%9D%99%E6%80%81%E6%96%B9%E6%B3%95%EF%BC%88static%EF%BC%89/
---

一个计数器记录“总共创建过几张票”，另一项数据记录“当前这张票的编号”。如果把两者都写成普通字段，每张票就会有各自独立的总数；如果全部写成 `static`，所有票又会争用同一个编号。先确定状态属于类还是属于某个实例，初始化顺序才能变得清楚。

本文以 JDK 24 为基线，示例最低支持 Java 8。程序仅用于观察单线程初始化，计数器不提供并发安全保证。

## 类成员与实例成员分别属于谁

`static int count` 属于类，在同一类加载身份下被它的实例共享。`int id` 则属于对象，每次 `new` 都有一份。使用 `Ticket.count` 比通过某个对象访问静态字段更清楚，也避免给读者造成“值来自这张票”的错觉。

静态方法没有当前实例，因此没有可直接使用的 `this`。它可以访问类的静态成员，也可以在拿到某个对象后访问该对象允许访问的实例成员；“静态方法只能访问静态数据”并不是完整规则。

实例方法则已经有当前对象，既可以使用自己的字段，也可以使用静态成员。不要因为 `main` 是静态的，就把它调用到的所有业务字段也改成静态。

## 把初始化动作打印出来

保存为 `InitializationDemo.java`：

```java
public class InitializationDemo {
    static int trace(String message) {
        System.out.println(message);
        return 0;
    }

    static class Parent {
        static { trace("parent static"); }
        int parentValue = trace("parent field");
        { trace("parent block"); }
        Parent() { trace("parent constructor"); }
    }

    static class Ticket extends Parent {
        static int count;
        static { trace("child static"); }
        int value = trace("child field");
        final int id;
        { trace("child block"); }
        Ticket() {
            id = ++count;
            trace("child constructor");
        }
    }

    public static void main(String[] args) {
        Ticket first = new Ticket();
        Ticket second = new Ticket();
        System.out.println("ids=" + first.id + "," + second.id);
        System.out.println("count=" + Ticket.count);
    }
}
```

运行命令：

```shell
javac -encoding UTF-8 InitializationDemo.java
java InitializationDemo
```

输出：

```text
parent static
child static
parent field
parent block
parent constructor
child field
child block
child constructor
parent field
parent block
parent constructor
child field
child block
child constructor
ids=1,2
count=2
```

第一次创建 `Ticket` 时先发生父类和子类的类初始化，所以两条 `static` 输出只出现一次。创建第二个实例时，它们不再出现；字段初始化、实例块和构造器却各执行一次。

## 同一类内部按文字顺序初始化

静态字段的显式初始化表达式与静态初始化块按源码中的顺序执行。实例字段的显式初始化表达式与实例初始化块也按源码顺序执行，所以父类的 `parent field` 在 `parent block` 前。

实例创建还涉及为字段设置默认值，再沿构造链完成初始化。本例先完成父类字段、块与构造器，再执行子类的相应动作。子类字段初始化完之后，才进入子类构造器的其余语句。若构造器用 `this(...)` 委托到本类另一个构造器，实例初始化也不会因为委托链重复执行多次。

本例采用无需预览开关的普通构造器写法。把执行次序画成“父类完整部分 → 子类完整部分”有助于阅读，但不要在父构造器里调用可覆盖方法来测试子类：那时子类字段可能还是 0 或 `null`，会得到看似反常的结果。

## 加载与初始化不是同一阶段

程序拿到类型相关信息，不意味着立即执行全部静态代码。创建实例、调用类声明的静态方法、访问或赋值它声明的某些静态字段，都是常见的初始化触发点；读取编译期常量则可能已由编译器内联，不触发声明类的初始化。

不能为了得到“初始化一次”的效果，往静态块塞入不可预测的网络请求。静态初始化失败可能表现为 `ExceptionInInitializerError`，还会影响后续对该类的使用。初始化适合建立稳定、简短的类内状态，昂贵或可失败的外部工作最好提供显式入口。

通常说类初始化“一次”，其前提是同一个类加载器定义的那一个类身份；不同类加载器可以定义同名而不同的类。不要由此推导出一个静态字段天然是跨进程或跨服务的全局存储。更完整的加载阶段可以在反射与类加载专题中继续学习。

## 选择字段、构造器还是初始化块

简单初值直接写在字段声明旁最容易查找。需要构造参数的规则放在构造器中；多个构造入口可以用委托集中逻辑。实例初始化块可用于共同动作，但过多块会让初始化分散，读者必须沿源码来回寻找，一般不如清楚的构造器或私有辅助方法。

常量通常写成 `static final`。但 `static final` 引用只保证引用不重新赋值，不保证对象内容不变；共享可变集合仍需保护。`count++` 也不是一个不可分割的并发操作，多线程创建实例时应使用合适的原子计数或同步方式。

静态导入 `import static java.lang.Math.max;` 可以在代码中直接写 `max(a,b)`。它只缩短名称，不会改变权限、初始化规则或把方法复制到当前类。两个静态导入出现同名方法时可能产生歧义；来源不明显时保留 `Math.max` 更方便阅读。

类和实例初始化的执行规则见 [Java SE 24 执行规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-12.html#jls-12.4)。
