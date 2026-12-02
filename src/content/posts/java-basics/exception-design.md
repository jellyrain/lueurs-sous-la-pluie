---
title: Java：为失败设计清楚的方法契约
image: ./images/exception-design-cover.webp
published: 2026-12-02
description: 用订座接口区分非法参数与可恢复业务失败，设计 throw、throws、自定义异常和 cause，保证失败不破坏状态。
tags: [Java, Java SE]
category: Java
slug: java/exception-design
series: Java 语言基础
seriesOrder: 17
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%BC%82%E5%B8%B8/%E6%8A%9B%E5%87%BA%E5%BC%82%E5%B8%B8%EF%BC%88throw%EF%BC%89/
---

订座请求可能因为数量为负被拒绝，也可能因为剩余座位不足而失败。前者通常是调用方式有问题，后者则是正常业务中可能发生、需要让用户重新选择的结果。方法的失败契约应让调用者知道能恢复什么，而不是只写一个含糊的 `throws Exception`。

本文以 JDK 24 为基线，示例最低支持 Java 8，不启用预览。它只演示单线程内存对象，实际订票系统还需要事务、并发控制和幂等设计。

## 先定义成功与失败后的状态

方法 `reserve(quantity)` 成功时扣减对应座位，失败时库存保持原值。负数或零是非法参数，抛出 `IllegalArgumentException`；数量合法但库存不足，抛出可识别的 `SeatUnavailableException`。

异常类型表达调用者可能采取的分支，message 则补充上下文。不要让调用者通过匹配 `"not enough seats"` 这样的英文句子判断错误类别，因为文案可能本地化或调整。

## 写一份能观察失败状态的程序

保存为 `BookingDemo.java`：

```java
public class BookingDemo {
    static final class SeatUnavailableException extends Exception {
        private static final long serialVersionUID = 1L;
        SeatUnavailableException(String message) { super(message); }
        SeatUnavailableException(String message, Throwable cause) { super(message, cause); }
    }

    static final class Booking {
        private int available;
        Booking(int available) {
            if (available < 0) { throw new IllegalArgumentException("negative capacity"); }
            this.available = available;
        }
        void reserve(int quantity) throws SeatUnavailableException {
            if (quantity <= 0) { throw new IllegalArgumentException("quantity must be positive"); }
            if (quantity > available) {
                throw new SeatUnavailableException("not enough seats");
            }
            available -= quantity;
        }
        int available() { return available; }
    }

    static int parseQuantity(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("quantity must be an integer", e);
        }
    }

    public static void main(String[] args) {
        Booking booking = new Booking(3);
        try {
            booking.reserve(2);
            System.out.println("booked=2");
            booking.reserve(3);
        } catch (SeatUnavailableException e) {
            System.out.println("failed=" + e.getMessage());
        }
        System.out.println("available=" + booking.available());
        try {
            parseQuantity("two");
        } catch (IllegalArgumentException e) {
            System.out.println("cause=" + e.getCause().getClass().getSimpleName());
        }
    }
}
```

运行命令：

```shell
javac -encoding UTF-8 BookingDemo.java
java BookingDemo
```

输出：

```text
booked=2
failed=not enough seats
available=1
cause=NumberFormatException
```

第一次预订从三个座位扣掉两个，第二次请求三个座位被拒绝，剩余仍然是一个。失败检查发生在状态修改之前，这一点与异常类型选择同样重要：即使调用者捕获了异常，也不能挽回一个已经被错误修改的对象。

## throw 执行动作，throws 描述可能性

`throw new SeatUnavailableException(...)` 创建并抛出一个异常对象，控制流从这里异常离开。仅仅 `new` 出异常而没有抛出，和创建其他普通对象一样，不会自动跳转。`throw null` 也不是“什么都不抛”，它会导致 `NullPointerException`。

`throws SeatUnavailableException` 写在方法声明后，告诉编译器与调用者：该方法可能把这个受检异常交给上层。声明本身不会抛出对象，也不意味着每次调用一定失败。调用者要捕获或继续在自己的方法上声明，直到一个具备恢复或报告能力的边界接住它。

同一个方法可以声明多个受检异常，用逗号分隔；但接口不宜暴露所有底层技术异常的细节。公开方法签名应围绕调用者的领域含义，必要时在内部转换并保留 cause。

## 受检还是运行时异常

继承 `Exception` 而不继承 `RuntimeException`，会建立受检异常契约；继承 `RuntimeException` 则不要求调用者显式声明。没有一种选择适用于所有业务。

当每个调用者都应该考虑一种明确恢复方式时，受检异常可以提高可见性。违反方法前置条件或程序内部不变量时，运行时异常常常更直接。如果失败本身非常常见，例如“查询没找到”，`Optional` 或明确的结果类型也可能比异常更适合。不要只为了少写 `catch` 就把所有失败都改成运行时异常，也不要用异常替代普通循环控制。

自定义异常通常至少提供带信息的构造器；包装底层原因时再提供 `(String, Throwable)`。是否需要无参构造器由使用场景决定，不是语言规定。示例的 `serialVersionUID` 明确了继承自 `Throwable` 的序列化标识，不表示应该把异常作为跨服务业务协议序列化传输。

## 转换异常时保留根因

`parseQuantity("two")` 在数值解析失败后抛出更符合本层语义的 `IllegalArgumentException`，将原 `NumberFormatException` 作为 cause。最外层可以展示“数量必须是整数”，日志中仍能追到实际解析失败的原因。

直接写 `throw new IllegalArgumentException(e.getMessage())` 会丢掉异常链；在每层都打印一次再继续抛出，也常造成重复日志。通常在能够完成最终处理的边界统一记录，把底层异常转换留给真正需要改变抽象层次的地方。

异常消息应包含足够定位问题的非敏感上下文，例如订单编号和请求数量，但不要随手拼接令牌、密码或整份个人资料。用户提示与内部诊断可以使用不同的信息粒度，这并不要求丢弃原始异常对象。

## 重写方法不能扩大受检失败范围

子类实现父接口时，不能声明比父方法更宽的受检异常，否则通过父类型调用的代码没有准备处理它。可以保留相同类型、缩小为子类，或完全不声明。父方法没有受检异常声明时，子方法也不能额外要求调用者处理一个新的受检异常；但它仍然可能抛运行时异常。

这条规则约束签名中的受检异常，并不意味着“重写方法只能保证成功”。接口文档仍应描述非法输入、状态冲突和副作用。若业务失败需要重试，还要说明失败发生前是否可能已产生部分效果；盲目重试付款或扣库存，可能重复执行真正已经完成的操作。

`throw`、`throws` 与异常检查的语言规则见 [Java SE 24 异常规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-11.html)。
