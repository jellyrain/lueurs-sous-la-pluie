---
title: Java：整理清单并安全遍历
image: ./images/lists-and-iteration-cover.webp
published: 2026-12-02
description: 按索引编辑任务清单，用迭代器安全删除、双向遍历与插入，理解视图、快速失败和列表实现的成本。
tags: [Java, 标准库]
category: Java
slug: java/lists-and-iteration
series: Java 标准库与并发
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E9%9B%86%E5%90%88/
---

任务清单需要保留输入顺序，还要删除已完成的项目、插入复查步骤。如果在增强 `for` 中直接调用列表的 `remove`，可能抛出异常，也可能遗漏元素。解决办法是让遍历方式与修改方式配套。

本文以 JDK 24 为基线，完整示例最低 JDK 9；其中 Lambda、`removeIf` 从 JDK 8 提供，`List.of` 从 JDK 9 提供。

## 用位置编辑清单

`List` 的索引从 0 开始，`get(index)` 读取，`set(index, value)` 替换；`add(index, value)` 把新元素插到该位置，原来的元素向后移动。`indexOf` 找第一次相等的位置，`lastIndexOf` 找最后一次，没找到返回 `-1`。

`subList(from, to)` 的范围包含 `from`，不包含 `to`。它是原列表上的视图；修改视图通常会修改原列表，原列表经其他途径发生结构变化后，该视图的后续行为可能失效。若要独立保留前两项，用 `new ArrayList<>(list.subList(0, 2))` 复制。

还要留意重载：`List<Integer>` 上的 `remove(1)` 删除索引 1，`remove(Integer.valueOf(1))` 才删除第一个值为 1 的元素。列表接口来自 `java.util.List`，不要误导入图形界面的 `java.awt.List`。

## 让迭代器管理自己的位置

![迭代器从第一个元素前方依次经过所有元素](./images/iterator.png)

图中的位置标记从首元素之前开始；`hasNext` 判断是否还有下一项，`next` 返回它并推进遍历位置。到末尾还调用 `next` 会抛出 `NoSuchElementException`。这是理解游标的示意，具体迭代器不一定用实际指针实现。

`Iterator.remove` 删除的是上一次 `next` 返回的元素。必须先取元素，并且每次取出后最多删除一次，否则会抛出 `IllegalStateException`；某些只读集合的迭代器也不支持删除。

增强 `for` 遍历 `Iterable` 时在背后使用迭代器，适合只读遍历。遍历数组则采用按下标访问的语义，不需要数组实现 `Iterable`。想按条件删除，可用显式迭代器，也可以让 `removeIf` 表达删除条件。

## 完整例子：清理完成项并插入测试步骤

保存为 `Lists.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/lists-and-iteration/Lists.java)。

```java
import java.util.*;

public class Lists {
	public static void main(String[] args) {
		List<String> tasks = new ArrayList<>(List.of("read", "done", "write", "done"));
		tasks.add(1, "review");
		tasks.set(0, "plan");
		for (Iterator<String> it = tasks.iterator(); it.hasNext();) {
			if (it.next().equals("done")) it.remove();
		}
		System.out.println(tasks);
		ListIterator<String> edit = tasks.listIterator();
		while (edit.hasNext()) {
			if (edit.next().equals("review")) edit.add("test");
		}
		System.out.println(tasks);
		while (edit.hasPrevious()) System.out.print(edit.previous() + " ");
		System.out.println();
		List<String> firstTwo = new ArrayList<>(tasks.subList(0, 2));
		tasks.removeIf(s -> s.equals("plan"));
		System.out.println("copy=" + firstTwo);
		List<Integer> numbers = new ArrayList<>(List.of(1, 2, 1));
		numbers.remove(Integer.valueOf(1));
		System.out.println("numbers=" + numbers);
	}
}
```

运行：

```shell
javac -encoding UTF-8 Lists.java
java Lists
```

输出：

```text
[plan, review, write]
[plan, review, test, write]
write test review plan
copy=[plan, review]
numbers=[2, 1]
```

第一次遍历删除两个 `done`；第二次使用 `ListIterator.add` 在刚返回的 `review` 之后插入 `test`。`ListIterator` 的位置在两个元素之间，支持 `previous` 反向取值，还提供 `nextIndex`、`previousIndex`。`set` 替换刚返回的项，`add` 插到游标前方；调用顺序仍要遵守各方法的状态约定。

## 快速失败不能充当同步机制

`ArrayList` 的迭代器会记录结构修改信息。遍历期间通过迭代器之外的方式增删，可能在下一次检查时抛出 `ConcurrentModificationException`，这就是快速失败。它也可能发生在只有一个线程的程序中，并不专指多线程竞争。

内部常见 `modCount` 与预期值比较只是实现手段；异常检测尽力而为，程序不能依赖“必须抛异常”来保证正确性。`set` 替换元素通常不是结构修改，但也不意味着跨线程访问就安全。相关约定见 [ArrayList 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/ArrayList.html)。

`Collections.synchronizedList` 同步单次方法调用，遍历时还应按文档要求在返回的列表对象上持锁。读多写少时可研究 `CopyOnWriteArrayList`，它的遍历基于快照，写入会复制数组，成本和可见性规则都不同。

## 什么时候选择链表

![双向链表的头尾节点和前后链接](./images/double-linked-list.png)

图中 `head` 指向第一节点、`tail` 指向最后节点，中间节点各有前驱和后继。`LinkedList` 能高效处理首尾操作，但按下标定位仍要遍历节点。

不要仅凭“插入多”就换成 `LinkedList`：先走到中间位置的成本可能高于数组移动，节点还需要额外内存。一般清单优先从 `ArrayList` 开始；主要做首尾队列操作时，通常用 `ArrayDeque`；确实需要链表语义再选择 `LinkedList`。

`Vector` 是带同步方法的历史动态数组，仍可在旧接口里遇见；`Enumeration` 则只有遍历方法，不提供迭代器式删除。`ArrayList` 的扩容比例、默认数组何时分配属于实现细节，业务逻辑不应依赖固定的 1.5 倍；创建 `new ArrayList<>(100)` 只预留容量，列表的 `size()` 仍为 0。

## 把元素变化与容器变化分开

增强 `for` 中给循环变量重新赋值，不会替换原列表的那个位置；需要替换时使用 `set`、`ListIterator.set` 或 `replaceAll`。如果元素本身是可变对象，通过引用修改字段会影响该对象，但这与修改列表结构又是两件事。

`Arrays.asList(array)` 返回由原数组支持的固定大小列表，通常可以 `set`，却不能 `add` 或 `remove`，修改会在数组和列表之间反映。`List.of` 连替换都不支持，而且拒绝 `null`。在开始编辑前用 `new ArrayList<>(input)` 复制，可以得到明确可修改的列表，但仍只是浅复制。

列表已经按某个比较器排序时，可以用 `Collections.binarySearch` 查找；必须使用与排序一致的比较规则。未找到时返回负的插入点编码，不能把所有负值都当成合法索引传给 `get`。这也说明“读操作”不仅要选容器，还要遵守操作本身的前提。
