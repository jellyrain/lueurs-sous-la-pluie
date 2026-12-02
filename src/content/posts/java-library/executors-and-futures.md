---
title: Java：提交并发任务并收集结果
image: ./images/executors-and-futures-cover.webp
published: 2026-12-02
description: 用执行器提交任务，通过 Future 收集结果、检查失败和取消等待，明确池容量、关闭与虚拟线程的边界。
tags: [Java, 标准库]
category: Java
slug: java/executors-and-futures
series: Java 标准库与并发
seriesOrder: 11
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%A4%9A%E7%BA%BF%E7%A8%8B/
---

同时查询几个来源时，为每次请求手工创建线程、收集结果和关闭线程，容易把异常遗漏在后台。执行器接收任务，`Future` 代表尚未完成的结果，让提交、等待、失败与取消有统一入口。

本文以 JDK 24 为基线，完整示例最低 JDK 21：执行器与 `Future` 从 JDK 5 提供，执行器的自动关闭支持从 JDK 19 提供，虚拟线程执行器从 JDK 21 正式提供。

## 给任务一个明确的执行范围

`Runnable` 的 `run` 没有返回值，`Callable<T>` 的 `call` 返回 `T` 并可抛出异常。`execute` 提交不需要结果的任务，`submit` 返回 `Future`，让调用者以后获取结果或取消。

固定线程池复用有限个平台线程。虚拟线程执行器为每个任务创建一个虚拟线程，适合大量等待型工作；它不是一个限制外部资源并发数的池。任务很多时，数据库连接、请求配额仍需信号量、连接池或其他明确的容量控制。

## 完整例子：收集结果、检查失败与取消等待

保存为 `Futures.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/executors-and-futures/Futures.java)。

```java
import java.util.List;
import java.util.concurrent.*;

public class Futures {
	public static void main(String[] args) throws Exception {
		try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
			List<Future<Integer>> results = pool.invokeAll(List.of(() -> 10, () -> 20));
			int total = 0;
			for (Future<Integer> result : results) total += result.get();
			System.out.println("total=" + total);
			Future<Integer> failed = pool.submit(() -> { throw new IllegalArgumentException("bad data"); });
			try { failed.get(); }
			catch (ExecutionException ex) { System.out.println("failure=" + ex.getCause().getMessage()); }
			CountDownLatch entered = new CountDownLatch(1);
			Future<?> waiting = pool.submit(() -> {
				entered.countDown();
				try { Thread.sleep(60_000); }
				catch (InterruptedException ex) { Thread.currentThread().interrupt(); }
			});
			entered.await();
			System.out.println("cancel=" + waiting.cancel(true));
		}
		try (ExecutorService virtual = Executors.newVirtualThreadPerTaskExecutor()) {
			Future<String> message = virtual.submit(() -> "virtual-result");
			System.out.println(message.get(2, TimeUnit.SECONDS));
		}
	}
}
```

运行：

```shell
javac -encoding UTF-8 Futures.java
java Futures
```

输出：

```text
total=30
failure=bad data
cancel=true
virtual-result
```

两个整数任务交给固定线程池，`invokeAll` 等待全部结束并按输入任务顺序返回 `Future` 列表，而不是按完成顺序。结果是 30，与两个工作线程谁先获得 CPU 无关。

失败任务并不会因为在后台抛异常就自动从主线程抛出。调用 `get` 时得到 `ExecutionException`，真正的任务异常位于 `getCause()`。如果提交后完全不查看 Future，任务失败就很容易被忽略。

## 超时、失败、取消是不同结果

`get()` 可以一直等待，`get(timeout, unit)` 为这次等待设置上限，超时抛 `TimeoutException`。超时不等于任务自动停止；需要取消时，还要根据任务语义调用 `cancel`，并处理清理。

`cancel(true)` 尝试中断正在执行的任务，成功意味着 Future 进入取消状态，不保证任务代码已经物理停止。示例通过门闩确认任务已开始，再请求取消；任务在 `sleep` 中响应中断。取消之后调用 `get` 会抛出 `CancellationException`。

如果任务捕获中断后继续执行，或长期执行不能被中断的操作，取消可能无法及时释放资源。主线程自己等待时也可能被中断；上层应决定传播中断还是完成清理后恢复标记，不能把所有等待失败都改成一个默认结果。

## 执行器也需要关闭

示例用 try-with-resources 限定执行器生命周期。`close()` 会发起关闭并等待已提交任务结束，因此退出作用域可能阻塞；一个永不响应取消的任务可能阻止程序结束。

`shutdown()` 拒绝新任务，允许已提交任务继续；`shutdownNow()` 尝试中断运行任务并返回尚未开始的任务，它同样不能强杀任意代码。`awaitTermination` 用于在关闭后等待实际终止，等待超时要有后续策略。这些区别见 [ExecutorService 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/concurrent/ExecutorService.html)。

对于 JDK 8–18 代码，需要在 `finally` 中显式关闭执行器并安排等待；不能直接复制此处把执行器放入资源列表的写法。共享执行器则应由它的拥有者统一关闭，不能让一个普通工具方法结束时关掉其他调用方的任务。

## 容量与结果顺序需要单独设计

`newFixedThreadPool` 限制工作线程数量，但默认队列没有一个小的固定上限；生产速度长期高于处理速度，等待任务仍会持续占内存。真实服务可显式建立 `ThreadPoolExecutor`，设置有界队列、拒绝策略和监控，避免把“线程数固定”误当成“系统负载有界”。

任务之间若互相等待，又共享一个很小的池，可能把所有工作线程占满并导致没有线程执行被等待的任务。先画清依赖，再决定是否需要分池、异步组合或让调用层处理依赖。

希望谁先完成就先处理谁时，可用 `ExecutorCompletionService`；要组合异步阶段可用 `CompletableFuture`，使用阻塞操作时应明确传入合适执行器，避免无意挤占公共池。虚拟线程使“一项任务一个线程”的直线式代码更便宜，但不会替代超时、错误检查和资源边界。

重复执行任务时可使用 `ScheduledExecutorService`。固定频率按计划时间推进，固定延迟则从上一次结束后再等待指定间隔；任务耗时超过间隔时，两者表现不同。周期任务抛出未处理异常还可能停止后续执行，所以失败策略应写在任务边界内并可被监控。

最后要区分“按顺序读取结果”和“按顺序执行任务”。遍历 Future 列表逐个 `get` 不会把已经提交的任务变回串行，但若第一个很慢，调用者会先阻塞在它那里。需要及时展示进展时，按完成顺序收集；需要报告保持输入顺序时，保留索引再排序输出。
