---
title: Java：启动任务并等待线程完成
image: ./images/threads-and-tasks-cover.webp
published: 2026-12-02
description: 启动平台线程与虚拟线程，用 join 等待完成、用中断协作取消，并正确理解 Java 的六种线程状态。
tags: [Java, 标准库]
category: Java
slug: java/threads-and-tasks
series: Java 标准库与并发
seriesOrder: 9
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%A4%9A%E7%BA%BF%E7%A8%8B/
---

程序等待网络响应时，另一项工作仍然可以继续；但如果只是把同一段计算拆成许多线程，也可能因调度与共享数据开销变慢。写并发程序，第一步是把“要做的任务”与“执行任务的线程”区分开，再明确等待和取消方式。

本文以 JDK 24 为基线，完整示例最低 JDK 21，使用了正式的虚拟线程。平台线程、`Runnable` 与 `join` 的基础用法在更早版本已经提供。

## 并发、并行、进程与线程

程序是一组指令与资源，进程是程序的一次运行，拥有独立的运行环境。线程是进程中的执行活动，多个线程可以共享同一进程的对象，也有各自的调用栈。

并发指多项任务在重叠的时间范围内推进，并不限定单核；并行指在某一时刻实际同时执行，多核可为计算任务提供并行能力。单核也能通过交替调度实现并发。线程多不保证更快，收益取决于等待比例、CPU 核数、共享资源与任务粒度。

`Runnable` 描述不返回结果的任务，`Callable<V>` 描述能返回结果并可抛异常的任务；后者通常交给[执行器](../executors-and-futures/)。`Thread` 管理线程生命周期。继承 `Thread` 可以重写 `run`，也可以把独立的 `Runnable` 传给线程，后者更方便让任务脱离执行方式。

## 完整例子：启动、等待与请求取消

保存为 `Tasks.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/threads-and-tasks/Tasks.java)。

```java
import java.util.concurrent.CountDownLatch;

public class Tasks {
	static final class NamedTask extends Thread {
		NamedTask() { super("platform"); }
		@Override public void run() { System.out.println(getName() + ":done"); }
	}
	public static void main(String[] args) throws InterruptedException {
		Thread first = new NamedTask();
		System.out.println(first.getState());
		first.start();
		first.join();
		System.out.println(first.getState());
		Runnable work = () -> System.out.println(Thread.currentThread().getName() + ":done");
		Thread second = Thread.ofVirtual().name("virtual").unstarted(work);
		second.start();
		second.join();
		CountDownLatch entered = new CountDownLatch(1);
		Thread sleeper = new Thread(() -> {
			entered.countDown();
			try {
				Thread.sleep(60_000);
			} catch (InterruptedException ex) {
				Thread.currentThread().interrupt();
				System.out.println("cancelled");
			}
		}, "sleeper");
		sleeper.start();
		entered.await();
		sleeper.interrupt();
		sleeper.join();
		System.out.println("alive=" + sleeper.isAlive());
	}
}
```

运行：

```shell
javac -encoding UTF-8 Tasks.java
java Tasks
```

输出：

```text
NEW
platform:done
TERMINATED
virtual:done
cancelled
alive=false
```

第一个任务通过子类启动，第二个任务由 Lambda 形式的 `Runnable` 交给虚拟线程。两者都用 `start` 开始新线程；对平台线程直接调用 `run` 不会启动新线程，通常只是当前线程中的普通方法调用，直接调用虚拟线程的 `run` 则不会执行任务。一个线程对象最多启动一次，终止后再次 `start` 会抛出 `IllegalThreadStateException`。

`join` 等待指定线程终止，因此输出在等待点之后才继续；它不是提高另一线程优先级的“加塞”。带超时的 `join` 可能在线程仍活跃时返回，返回后要按需求检查 `isAlive`。正确完成的 `join` 还建立相应的内存可见性保证。

## 用中断表达协作取消

第三个线程通过 `CountDownLatch` 告知主线程自己已开始，然后执行可中断等待。主线程调用 `interrupt` 请求取消，`sleep` 抛出 `InterruptedException`，工作线程恢复中断标记并退出。

中断不是强制终止，也不会在任意一行代码自动抛异常。计算循环应定期检查 `isInterrupted`；捕获中断后，可以退出、向上传播，或在无法传播时恢复标记，避免吞掉取消请求。`Thread.interrupted()` 检查并清除当前线程标记，和实例方法 `isInterrupted()` 不同。

`sleep` 暂停当前线程，不释放已经持有的监视器；实际恢复时间还受调度影响。`yield` 只是调度提示，不能保证其他线程先运行。线程优先级也不能表达先后依赖：平台线程的效果受系统影响，虚拟线程优先级固定为普通级别。

平台线程可用 `getPriority` 查询、`setPriority` 设置 1 至 10 的请求级别，常量 `MIN_PRIORITY`、`NORM_PRIORITY`、`MAX_PRIORITY` 分别为 1、5、10；这个数值不能保证执行机会或输出顺序。给线程设置 `name` 或调用 `setName` 则有助于日志诊断，与调度顺序无关。

不要使用 `stop`、`suspend`、`resume` 控制业务任务。这些旧 API 具有不安全的历史语义；JDK 24 的 `stop` 总是抛出 `UnsupportedOperationException`，`suspend`、`resume` 已从 API 移除。状态一致性与终止过程应由任务自己协作完成。

## 把概念图对应到六种正式状态

![把线程生命周期概括为新建就绪运行阻塞与结束的示意图](./images/thread-lifecycle.png)

图把调度过程中的“就绪”和“运行”分开，适合观察启动与暂停的大方向，但它不是 Java 枚举的精确状态表。图里的 `stop`、`suspend`、`resume` 也不能作为当前代码的操作建议。

Java 的 `Thread.State` 只有六种：

| 状态 | 常见含义 |
| --- | --- |
| `NEW` | 已创建，尚未启动 |
| `RUNNABLE` | 正在 JVM 中执行，或具备执行条件 |
| `BLOCKED` | 等待进入某个 `synchronized` 监视器 |
| `WAITING` | 不带超时的 `wait`、`join`、`park` 等等待 |
| `TIMED_WAITING` | `sleep` 或带时间限制的相应等待 |
| `TERMINATED` | 执行结束，正常返回或未捕获异常都可能导致结束 |

`getState()` 是观察瞬间的状态，不能用轮询状态来代替同步协议。Java 没有独立的 `RUNNING` 枚举，而且操作系统层面的某些 I/O 等待也可能表现为 `RUNNABLE`。定义见 [Thread.State](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/lang/Thread.State.html)。

## 平台线程与虚拟线程的适用边界

虚拟线程适合大量主要在等待 I/O 的任务，不会使 CPU 密集计算自动突破硬件吞吐量。一个虚拟线程执行一个任务即可，不需要再把虚拟线程做成固定大小的复用池；数据库连接数、远端限流等稀缺资源仍要单独限制。

平台线程可在启动前调用 `setDaemon(true)` 设为守护线程；当所有已启动的非守护线程结束，JVM 可以开始退出，守护线程的清理逻辑不保证完成。虚拟线程始终是守护线程，所以主流程要等待重要任务完成。线程调度、取消和生命周期约定见 [Thread 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/lang/Thread.html)。
