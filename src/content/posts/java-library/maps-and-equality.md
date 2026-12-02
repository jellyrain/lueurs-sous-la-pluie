---
title: Java：按键查找并统计数据
image: ./images/maps-and-equality-cover.webp
published: 2026-12-02
description: 用稳定键统计库存、建立分组索引，理解映射视图、相等契约、配置属性与哈希表实现边界。
tags: [Java, 标准库]
category: Java
slug: java/maps-and-equality
series: Java 标准库与并发
seriesOrder: 4
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9B%86%E5%90%88/
---

统计订单中每个商品出现几次，或者按商品编号查库存，核心操作都是“给定键，找到值”。`Map<K,V>` 适合这个关系：键不能重复，一个键最多关联一个值；如果需要关联多个值，就让值本身是列表。

本文以 JDK 24 为基线，完整示例最低 JDK 16，使用记录类自动生成值比较方法；`merge` 与 `computeIfAbsent` 从 JDK 8 提供。

## 先选键，再选映射实现

键应该稳定地表达身份。商品编号、用户 ID、不可变组合键都适合；把可变订单对象直接当键，然后修改参与 `equals` 或 `hashCode` 的字段，可能让已经插入的记录无法再查到。

| 实现 | 适合的读取方式 | 边界 |
| --- | --- | --- |
| `HashMap` | 不要求遍历顺序的查找 | 允许一个 `null` 键和多个 `null` 值，不同步 |
| `LinkedHashMap` | 按插入顺序遍历 | 也可显式配置访问顺序 |
| `TreeMap` | 按键排序、查区间与邻近键 | 比较结果为 0 的键视为同一个键 |
| `Hashtable` | 维护历史接口 | 同步单个操作，键和值都不能为 `null` |
| `ConcurrentHashMap` | 多线程共享映射 | 拒绝 `null`，提供并发更新操作 |

多个不同键可以指向同一个值，映射不是双向一一对应。`get(key)` 返回 `null` 也可能是该键明确映射到 `null`，需要区分时再调用 `containsKey`。不要用 `containsValue` 代替按键查询，它通常需要检查许多条目。

## 完整例子：统计库存并建立分组索引

保存为 `Maps.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/maps-and-equality/Maps.java)。

```java
import java.io.*;
import java.util.*;

public class Maps {
	public record Item(String code) {}
	public static void main(String[] args) throws IOException {
		Map<Item, Integer> stock = new LinkedHashMap<>();
		for (String code : List.of("tea", "rice", "tea")) {
			stock.merge(new Item(code), 1, Integer::sum);
		}
		System.out.println("tea=" + stock.get(new Item("tea")));
		System.out.println("previous=" + stock.put(new Item("rice"), 8));
		for (Map.Entry<Item, Integer> e : stock.entrySet()) {
			System.out.println(e.getKey().code() + "=" + e.getValue());
		}
		Set<Item> keys = stock.keySet();
		keys.remove(new Item("rice"));
		System.out.println("keys=" + stock.size());
		Map<String, List<String>> index = new TreeMap<>();
		index.computeIfAbsent("drink", k -> new ArrayList<>()).add("tea");
		System.out.println("index=" + index);
		Properties settings = new Properties();
		settings.load(new StringReader("theme=rain\nsize=12\n"));
		System.out.println("theme=" + settings.getProperty("theme", "light"));
	}
}
```

运行：

```shell
javac -encoding UTF-8 Maps.java
java Maps
```

输出：

```text
tea=2
previous=1
tea=2
rice=8
keys=1
index={drink=[tea]}
theme=rain
```

每次创建的 `new Item("tea")` 都是不同对象，但记录类根据 `code` 生成 `equals` 和 `hashCode`，所以合并到同一条库存。`merge` 在没有非空旧值时放入 1，有旧值时用求和函数计算新值。函数若返回 `null` 会删除映射，这点在自定义更新规则时尤其要注意。

`put` 返回先前的值，示例用它把米的库存从 1 改为 8。`putAll` 批量加入并覆盖同键值，`remove` 删除，`clear` 清空。`computeIfAbsent` 只在需要时创建分组列表；之后对列表 `add` 是另一次修改，在多线程中并不会因为外层映射换成并发实现就自动安全。

## 三种视图都连接着原映射

`keySet()` 返回键集合，`values()` 返回值集合，`entrySet()` 返回键值条目集合。示例通过 `keys.remove` 删除 `rice`，原映射的大小随即减少。这些通常是活视图；需要快照应显式复制。

同时需要键和值时遍历 `entrySet`，比先遍历键再逐个 `get` 更直接。只需值时遍历 `values`；它是 `Collection`，因为不同键的值可能重复。遍历时的结构修改限制仍适用，需要删除条目时用该视图的迭代器 `remove`。

`Properties` 是面向字符串配置的历史类。虽然继承了 `Hashtable`，日常使用仍应采用 `setProperty`、`getProperty`，避免混入非字符串值。`load(Reader)` 按 Reader 已解码的文字读取，`load(InputStream)` 则有自己的 ISO-8859-1 与 Unicode 转义规则，读取 UTF-8 文件时可以显式建立 UTF-8 Reader。

## 理解哈希实现，但不要依赖内部阈值

哈希表先由哈希值选择桶，再在桶中找相等键。哈希值是有限整数，一定可能碰撞，它不是具有唯一性或不可逆保证的加密摘要。`equals` 相等必须使 `hashCode` 相等，反过来不成立。

JDK 24 的 `HashMap` 实现采用桶数组，碰撞桶可形成链表，也可在一定条件下变成树。默认负载因子为 0.75，扩容会重新分配桶；当冲突集中时，桶的树化还受表容量约束。常见源码常量 8、6、64 是实现细节，删除与扩容分裂的处理分支也不同，不能写成“删到固定数量就必然退化”的业务规则。

对正常分布的键，基础操作通常有良好性能，但 API 不承诺每次都是绝对常数时间，也不承诺某次遍历顺序。容量预估影响内存和扩容次数；正确性应依赖键的相等契约，而不是桶索引。接口与快速失败限制见 [HashMap 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/HashMap.html)。

## 更新与遍历都要考虑拥有者

映射不负责复制放入的对象。把一个可变列表作为值放进两个键，两次查询可能得到同一个列表；修改其中一处会同时从另一处看到。需要互不影响时，应在合适的层次复制，而不只是把外层 Map 换成新对象。

`Map.copyOf` 从 JDK 10 提供不支持修改的浅快照，拒绝空键与空值；`Collections.unmodifiableMap` 则是包装视图。它们都不会自动冻结值对象内部的数据。向调用者暴露库存查询接口时，应先决定返回实时视图、独立快照还是只提供查询方法，再按那个约定选择实现。

多线程中的“先 get，再加一，再 put”有丢失更新的风险。使用并发映射时，可由其 `merge` 等操作完成对应键上的原子更新；重映射函数应保持简洁，避免在其中执行长时间 I/O 或依赖其他互锁更新。
