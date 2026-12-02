---
title: Java：去除重复并排好顺序
image: ./images/sets-and-ordering-cover.webp
published: 2026-12-02
description: 为报名名单去重、保留到达顺序，并用比较器排序包裹，分清哈希相等、比较相等与集合工具的边界。
tags: [Java, 标准库]
category: Java
slug: java/sets-and-ordering
series: Java 标准库与并发
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9B%86%E5%90%88/
---

报名名单既要去掉重复名字，又可能需要保留到达顺序；包裹清单则要按重量排序，并保留同重但不同名的包裹。`Set` 能去重，但“什么算重复”和“按什么顺序读取”必须一起确定。

本文以 JDK 24 为基线，完整示例最低 JDK 16，因为使用了正式的 `record`；比较器组合方法从 JDK 8 提供。

## 先确定去重规则，再确定顺序

| 实现 | 如何判定元素重复 | 遍历顺序 |
| --- | --- | --- |
| `HashSet` | `equals`，配合一致的 `hashCode` 定位 | 不承诺 |
| `LinkedHashSet` | 同上 | 通常为插入顺序 |
| `TreeSet` | 自然顺序或比较器返回 0 | 按比较规则升序 |

`HashSet` 由哈希映射支持，`LinkedHashSet` 维护额外的链接顺序，`TreeSet` 由有序映射支持。这些是特定实现的关系，不能推广为“所有 Set 必须由 Map 实现”。

哈希值相同并不证明对象相等，碰撞时仍要比较 `equals`。相等的对象必须有相同哈希值；不相等的对象允许有相同哈希值。默认的 `Object.equals` 比较对象身份，自己定义业务对象时，应同时实现 `equals` 与 `hashCode`，或使用适合值语义的记录类。

## 完整例子：报名去重与包裹排序

保存为 `Ordering.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/sets-and-ordering/Ordering.java)。

```java
import java.util.*;

public class Ordering {
	public record Parcel(String name, int weight) {}
	public static void main(String[] args) {
		List<String> names = List.of("pear", "apple", "pear", "tea");
		System.out.println("unique=" + new HashSet<>(names).size());
		System.out.println("arrival=" + new LinkedHashSet<>(names));
		System.out.println("sorted=" + new TreeSet<>(names));
		Comparator<Parcel> byWeight = Comparator.comparingInt(Parcel::weight)
			.thenComparing(Parcel::name);
		Set<Parcel> parcels = new TreeSet<>(byWeight);
		parcels.add(new Parcel("tea", 200));
		parcels.add(new Parcel("rice", 200));
		parcels.add(new Parcel("tea", 200));
		System.out.println("parcels=" + parcels);
		List<Integer> scores = new ArrayList<>(List.of(3, 1, 2, 1));
		Collections.sort(scores);
		System.out.println("max=" + Collections.max(scores));
		Collections.reverse(scores);
		Collections.swap(scores, 0, 1);
		Collections.replaceAll(scores, 1, 9);
		System.out.println("scores=" + scores);
		List<Integer> target = new ArrayList<>(Collections.nCopies(scores.size(), 0));
		Collections.copy(target, scores);
		System.out.println("copy=" + target);
	}
}
```

运行：

```shell
javac -encoding UTF-8 Ordering.java
java Ordering
```

输出：

```text
unique=3
arrival=[pear, apple, tea]
sorted=[apple, pear, tea]
parcels=[Parcel[name=rice, weight=200], Parcel[name=tea, weight=200]]
max=3
scores=[2, 3, 9, 9]
copy=[2, 3, 9, 9]
```

示例只打印 `HashSet` 的大小，避免把某次碰巧出现的遍历顺序写成保证。相同的 `pear` 第二次加入 `LinkedHashSet` 不会产生新元素，也不会改变它原来的位置。

包裹先按重量比，重量相同时按名字比。若比较器只比较重量，两个 200 克包裹的比较结果为 0，`TreeSet` 就只保存一个，即使它们的 `equals` 返回 `false`。让比较规则与相等语义一致，集合才能符合一般 `Set` 契约；详见 [TreeSet 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/TreeSet.html)。

## Comparable 与 Comparator 各负责什么

`Comparable<T>` 在类型内部声明自然顺序，核心方法 `compareTo` 返回负数、0、正数。`String`、`Integer` 已有自然顺序，自定义包裹没有天然唯一排序规则，所以示例在集合创建时传入 `Comparator`。

比较数值别写 `a.weight() - b.weight()`，大整数相减可能溢出。使用 `Integer.compare` 或 `Comparator.comparingInt` 更清楚。比较器还必须满足反对称、传递性等约定，否则排序可能失败，树结构的查找结果也会不可靠。

`TreeSet` 除了遍历，还支持 `first`、`last`、`lower`、`floor`、`ceiling`、`higher` 等邻近查找，以及区间视图。区间端点是否包含要读相应重载的布尔参数；视图通常与原集合共享数据。元素加入后，也不应修改参与比较的字段，否则元素可能留在错误的树位置。

## 排序工具不会改变所有容器

示例后半段用 `Collections.sort` 排列表，再依次反转、交换、替换。`max` 找最大元素，`frequency` 统计相等元素出现次数；`shuffle` 打乱列表，结果不应写成固定输出。它们是工具方法，`Collection` 则是容器接口，名称差一个 `s`。

`Collections.copy(dest, src)` 是覆盖目标已有位置，要求目标的 `size()` 至少与来源一样大。只用 `new ArrayList<>(src.size())` 预留容量仍会失败，所以示例先用 `nCopies` 填入占位元素，再复制。想直接创建独立列表时，`new ArrayList<>(src)` 更直接。

列表排序需要实现允许替换元素，`List.of` 不支持；可以先复制到 `ArrayList`。`HashSet` 与 `TreeSet` 也有不同的 `null` 行为：前者允许一个 `null`，后者采用自然排序时通常拒绝 `null`；自定义比较器若明确支持 `null`，行为可以不同。为去重键选择不可变值，通常比在插入后修补比较逻辑更容易维护。

## 检查去重后的数据是否仍表达原意

去重会丢失出现次数。订单里两次买茶，可能表示买了两份商品；直接转成 `Set` 就只剩“曾买过茶”的信息。若后续还要计算数量，应保留原列表，或用 `Map<商品, 数量>` 聚合。选择 `Set` 之前，先判断重复记录是脏数据还是有效事件。

字符串默认比较也不等于中文拼音顺序或忽略大小写的顺序。忽略大小写比较器可能把 `Tea` 与 `tea` 视为同一个键，这属于业务规则，需要与显示名称、搜索规则一起设计。若需要既保留原始拼写，又按不区分大小写的方式排序，可以先在列表上排序，而不是无条件转成会合并比较相等元素的树集合。

构造完集合后，用三个问题验收：数量是否正确、顺序是否符合需求、构造相同业务值的新对象能否查到。示例分别观察大小、输出顺序与同名同重包裹去重结果，避免只看到一行打印结果就认为规则已经正确。
