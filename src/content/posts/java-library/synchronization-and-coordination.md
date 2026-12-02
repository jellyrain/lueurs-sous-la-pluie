---
title: Java：保护共享数据并协调交接
image: ./images/synchronization-and-coordination-cover.webp
published: 2026-12-02
description: 用容量为一的交接槽理解同一把锁、条件循环、wait 与 notifyAll，再识别死锁及成熟协作工具的适用场景。
tags: [Java, 标准库]
category: Java
slug: java/synchronization-and-coordination
series: Java 标准库与并发
seriesOrder: 10
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%A4%9A%E7%BA%BF%E7%A8%8B/
---

两个售票窗口同时读取“还剩一张票”，随后都完成出售，就会卖出同一张票。即使每次读取和赋值都很简单，“判断还有票，再扣减”仍是一个需要整体保护的操作。另一个常见问题是交接：消费者不应该从空托盘取东西，生产者不应该覆盖尚未取走的东西。

本文以 JDK 24 为基线，完整示例最低 JDK 8。先用一个容量为 1 的交接槽，把互斥和等待条件放在同一对象中。

## 同一把锁保护同一组不变量

`synchronized` 让同一时刻最多一个线程持有指定对象的监视器，也让正确使用同一监视器的线程之间建立可见性关系。实例同步方法锁住 `this`，静态同步方法锁住该类的 `Class` 对象；不同对象的实例同步方法并不共享一把锁。

同步代码块可使用专用 `private final Object lock`，但所有访问共享状态的路径必须遵守同一规则。只给写方法加锁、读方法不加，或每次新建锁对象，都无法完整保护数据。`volatile` 可以提供可见性等保证，却不能让 `count++` 这种读、改、写组合自动原子化。

只读访问也需要正确发布对象及其状态；“大家都只读，所以一定安全”忽略了初始化是否已经对其他线程可见。不可变值和受控发布可以简化这类问题。

## 完整例子：交替放入和取出数据

保存为 `Coordination.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/synchronization-and-coordination/Coordination.java)。

```java
public class Coordination {
	static final class Slot {
		private Integer value;
		synchronized void put(int next) throws InterruptedException {
			while (value != null) wait();
			value = next;
			notifyAll();
		}
		synchronized int take() throws InterruptedException {
			while (value == null) wait();
			int result = value;
			value = null;
			notifyAll();
			return result;
		}
	}
	public static void main(String[] args) throws InterruptedException {
		Slot slot = new Slot();
		Thread producer = new Thread(() -> {
			try {
				for (int i = 1; i <= 3; i++) slot.put(i);
			} catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
		});
		Thread consumer = new Thread(() -> {
			try {
				int total = 0;
				for (int i = 0; i < 3; i++) total += slot.take();
				System.out.println("sum=" + total);
			} catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
		});
		producer.start(); consumer.start();
		producer.join(); consumer.join();
		System.out.println("done");
	}
}
```

运行：

```shell
javac -encoding UTF-8 Coordination.java
java Coordination
```

输出：

```text
sum=6
done
```

交接槽的两个方法都锁住同一个 `Slot` 实例。生产者看到已有值就等待，消费者看到没有值就等待；改变条件后调用 `notifyAll`。消费者依次收到 1、2、3，总和为 6，不会覆盖或重复消费。

示例的两端数量一致，生产结束后双方都能正常退出。实际服务还要设计结束标记、取消传播和失败处理；如果一端提前退出而另一端仍等待，仅有 `notifyAll` 不能凭空建立一个可满足的业务条件。

## wait 与通知必须依附于条件

`wait`、`notify`、`notifyAll` 属于 `Object`，调用者必须持有同一对象的监视器，否则抛出 `IllegalMonitorStateException`。`wait` 释放当前对象的监视器并等待，返回前会重新获得它；已经持有的其他对象的锁不会随之释放。

条件必须放在 `while` 中重新检查。唤醒可能是伪唤醒，也可能是其他消费者抢先拿走数据；通知只是让等待线程有机会重新竞争锁，并不把数据或锁直接交给它。

`notify` 选择一个等待者，不能指定哪个；有多个条件或多种角色共用监视器时，唤醒了错误角色可能让进展停住。`notifyAll` 唤醒所有等待者，让每个线程重新检查条件，通常更适合作为简单协议的起点。通知不会立即释放通知线程持有的锁，只有离开同步区后，其他线程才有机会进入。

## 看懂等待状态与锁的释放

![区分监视器竞争无限等待和定时等待的线程状态图](./images/thread-states.png)

图中下方的 `BLOCKED` 专指等待监视器锁；右侧 `WAITING` 与上方 `TIMED_WAITING` 对应不同的等待方式。黄色“运行”只是调度示意，Java 仍将它包含在 `RUNNABLE` 内；图中的 `lock` 也不能泛指所有锁 API，`ReentrantLock` 等可能采用停放等待。

离开 `synchronized` 块，无论正常结束、`return`，还是异常传播，都会释放该块持有的监视器。`sleep`、`yield` 不释放锁。`wait` 释放的是它所属对象的监视器；`join` 等待另一个线程终止，也不负责释放调用者任意持有的业务锁。带超时等待结束后仍必须重新检查业务条件。

## 防止死锁比让线程“跑得公平”更重要

如果线程 A 持有账户 1 的锁并等账户 2，线程 B 持有账户 2 的锁并等账户 1，就形成循环等待。系统不一定抛异常，也不一定整个进程停止；可能只有相关线程卡住，其他线程继续运行。

跨两个资源操作时，先按稳定 ID 排序，始终先锁较小 ID，再锁较大 ID；避免持锁调用未知回调、等待外部 I/O 或等待需要同一把锁才能完成的任务。线程优先级、`sleep` 和 `yield` 都不能修复锁顺序错误。

需要可中断获取、超时或多个条件队列时可用 `ReentrantLock`，并在 `finally` 中 `unlock`；使用 `tryLock` 后只有成功取得锁才可以释放。它与 `synchronized` 是不同工具，不是把方法名替换一下就自动更快。

## 日常代码优先使用成熟协作工具

生产者消费者可以直接使用 `ArrayBlockingQueue` 的 `put`、`take`；计数可根据需求使用 `AtomicInteger`，等待一批任务可用 `CountDownLatch`。这些工具把常见协议封装起来，但仍需设计容量、取消和终止行为。

JDK 24 通过 [JEP 491](https://openjdk.org/jeps/491) 改善了虚拟线程在 `synchronized` 相关阻塞场景中的固定问题；这不会消除锁竞争，也不会修复死锁。监视器等待的精确定义见 [Object.wait](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/lang/Object.html#wait())。
