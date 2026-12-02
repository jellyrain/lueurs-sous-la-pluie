---
title: Java：让对象从创建起就保持有效
image: ./images/constructors-and-encapsulation-cover.webp
published: 2026-12-02
description: 为借阅卡设置构造规则和受控操作，区分访问权限、this、构造器链、JavaBean 约定与包组织。
tags: [Java, Java SE]
category: Java
slug: java/constructors-and-encapsulation
series: Java 语言基础
seriesOrder: 6
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9D%A2%E5%90%91%E5%AF%B9%E8%B1%A1%E7%BC%96%E7%A8%8B/%E5%B0%81%E8%A3%85/
---

借阅卡的可用次数不能是负数，持有人名字也不能为空。如果程序把字段全部公开，每个调用者都能绕过检查，让同一对象在不同地方表现出矛盾状态。封装要解决的是“哪些状态合法，谁负责维护”，而不只是机械地生成一对 getter 和 setter。

本文以 JDK 24 正式功能为基线，示例最低支持 Java 8。构造器采用传统的首条 `this(...)` 委托形式，不依赖预览中的构造器语法扩展。

## 先写出对象必须满足的条件

借阅卡创建后应始终满足两个条件：持有人名字经过清理且非空，可用次数大于等于零。`private` 字段阻止外部直接写入，构造器负责建立初始条件，`use()` 负责让合法状态转变成另一个合法状态。

不必公开 `setRemaining(int)`。业务希望发生的是“借阅一次”，不是“任意改余额”；方法名和检查应表达业务操作。只读名字也不必有 setter，使用 `final` 字段能进一步限制它被重新赋值。

## 创建并使用一张有效卡片

保存为 `LibraryCardDemo.java`：

```java
import java.util.Objects;

public class LibraryCardDemo {
    static final class LibraryCard {
        private final String owner;
        private int remaining;

        LibraryCard(String owner) {
            this(owner, 3);
        }

        LibraryCard(String owner, int remaining) {
            String cleaned = Objects.requireNonNull(owner, "owner").trim();
            if (cleaned.isEmpty()) {
                throw new IllegalArgumentException("empty owner");
            }
            if (remaining < 0) {
                throw new IllegalArgumentException("negative balance");
            }
            this.owner = cleaned;
            this.remaining = remaining;
        }

        void use() {
            if (remaining == 0) {
                throw new IllegalStateException("no visits left");
            }
            remaining--;
        }

        String getOwner() { return owner; }
        int getRemaining() { return remaining; }
    }

    public static void main(String[] args) {
        LibraryCard card = new LibraryCard(" Mio ");
        card.use();
        System.out.println(card.getOwner() + ":" + card.getRemaining());
        try {
            new LibraryCard("Mio", -1);
        } catch (IllegalArgumentException e) {
            System.out.println("rejected=" + e.getMessage());
        }
    }
}
```

编译并运行：

```shell
javac -encoding UTF-8 LibraryCardDemo.java
java LibraryCardDemo
```

输出：

```text
Mio:2
rejected=negative balance
```

第一次构造经由 `LibraryCard(String)` 委托到双参数构造器，默认得到三次额度，再借阅一次。负数构造立即失败，因此调用者拿不到一个初始化成功却已违反约束的对象。

## 构造器与普通方法的区别

构造器名称与类名相同，没有返回类型，连 `void` 也不能写。`void LibraryCard()` 会成为一个普通方法，不能用它完成 `new LibraryCard()` 的初始化。

没有声明任何构造器的普通类，编译器才会提供默认无参构造器；一旦声明自己的构造器，就不能再假设 `new LibraryCard()` 一定可用。构造器可以重载，但不会被子类继承，也不能声明成 `static`、`abstract` 或 `final`。

`this.owner` 指当前对象的字段，右边的 `owner` 是同名形参。`this(...)` 则是调用本类另一构造器，两者用途不同。委托链不能直接或间接绕回自己。这里将参数检查集中在双参数构造器，避免多个入口对同一规则写出不同实现。

构造器应尽量避免调用可被子类重写的方法：在子类字段尚未初始化时发生动态派发，很容易读到默认值。也不宜在构造尚未完成时把 `this` 交给别的线程或全局容器。

## 根据协作范围选择访问权限

| 权限 | 主要可见范围 |
| --- | --- |
| `private` | 声明所在顶层类及其嵌套结构内 |
| 不写修饰符 | 同一个包内 |
| `protected` | 同包，以及满足规则的跨包子类访问 |
| `public` | 可见类型与模块允许访问的调用者 |

跨包子类访问 `protected` 实例成员还受到接收对象类型等限制，不能简单理解为“只要是子类，就能通过任意父类对象访问”。顶层类通常只选择 `public` 或包访问权限；成员类可以使用更细的权限。示例中的类放在同一个文件里是为了演示，实际项目可把公开的领域类拆到自己的文件中。

`private` 也不等于深度不可变。若字段是可变数组，直接在 getter 返回原数组，外部仍可修改它的内容；需要在输入、输出边界做防御性复制，或暴露受限视图。这里的 `String` 本身不可变，所以返回 `owner` 不会暴露可修改字符内容。

## JavaBean 是协作约定，不是所有对象的强制样式

有些工具通过 `getName()`、`setName(...)`、布尔属性的 `isActive()` 等约定识别属性，无参构造器也是许多 Bean 工具的需求。是否要求可序列化、公开构造器或全部 setter，要看具体框架契约，不能把一套生成模板当作 Java 语言的要求。

借阅卡如果强行提供任意 setter，反而削弱了它的规则。面向配置绑定的对象与维护业务约束的对象可以采用不同接口；选结构前先确认调用者需要什么。

## 用包确定名字和边界

实际项目可在源文件开头声明 `package example.library;`，完整类名随之变成 `example.library.LibraryCard`，目录也通常对应 `example/library`。`package` 在 `import` 和类型声明之前；注释可以写在它前面。编译可用 `javac -d out ...`，运行需用完整类名和正确类路径。

`import java.util.Objects` 只让源码可以写短名字，不会复制类，也不会突破权限。`java.lang` 常用类型自动可见；`import a.b.*` 不会递归导入子包。两个包有同名类型时，可以给其中一个使用全限定名，避免含糊。

构造器与访问控制的依据分别见 [Java SE 24 构造器规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-8.html#jls-8.8)和[访问控制规范](https://docs.oracle.com/javase/specs/jls/se24/html/jls-6.html#jls-6.6)。
