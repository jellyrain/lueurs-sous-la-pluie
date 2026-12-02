---
title: Java：按数据关系选择容器
image: ./images/collections-cover.webp
published: 2026-12-02
description: 从数组、链表与树理解操作成本，为清单、去重、队列和键值查询选对集合，并分清只读视图与快照。
tags: [Java, 标准库]
category: Java
slug: java/collections
series: Java 标准库与并发
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9B%86%E5%90%88/
---

一份订单同时包含商品明细、去重标签、待处理任务和库存数量，把它们都塞进同一种容器，代码很快会出现重复数据、顺序错乱或查找困难。先说清数据之间的关系，再选集合，通常比先背实现类更有效。

本文以 JDK 24 的正式 API 为基线。完整示例最低需要 JDK 11，其中 `List.of` 从 JDK 9 提供，`List.copyOf` 从 JDK 10 提供，接收数组生成函数的 `Collection.toArray` 从 JDK 11 提供。

## 先分清你要保存什么

数组的长度创建后固定，可以直接存放基本类型；泛型集合存放引用，保存 `int` 时使用 `Integer` 装箱。集合的“可变长度”也取决于实现，`List.of` 返回的列表就不支持增删。

| 需求 | 接口与常用实现 | 关键约定 |
| --- | --- | --- |
| 保留重复项和位置 | `List` / `ArrayList` | 有索引，按列表顺序遍历 |
| 去除重复项 | `Set` / `HashSet` | 元素唯一，哈希实现不承诺顺序 |
| 保留去重后的到达顺序 | `Set` / `LinkedHashSet` | 维护插入顺序 |
| 按规则排序 | `NavigableSet` / `TreeSet` | 以比较结果判断重复 |
| 从两端处理任务 | `Deque` / `ArrayDeque` | 可作为队列或栈 |
| 用编号查记录 | `Map` / `HashMap` | 键唯一，值可以重复 |

`List`、`Set`、`Queue` 都属于 `Collection`，`Map` 是另一套接口；`Map` 自身不能用于增强 `for`，需要遍历它的键、值或条目视图。`PriorityQueue` 按优先级取出元素，因此“Queue 都是先进先出”并不成立。

## 从存储形态理解操作成本

![整数数组中各位置直接保存数值](./images/array-values.png)

图中下标从 0 开始，每个格子直接保存整数值。数组通过下标定位元素，这解释了为什么数组适合按位置读取。

![引用数组中各位置指向相应对象](./images/array-references.png)

引用数组的格子保存的是引用，箭头指向对象。图中的地址只是示意标记，Java 不允许用它们直接访问内存；对象也不要求相邻排列。

`ArrayList` 内部用可扩容数组保存引用。按索引读取是常数时间，尾部追加为摊销常数时间，在中间插入、删除往往需要移动后续元素。不能简单归纳为“数组增删总是慢”，尾部操作与头部操作差别很大。

![单链表双链表与循环单链表的连接关系](./images/linked-nodes.png)

看每个节点里的箭头：单链表只指向后继，双链表还保留前驱，循环链表把末尾连回开头。链式结构无需让所有节点连续存储，但按下标找第几个节点通常要沿链接走过去。

![一棵由根节点A向左右子节点展开的二叉树](./images/binary-tree.png)

二叉树中每个节点最多有两个子节点。图只展示树形关系，并不表示任意二叉树都有快速查找能力；`TreeSet` 使用的平衡树才保证主要操作的对数时间。

逻辑上，清单是线性关系，目录可表示树形关系，路线可表示图关系；物理实现可以用数组或节点链接表达它们。接口描述可观察的行为，具体结构影响成本，二者不要混为一谈。

## 完整例子：整理购物袋和待处理订单

保存为 `Containers.java`，也可下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/collections/Containers.java)。

```java
import java.util.*;

public class Containers {
	public static void main(String[] args) {
		Collection<String> bag = new ArrayList<>(List.of("tea", "rice", "tea"));
		System.out.println("count=" + Collections.frequency(bag, "tea"));
		bag.remove("tea");
		bag.addAll(List.of("milk", "rice"));
		bag.retainAll(Set.of("rice", "milk"));
		System.out.println("bag=" + bag);
		System.out.println("contains=" + bag.containsAll(List.of("rice", "milk")));
		String[] array = bag.toArray(String[]::new);
		System.out.println("array=" + Arrays.toString(array));
		Deque<String> queue = new ArrayDeque<>();
		queue.offerLast("order-1");
		queue.offerLast("order-2");
		System.out.println("queue=" + queue.pollFirst());
		queue.push("urgent");
		System.out.println("stack=" + queue.pop());
		System.out.println("left=" + queue);
		List<String> copy = List.copyOf(bag);
		bag.clear();
		System.out.println("snapshot=" + copy);
		System.out.println("empty=" + bag.isEmpty());
	}
}
```

在该文件目录执行：

```shell
javac -encoding UTF-8 Containers.java
java Containers
```

预期输出：

```text
count=2
bag=[rice, milk, rice]
contains=true
array=[rice, milk, rice]
queue=order-1
stack=urgent
left=[order-2]
snapshot=[rice, milk, rice]
empty=true
```

`Collection.remove` 删除第一个相等元素；`retainAll` 留下在另一个容器中出现过的元素，但会保留原列表中的重复项。因此袋子里仍有两份 `rice`，不能把它当成数学集合的交集去重结果。`removeAll` 则删除所有匹配项，`addAll` 在列表上按顺序追加，不是集合并集。

队列从尾部 `offerLast`、从头部 `pollFirst`；栈用 `push`、`pop` 操作同一端。空队列的 `poll`、`peek` 返回 `null`，对应的 `remove`、`element` 抛异常。`ArrayDeque` 不允许存入 `null`，这样返回值才容易表达“没有元素”。

## 分清只读视图与快照

`Collections.unmodifiableList(list)` 是不允许通过该视图修改的包装，底层列表变化仍能反映出来。`List.copyOf(list)` 取得不支持修改的浅快照，示例清空购物袋后，快照依然有三项；但如果元素是可变对象，修改对象字段仍可能从两边看到。

`List.of`、`Set.of`、`Map.of` 都拒绝 `null`；不同容器对 `null` 的规则不同，不能由某一个实现推断整个接口。需要共享给多个线程时，也不能因为用了接口变量就认为它已经线程安全；并发容器、外部锁与不可变数据解决的是不同问题。

更完整的接口关系和可选操作约定见 [Java 集合框架](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/doc-files/coll-overview.html)。接下来可以用 [List 与迭代器](../lists-and-iteration/) 处理需要边读边改的清单。
