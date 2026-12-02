---
title: Java 8 新特性
image: ./images/java-8-cover.webp
published: 2026-12-02
description: 用 Lambda、方法引用和 Stream 汇总订单，再认识 Optional、接口默认方法、时间 API 与异步任务。
tags: [Java, Java 8, Lambda, Stream]
category: Java
slug: java/java-8
series: Java 版本新特性
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/基础/Java8新特性/Lambda表达式/
---

要从订单中选出满足条件的顾客、统一姓名格式并计算金额，传统写法往往把筛选、转换和累加混在一个循环里。Java 8 的 Lambda 和 Stream 可以把这些步骤依次写出来，让每一步的输入与结果更明确。

本文示例只使用 Java 8 正式能力。在 JDK 24 中用 `javac --release 8` 编译，可以同时限制语言语法和公开平台 API。使用原版 JDK 8 时，改为 `javac -encoding UTF-8 OrderReport.java`，因为 `--release` 从 JDK 9 才提供。

## 把规则传给方法

Lambda 的目标类型必须是函数式接口：按继承规则合并后只有一个抽象方法的接口。默认方法、静态方法以及与 `Object` 公共方法对应的声明，不会简单地增加一个需要 Lambda 实现的抽象操作。`@FunctionalInterface` 让编译器检查这个约束。

常用接口可以按数据流记忆：

| 接口 | 抽象方法 | 用途 |
| --- | --- | --- |
| `Predicate<T>` | `boolean test(T value)` | 判断能否保留 |
| `Function<T, R>` | `R apply(T value)` | 将输入变成结果 |
| `Consumer<T>` | `void accept(T value)` | 接收数据并执行动作 |
| `Supplier<T>` | `T get()` | 按需提供数据 |
| `BinaryOperator<T>` | `T apply(T a, T b)` | 合并两个同类型值 |

`IntPredicate`、`ToIntFunction<T>` 等基本类型版本能避免不必要的装箱；`BiFunction<T,U,R>` 接收两个输入。`BiConsumer`、`BiPredicate` 是消费和判断的双输入版本，`UnaryOperator<T>` 表示输入输出同类型的转换。`ObjIntConsumer<T>` 接收对象和 int，`IntToDoubleFunction` 等转换接口连接不同基本类型。接口名称不必死记，先对照目标方法的参数和返回值。

Lambda 的通式是 `(参数) -> { 方法体 }`。类型可由上下文推断；单个无类型参数可省括号；单表达式可省花括号和 `return`。若保留花括号，返回结果仍要写 `return`。捕获的局部变量必须是 `final` 或事实上不再赋值，捕获的对象本身却未必不可变。

## 完整示例：筛选、展开和汇总

保存为 `OrderReport.java`：

```java
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

public class OrderReport {
    @FunctionalInterface
    interface Calculator {
        int apply(int left, int right);
    }

    interface Greeter {
        default String hello(String name) {
            return "Hello, " + name;
        }
    }

    public static void main(String[] args) {
        List<String> names = Arrays.asList(" lin ", "mei", "li", "mei");
        List<String> customers = names.stream()
                .map(String::trim)
                .filter(name -> name.length() >= 3)
                .map(name -> name.toUpperCase(java.util.Locale.ROOT))
                .distinct()
                .sorted()
                .collect(Collectors.toList());
        System.out.println(customers);

        Function<Integer, String[]> arrayFactory = String[]::new;
        String[] labels = arrayFactory.apply(2);
        labels[0] = "paid";
        labels[1] = "new";
        System.out.println(Arrays.stream(labels)
                .map(String::length).collect(Collectors.toList()));

        int total = Arrays.asList(Arrays.asList(1, 2), Arrays.asList(3))
                .stream().flatMap(List::stream).mapToInt(Integer::intValue).sum();
        System.out.println(total);
        Calculator add = (left, right) -> left + right;
        System.out.println(add.apply(4, 6));

        String nickname = Optional.ofNullable((String) null)
                .map(String::trim).filter(name -> !name.isEmpty())
                .orElse("guest");
        Greeter greeter = new Greeter() {};
        System.out.println(greeter.hello(nickname));
        System.out.println(LocalDate.of(2026, 12, 2).plusDays(3));
        int answer = CompletableFuture.supplyAsync(() -> 21)
                .thenApply(value -> value * 2).join();
        System.out.println(answer);
    }
}
```

编译与运行：

```bash
javac -encoding UTF-8 --release 8 OrderReport.java
java OrderReport
```

输出：

```text
[LIN, MEI]
[4, 3]
6
10
Hello, guest
2026-12-05
42
```

这里的 `String::trim` 是类名引用实例方法，流元素成为接收者；`List::stream` 同理。`Integer::intValue` 去掉装箱，`String[]::new` 根据长度创建数组。`System.out::println` 是特定对象的方法引用，`Math::abs` 是静态方法引用，`StringBuilder::new` 是构造器引用。只有目标参数、接收者和返回值能匹配时才能替换，`() -> System.out.println("hello")` 不能直接换成不带固定文字的 `System.out::println`。

## Stream 的执行边界

