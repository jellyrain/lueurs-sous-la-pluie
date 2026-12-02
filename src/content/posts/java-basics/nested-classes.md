---
title: Java：为局部任务组织嵌套类
image: ./images/nested-classes-cover.webp
published: 2026-12-02
description: 根据是否需要外部实例选择成员内部类或静态嵌套类，用局部类和匿名类完成一次性任务，并解释捕获与 this。
tags: [Java, Java SE]
category: Java
slug: java/nested-classes
series: Java 语言基础
seriesOrder: 10
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E5%86%85%E9%83%A8%E7%B1%BB/
---

音乐厅有座位标记，也有每次检票时临时生成的提示。座位只在音乐厅内部有意义，但检票结果并不一定需要保存整个音乐厅对象。嵌套类可以把相关类型放在一起；是否写 `static`，决定它是否隐式关联一个外部实例。

本文以 JDK 24 为基线；示例在非静态内部类中声明静态字段，最低使用 **Java 16**。这一限制已经放宽，不能继续套用早期版本“内部类只能声明静态常量”的规则。

## 先区分四种声明位置

| 形式 | 声明位置与含义 |
| --- | --- |
| 静态嵌套类 | 在类中声明并加 `static`，没有隐式外部实例 |
| 成员内部类 | 在类中声明且非静态，与一个外部实例关联 |
| 局部类 | 在方法或块中有名字，名字仅在局部范围可见 |
| 匿名类 | 在表达式里直接提供某个父类型的实现，不单独命名 |

严格说，静态嵌套类不是 inner class；日常把它们统称“内部类”容易遮住这个差别。嵌套并不意味着代码会融合成一个大类，编译后通常有多个类文件，文件名常带 `$`，不要让业务代码依赖匿名类编译编号。

## 运行一次音乐厅检票

保存为 `NestedDemo.java`：

```java
public class NestedDemo {
    static class Hall {
        private final String name;
        Hall(String name) { this.name = name; }

        class Seat {
            static int created;
            private final String name;
            Seat(String name) { this.name = name; created++; }
            String label() { return Hall.this.name + ":" + this.name; }
        }

        String welcome(String visitor) {
            class Greeting {
                String text() { return "welcome:" + visitor; }
            }
            return new Greeting().text();
        }

        Runnable checker() {
            return new Runnable() {
                @Override public void run() {
                    System.out.println("checked=" + Hall.this.name);
                }
            };
        }
    }

    static final class Ticket {
        final int number;
        Ticket(int number) { this.number = number; }
    }

    public static void main(String[] args) {
        Hall hall = new Hall("Rain Hall");
        Hall.Seat seat = hall.new Seat("A3");
        System.out.println(seat.label());
        System.out.println("ticket=" + new Ticket(7).number);
        System.out.println(hall.welcome("Mio"));
        hall.checker().run();
        System.out.println("seats=" + Hall.Seat.created);
    }
}
```

运行：

```shell
javac -encoding UTF-8 NestedDemo.java
java NestedDemo
```

输出：

```text
Rain Hall:A3
ticket=7
welcome:Mio
checked=Rain Hall
seats=1
```

`hall.new Seat("A3")` 显式选择座位关联的音乐厅。`new Ticket(7)` 不需要先提供音乐厅对象，因为 `Ticket` 是静态嵌套类。前者可以直接访问外部实例的私有名称，后者则没有一个自动可用的 `Hall.this`。

## 成员内部类持有外部实例的上下文

当内部类与外部类存在同名字段时，`this.name` 指内部类自己的字段，`Hall.this.name` 指对应外部实例字段。没有同名冲突时可以省略限定，但必要时写完整能让来源更清楚。

外部类若要使用某个内部对象的实例方法，也需要先拿到相应内部对象；“放在一起”并不意味着外部类自动拥有所有内部实例。成员内部类可以有构造器、实现接口、继承别的类，也能使用 `private`、`protected` 等成员访问权限。

内部类对象可能比外部调用活得更久，关联的外部实例也可能因此被间接保留。只需要一个独立数据结果时，优先考虑静态嵌套类，减少不必要的关联。这里的 `Seat.created` 只是展示 Java 16 后允许的静态成员，静态方法里仍然没有自动的外部实例。

## 局部类捕获的是可用的局部值

`welcome` 方法里的 `Greeting` 只在该方法作用域内可见。它读取参数 `visitor`；参数没有被重新赋值，因此属于 effectively final，局部类可以捕获它。编译器没有偷偷把变量声明改成 `final`，而是检查它在这段程序里是否保持了单次赋值的性质。

如果在后面给 `visitor` 再赋值，就会破坏条件并导致编译错误。被捕获的是引用时，对象本身仍可能可变；“引用没有重新赋值”不代表“对象内容永远不变”。为了绕开检查而用单元素数组共享可变状态，常常会让并发和生命周期更难理解。

局部类不能像成员类那样加 `public` 或 `private` 访问修饰符。是否能访问外部实例，取决于它处于实例上下文还是静态上下文；它也有自己的 `this`，与外部对象仍是不同概念。

## 名字的可见性与对象寿命分开看

局部类的名字离开方法就不可见，但从方法返回的接口对象仍可以在外部使用，示例的 `Runnable` 正是如此。返回值暴露的是稳定接口，调用者不需要知道实现类叫什么。嵌套本身也不构成独立的模块边界：若很多外部代码都必须了解某个嵌套类型，给它独立文件和清楚的公开契约，通常比继续扩大外部类更容易维护。

## 匿名类适合短小的一次性实现

`new Runnable() { ... }` 创建一个实现 `Runnable` 的匿名类实例，由 `checker()` 返回。主程序中的 `hall.checker().run()` 是普通同步调用，没有启动新线程；若先用 `Runnable check = hall.checker()` 保存结果，再执行 `new Thread(check).start()`，才会进入另一个并发问题。

匿名类没有可声明的类名，所以不能像具名类那样写同名构造器；必要的初始动作可以借助字段或实例初始化块。它既能实现接口，也能继承一个类；给父类构造器的实参写在 `new Parent(args)` 的括号里。

匿名类中的 `this` 指匿名对象。Lambda 则不引入同样的 `this` 绑定，这是两者不能机械替换的重要区别。函数式接口的一次性实现通常可以写成 Lambda；需要额外字段、多个方法或特殊继承时，匿名类仍有用途。实现开始变长、需要重复创建或独立测试时，应考虑具名类型。

现代内部类的静态成员规则见 [Java SE 24 内部类与外部实例规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-8.html#jls-8.1.3)。
