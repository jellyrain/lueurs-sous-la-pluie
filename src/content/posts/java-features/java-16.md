---
title: Java 16 新特性
image: ./images/java-16-cover.webp
published: 2026-12-02
description: 用 records 表达收据数据，以 instanceof 模式匹配消除强转，并认识 Stream.toList 的返回契约。
tags: [Java, Java 16, record, 模式匹配]
category: Java
slug: java/java-16
series: Java 版本新特性
seriesOrder: 9
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-16.html
---

收据、坐标和查询结果常常只是几项数据，却需要构造器、访问方法、`equals`、`hashCode` 和 `toString`。Java 16 正式提供 records，让这些约定由组件列表直接表达。同版正式的 `instanceof` 模式匹配，则把类型检查与安全取值连接起来。

主示例同时用到 Java 16 新增的 `Stream.toList()`，但不使用当时仍在预览的 sealed classes，也不混入 Java 21 才正式的 record patterns。

## 完整示例：一张可以比较的收据

保存为 `ReceiptDemo.java`：

```java
import java.util.List;

public class ReceiptDemo {
    record Receipt(String item, int quantity) {
        Receipt {
            if (item == null || item.isBlank() || quantity <= 0) {
                throw new IllegalArgumentException("invalid receipt");
            }
        }
    }

    static String describe(Object value) {
        if (value instanceof Receipt receipt) {
            return receipt.item() + ":" + receipt.quantity();
        }
        return "not a receipt";
    }

    public static void main(String[] args) {
        Receipt receipt = new Receipt("tea", 2);
        System.out.println(receipt);
        System.out.println(receipt.equals(new Receipt("tea", 2)));
        System.out.println(describe(receipt));
        List<String> names = List.of(receipt, new Receipt("cake", 1))
                .stream().map(Receipt::item).toList();
        System.out.println(names);
    }
}
```

编译与运行：

```bash
javac -encoding UTF-8 --release 16 ReceiptDemo.java
java ReceiptDemo
```

输出：

```text
Receipt[item=tea, quantity=2]
true
tea:2
[tea, cake]
```

紧凑构造器中的检查完成后，编译器按参数给组件字段赋值。访问方法叫 `item()`、`quantity()`，不会自动生成 `getItem()`。生成的相等性按 record 类型与组件值比较，所以两个单独创建、组件相同的收据可以相等。

## record 的数据边界

record 隐式为 final，不能再继承其他类，但可以实现接口、声明静态成员与普通方法。它可以提供额外构造器，不过最终必须委托到规范构造器。不要为了节省几行代码，把需要开放继承、复杂身份与生命周期的实体强行改成 record。

组件字段不可重新赋值，不代表引用指向的对象不可变。如果声明 `record Basket(List<String> items)`，调用者仍可能通过原列表修改内容。需要固定外层列表时，可以在紧凑构造器中写 `items = List.copyOf(items)`；如果元素本身也可变，还要继续定义复制策略。

组件名称与类型就是公开数据模型的一部分，重命名或增加组件会影响构造调用、序列化与使用方。record 自动生成的方法适合透明数据载体，但不应把 `toString()` 文案当作稳定文件格式；持久化需要明确的格式与版本。

## 模式变量跟随控制流

`value instanceof Receipt receipt` 在匹配成功时完成类型检查和绑定，分支里不再需要 `(Receipt) value`。变量作用域由编译器根据控制流确定；与 `&&` 连接的右侧表达式可以使用已成功匹配的变量，与 `||` 连接时通常没有相同保证。

`instanceof` 对 null 返回 false，因此 `describe(null)` 得到 `not a receipt`。这和某些旧版 switch 遇到 null 的行为不同，写条件时应按各自规则判断。Java 16 的语法只能绑定整个对象，不能把 record 组件直接写在模式里解构；后者要到 Java 21 才正式。

## Stream.toList 与其他收集方式

`Stream.toList()` 保留遇到顺序，返回不可修改的列表，不保证具体实现类。不要先调用它，再假定能 `add`。如果需要可修改结果，可显式 `collect(Collectors.toCollection(ArrayList::new))`。

它与 `Collectors.toList()` 的契约不同，后者没有承诺结果的具体实现类型和可修改性；`Collectors.toUnmodifiableList()` 也不可修改，但拒绝 null。不能把这几个名字相近的操作视为完全可互换。Java 16 的 `mapMulti` 还支持每个输入输出零到多个结果，适合某些简单展开流程。

## 在构造边界保护数据约束

收据数量不能为零，是构造器的约束；两个收据是否相等，则由组件定义。这两件事要一致：如果业务认为相同商品但创建批次不同的收据仍是不同对象，就应明确引入身份字段，而不是依赖对象地址或事后覆盖 equals 掩盖模型。

数组组件尤其容易产生误解。数组没有按内容覆盖 equals，因此把数组放进 record，并不会自动得到逐元素内容相等。集合、可变日期或其他对象组件也都按各自方法参与比较。选择组件类型时，应先确认所需的相等语义和复制成本。

紧凑构造器适合规范化输入，例如去除名称首尾空白后再验证。但规范化不能悄悄改变业务含义；商品编码是否区分大小写、名字中的空格是否允许，应由接口约定，而非为了让示例更短随便决定。

使用模式变量时，也可以让失败路径先退出。先检查“不匹配就返回”，之后编译器能根据控制流确认匹配变量有效，减少深层嵌套。不要靠对变量名的直觉猜作用域，能否访问取决于该路径上是否必然完成匹配。

最后，record 和反射、序列化框架集成时要核对框架版本。依赖无参构造器与可写字段的旧工具，未必能按 record 的规范构造器创建对象。升级语言语法成功，只证明编译器认识它，不能替运行时数据绑定证明兼容。

## 交付工具与升级事项

`jpackage` 在本版正式，可生成面向平台的应用安装包；UNIX domain socket channels 也是正式能力，但是否可用仍受操作系统约束。Elastic Metaspace 改善类元数据内存归还。Vector API 首次孵化，外部内存与链接 API 也仍在孵化，sealed 为第二次预览。

JDK 内部在 Java 16 默认强封装，旧的放宽开关仍有过渡作用；下一版 Java 17 将不再允许靠 `--illegal-access` 总开关恢复宽松行为。升级反射框架时，优先升级库并使用公开 API，确有需要再区分 `--add-exports` 与 `--add-opens`。不要把 `setAccessible(true)` 当成无条件授权。

参阅 [Java 16 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-16.html)、[records 官方说明](https://docs.oracle.com/en/java/javase/16/language/records.html) 与 [Java 16 Stream API](https://docs.oracle.com/en/java/javase/16/docs/api/java.base/java/util/stream/Stream.html)。源码：[ReceiptDemo.java](/lueurs-sous-la-pluie/examples/java/features/java-16/ReceiptDemo.java)。
