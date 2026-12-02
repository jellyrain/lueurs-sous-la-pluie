---
title: Java：用抽象类和接口约定行为
image: ./images/abstract-classes-and-interfaces-cover.webp
published: 2026-12-02
description: 给提醒服务定义可替换的契约，用抽象类复用状态和流程，处理默认方法冲突并理解排序与复制接口。
tags: [Java, Java SE]
category: Java
slug: java/abstract-classes-and-interfaces
series: Java 语言基础
seriesOrder: 8
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E6%8A%BD%E8%B1%A1%E7%B1%BB/
---

提醒服务可以把消息写到控制台，也可以发送邮件。调用代码只需要一个 `send` 操作，而不同渠道可能共享标题检查、发送后记录等步骤。接口与抽象类分别适合表达“对外能做什么”和“实现之间共享什么”，两者可以配合使用。

本文以 JDK 24 为基线，完整示例最低支持 Java 8；提到的接口私有方法从 Java 9 起可用。

## 用接口收住调用者真正需要的行为

`Reminder` 声明 `send(String)`，调用者通过该类型使用任何符合契约的实现。接口不能直接实例化，没有用于初始化实例状态的构造器，也没有普通实例字段；接口字段隐含为 `public static final`，不能用来保存每个提醒对象自己的状态。

一个类可以实现多个接口，一个接口也可以 `extends` 多个接口。具体类必须实现它继承到的所有尚未实现的抽象方法，抽象类可以继续把部分任务留给后代。接口方法默认的公开可见性也意味着实现它的方法不能悄悄改为包访问权限。

## 用抽象类保存共享状态和步骤

保存为 `ReminderDemo.java`：

```java
import java.util.Objects;

public class ReminderDemo {
    interface Reminder { void send(String message); }
    interface PlainLabel {
        default String label(String text) { return text; }
    }
    interface MarkedLabel {
        default String label(String text) { return "[done] " + text; }
    }

    abstract static class BaseReminder implements Reminder {
        private final String prefix;
        BaseReminder(String prefix) { this.prefix = prefix; }
        @Override public final void send(String message) {
            Objects.requireNonNull(message, "message");
            if (message.isEmpty()) { throw new IllegalArgumentException("empty message"); }
            deliver(prefix + message);
        }
        protected abstract void deliver(String message);
    }

    static final class EmailReminder extends BaseReminder
            implements PlainLabel, MarkedLabel {
        EmailReminder() { super("email:"); }
        @Override protected void deliver(String message) {
            System.out.println(message);
        }
        @Override public String label(String text) {
            return MarkedLabel.super.label(text);
        }
    }

    public static void main(String[] args) {
        EmailReminder email = new EmailReminder();
        Reminder reminder = email;
        reminder.send("tea");
        System.out.println(email.label("tea"));
    }
}
```

编译与运行：

```shell
javac -encoding UTF-8 ReminderDemo.java
java ReminderDemo
```

输出：

```text
email:tea
[done] tea
```

`BaseReminder` 负责前缀和非空检查，构造器由子类调用。`send` 被标成 `final`，因此所有子类都遵守这段流程；渠道差异交给抽象方法 `deliver`。`EmailReminder` 只实现变化的步骤。

抽象类本身不能 `new`，但可以有构造器、实例字段和已实现方法。抽象类不一定包含抽象方法；若类声明了抽象方法，类本身则必须是抽象的。抽象方法只有声明，没有方法体，不能同时要求它为 `private`、`static` 或 `final`，否则子类无法完成对应的实例实现职责。

## 共享实现不等于共享业务含义

接口契约除了方法签名，还应说明输入允许什么、失败如何报告、是否会产生外部效果。两个实现虽然都能编译，若一个遇到空消息静默丢弃，另一个却退出进程，调用者仍很难替换它们。示例将输入规则集中在抽象类中，正是为了让实现保持一致。

抽象基类占用了类的单继承位置。如果只是为了复用一小段格式化代码，也可以把格式器作为字段传入，而让各渠道直接实现接口。是否抽出基类，要看共享状态和流程是否稳定，不必为每个接口都配一层抽象类。

## 默认方法与静态方法有不同调用方式

Java 8 的 `default` 方法为接口提供实例行为的默认实现，具体类可以覆盖；`static` 方法属于接口本身，通过 `Reminder.help()` 这类形式调用，不会作为实现类的普通实例行为被继承。

示例额外实现两个带同名默认方法的接口 `PlainLabel` 和 `MarkedLabel`。它们互不从属，编译器不能替你挑选，必须显式覆盖。`MarkedLabel.super.label(text)` 表明选择其中一个直接父接口的默认实现。

若已有可继承的具体类方法满足接口要求，通常由类方法优先；接口继承层次中更具体的默认实现也会影响选择，不能把所有冲突概括成“随便选最近的”。同名抽象方法如果签名与返回约束兼容，通常可以由一次实现同时满足，不一定需要写两份。

Java 9 起接口还可声明私有实例或私有静态方法，用于共享接口内部实现细节；它们不是实现类必须覆写的新契约。默认方法适合谨慎补充通用行为，不能直接访问各实现类任意的私有字段。

## 排序接口与标记接口

`Comparable<T>` 把自然顺序放在类型自身的 `compareTo(T)` 中；`Comparator<T>` 把某一种顺序放在独立的 `compare(a,b)` 对象中。同一订单可以按时间、金额或名字排序，后两种情形常常更适合比较器。返回值只要求负、零、正，不应假定永远是 −1、0、1；比较整数不要简单相减，以免溢出。集合排序还需要比较规则满足传递性等契约。

`Cloneable` 则是没有方法的标记接口，参与 `Object.clone()` 的约定。实现它不会自动提供公开 `clone()`，默认克隆通常只复制字段，引用字段仍指向同一子对象。复制复杂对象时，应明确需要浅复制还是独立副本；复制构造器或命名工厂通常更容易把规则写清楚。

接口提供可替换的边界，抽象类提供一部分实现，两者都不自动保证合理设计。正式语法与默认方法规则见 [Java SE 24 接口规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-9.html)。