`stream()`、`Arrays.stream()`、`Stream.of()` 创建有限流；`Stream.iterate()` 和 `generate()` 可创建无限流，需要 `limit()` 等边界。`filter`、`map`、`flatMap`、`distinct`、`sorted`、`skip`、`limit` 是中间操作，终止操作触发求值。`flatMap` 把每个元素产生的流展开成一条流。

`count`、`sum`、`reduce`、`collect` 和 `forEach` 得到最终结果；`findFirst`、`min`、`max` 可能没有结果，因此返回 `Optional`。`anyMatch`、`allMatch`、`noneMatch` 可短路，空流的 `allMatch` 和 `noneMatch` 都为真。不要把 `noneMatch` 理解成“不是所有元素匹配”，它要求没有一个匹配。

`findFirst` 遵守流的遇到顺序，`findAny` 允许选择任意元素，尤其不应在并行流中假定它总是首项。带 identity 的 `reduce(0, Integer::sum)` 在空流返回初始值，不带 identity 的 reduce 返回 Optional；并行归约还要求操作满足组合规律，不能随意使用依赖顺序的减法。

`mapToLong`、`mapToDouble` 与 mapToInt 一样进入对应基本类型流；`sorted(comparator)` 可以按业务字段排序。`collect(toSet())` 按 equals 去重且不承诺顺序，`toMap` 遇到重复键时需明确拒绝或提供合并函数，例如按商品键合并数量。它们和只做逐项输出的 forEach 产生不同结果。

流用过终止操作后不能复用，要从源重新创建。流操作通常不修改源集合，但 Lambda 完全可能修改对象；应主动避免这种副作用。`peek` 不适合承载必须执行的业务逻辑，因为短路和优化可能使部分动作不发生。`parallelStream()` 也不保证更快，有序处理、共享状态、任务大小都会影响结果和代价。

## 同一个接口可以承载哪些计算

前面的 `Calculator` 不只可以做加法。`(a, b) -> a - b`、`a * b`、`a / b`、`a % b` 和 `a > b ? a : b` 都符合两个 int 输入、一个 int 返回值的形状。以 1、2 为输入，对应结果分别为 -1、2、0、1、2；除法为 0 是整数除法规则，和是否使用 Lambda 无关。

构造器引用也可以传给业务工具。下面把需求长度向上取到二的幂，再由调用者决定创建哪种数组。保存为独立的 `LambdaPatterns.java`：

```java
import java.util.function.Function;
import java.util.function.Supplier;

public class LambdaPatterns {
    static <T> T[] createArray(Function<Integer, T[]> factory, int requested) {
        if (requested < 1 || requested > (1 << 30)) {
            throw new IllegalArgumentException("unsupported length");
        }
        int size = 1;
        while (size < requested) {
            size <<= 1;
        }
        return factory.apply(size);
    }

    public static void main(String[] args) {
        Supplier<StringBuilder> builder = StringBuilder::new;
        String[] array = createArray(String[]::new, 10);
        System.out.println(array.length);
        System.out.println(builder.get().append("ready"));
    }
}
```

```bash
javac -encoding UTF-8 --release 8 LambdaPatterns.java
java LambdaPatterns
```

输出为两行 `16`、`ready`。这个例子演示按长度调用数组构造器，不依赖 HashMap 私有实现；真正分配大数组仍可能因内存不足失败，参数合法不等于资源一定充足。源码：[LambdaPatterns.java](/lueurs-sous-la-pluie/examples/java/features/java-8/LambdaPatterns.java)。

选 Stream 还是循环，也应看业务结构。输入逐个转换、筛选、归约时，管道通常很清楚；需要复杂早退、跨多项状态更新或详细错误恢复时，普通循环可能更直接。不要为了使用新语法把清晰的控制流藏进有副作用的 Lambda。调试时可以把条件和转换提取为有名字的方法，再用方法引用接回管道。

## 其他正式能力及升级注意

`Optional` 适合表达可能缺失的返回结果；`orElse` 会先计算备用值，昂贵备用值适合 `orElseGet`。不要直接用 `get()` 代替缺失分支。接口默认方法让已有接口可以补充行为；实现多个冲突默认方法时需要显式覆盖。

`java.time` 提供不可变的日期时间类型：`LocalDate` 没有时区，时间线瞬间用 `Instant`，跨时区展示用 `ZonedDateTime`。`CompletableFuture` 支持异步任务组合和异常处理，`join()` 仍会等待；默认异步执行通常使用公共 ForkJoinPool，阻塞任务应评估专用执行器。

Java 8 还移除了 HotSpot 永久代，类元数据改用 Metaspace；旧的永久代调优参数不应继续照搬。Lambda、Stream 和这些 API 均正式，无须预览开关。向后升级时还要检查 Java 9 模块边界、11 移除的组件和 17 强封装，不能把“8 可编译”当成所有依赖都已兼容。

参阅 [Java 8 Lambda 官方说明](https://docs.oracle.com/javase/8/docs/technotes/guides/language/lambda_api_jdk8.html)、[Java 8 Stream API](https://docs.oracle.com/javase/8/docs/api/java/util/stream/Stream.html) 与 [Java 8 新功能概览](https://docs.oracle.com/javase/8/docs/technotes/guides/)。完整源码也可从 [OrderReport.java](/lueurs-sous-la-pluie/examples/java/features/java-8/OrderReport.java) 下载。
