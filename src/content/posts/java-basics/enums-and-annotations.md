---
title: Java：用枚举表达状态并标注代码
image: ./images/enums-and-annotations-cover.webp
published: 2026-12-02
description: 用枚举限定订单状态、给每个状态提供行为，再通过运行时注解标注方法，避免 ordinal 和无效元数据的误用。
tags: [Java, Java SE]
category: Java
slug: java/enums-and-annotations
series: Java 语言基础
seriesOrder: 11
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E6%9E%9A%E4%B8%BE%E4%B8%8E%E6%B3%A8%E8%A7%A3/
---

订单状态若直接保存为字符串，`"paid"`、`"PAID"`、`"pay"` 都能混入系统。有限候选值适合用枚举表达，编译器会帮你挡住拼错的状态。注解处理另一类问题：给代码附加可供工具读取的元数据，而不是把业务状态塞进注释文本。

本文以 JDK 24 为基线，完整示例最低支持 Java 8，不启用预览。

## 把允许的状态变成类型

`enum State { NEW, PAID, SENT }` 定义三个固定实例。外部不能任意 `new State()`，状态变量也不能直接赋一个字符串。Java 5 以前可以用私有构造器加 `public static final` 实例近似表达，但语言枚举提供了更完整的类型检查、遍历与序列化支持，现代代码直接使用 `enum` 更清楚。

枚举常量写在其他成员之前；后面还有字段和方法时，用分号结束常量列表。常量可以各自传入构造参数。枚举构造器不能公开，通常显式写 `private`，也可以省略这个修饰符。它隐式继承 `Enum`，不能再任意继承另一个类，但可以实现接口。

## 让状态携带行为并读取一项注解

保存为 `OrderStateDemo.java`：

```java
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

public class OrderStateDemo {
    interface Transition { State next(); }

    enum State implements Transition {
        NEW("N") { public State next() { return PAID; } },
        PAID("P") { public State next() { return SENT; } },
        SENT("S") { public State next() { return SENT; } };

        private final String code;
        private State(String code) { this.code = code; }
        String code() { return code; }
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @interface Label { String value(); }

    @Label("dispatch")
    public static void dispatch() { }

    public static void main(String[] args) throws ReflectiveOperationException {
        for (State state : State.values()) {
            System.out.println(state.name() + " -> " + state.next().name());
        }
        System.out.println("code=" + State.PAID.code());
        System.out.println("parsed=" + State.valueOf("PAID"));
        Label label = OrderStateDemo.class.getMethod("dispatch").getAnnotation(Label.class);
        System.out.println("label=" + label.value());
    }
}
```

运行：

```shell
javac -encoding UTF-8 OrderStateDemo.java
java OrderStateDemo
```

输出：

```text
NEW -> PAID
PAID -> SENT
SENT -> SENT
code=P
parsed=PAID
label=dispatch
```

每个常量各自实现 `next()`，共享的 `code` 则由构造器初始化。这适合很小且稳定的状态转换表。实际订单还可能禁止重复付款、要求权限或记录时间；这些上下文不宜全部塞进枚举常量，通常由订单对象或服务执行转换并验证前置条件。

## 名字、显示文本和存储编码分开

`State.values()` 返回所有常量组成的新数组，顺序与声明顺序一致。`State.valueOf("PAID")` 按精确名称查找，区分大小写；未知名字会抛出 `IllegalArgumentException`，空引用还会失败。处理外部输入时，应明确验证和错误提示，不能假定永远有效。

`name()` 是声明时的名称，`toString()` 可被覆盖成友好的显示文字。`ordinal()` 是从零起的声明位置，一旦调整顺序就会改变，不适合长期存入数据库或用作稳定接口编码。示例专门定义 `N/P/S` 编码，若需要反向解析，还应提供检查重复和未知值的查找逻辑。

枚举常量可以用 `==` 比较身份；同一个枚举类型的同名常量具有唯一性。按名称持久化比位置更直观，但重命名仍是接口变更。为兼容已有数据，使用明确稳定的业务编码往往更可控。

## 注解需要声明、使用和读取者

`@interface Label` 定义注解类型，其中 `String value()` 是一个元素，不是通常意义上带实现的方法。使用 `@Label("dispatch")` 为它赋值。没有编译器、注解处理器或运行时代码读取它，这个标记就不会自动发送消息或改变订单状态。

`@Target(ElementType.METHOD)` 限定使用位置。`@Retention(RetentionPolicy.RUNTIME)` 让注解信息保留到运行时，示例才能通过反射读到它；`SOURCE` 只供源码阶段使用，`CLASS` 保留在类文件但不保证运行时反射可见，未指定时默认是 `CLASS`。

注解元素可用的类型有规定，例如基本类型、字符串、类字面量、枚举、其他注解及这些类型的数组，不能随意放一个运行时创建的业务对象。值也通常需要编译期可用，不能把它当任意参数注入机制。

## 元数据不会自动沿所有关系传播

运行时能够读取一个注解，不代表它会自动继承到所有子类、重写方法或接口实现上。`@Inherited` 只对它规定的类注解继承查询起作用，不是方法注解的通用传播开关。设计工具时应明确是只读直接标注，还是主动遍历父类型并合并规则；否则同一个标记在不同位置可能产生意外差异。

同一种注解重复使用也需要相应的可重复注解声明，不能仅把同一行复制两次。枚举可以在 `switch` 中作为分支值，但增加新常量后，所有依赖穷尽状态的逻辑都值得复查。采用枚举带来的收益正是让候选集合显式可查，而不是让状态扩展从此无需维护。

## 先用好编译器已有的注解

`@Override` 要求方法确实覆盖或实现父类型方法，能及时发现拼写错误；它本身不是实现多态的开关。`@Deprecated` 标出不建议继续使用的 API，应配合文档说明替代方案、版本和原因。`@SuppressWarnings` 只抑制指定类别的编译警告，不能修复代码错误，范围应尽量小并解释理由。

不要为了消除一个未经检查的泛型警告就在整个类上放大范围抑制。先检查类型设计是否可以表达正确关系；只有确实知道安全依据时，才保留局部标记。枚举和注解的正式定义分别见 [Java SE 24 枚举规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-8.html#jls-8.9)与[注解类型规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-9.html#jls-9.6)。
