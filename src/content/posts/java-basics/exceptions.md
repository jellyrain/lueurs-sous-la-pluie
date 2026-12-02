---
title: Java：在失败处恢复并保留诊断信息
image: ./images/exceptions-cover.webp
published: 2026-12-02
description: 在读取记录时局部处理格式错误，理解受检异常、传播、finally 和自动资源关闭，并保留主异常与 suppressed 信息。
tags: [Java, Java SE]
category: Java
slug: java/exceptions
series: Java 语言基础
seriesOrder: 16
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%BC%82%E5%B8%B8/%E5%BC%82%E5%B8%B8%E6%A6%82%E8%BF%B0/
---

读入一批观测记录，其中一行写成了 `rain` 而不是数字。程序可以跳过这一行继续求和，也可以判定整批数据无效；无论选择哪种策略，都应让调用者知道失败发生在哪里，并确保已经打开的资源被正确关闭。

本文以 JDK 24 为基线，完整示例最低支持 Java 8。异常表示执行时的非正常完成，不是源码语法错误，也不一定代表整个 JVM 立即退出。

## 先决定恢复发生在哪一层

一行格式错误可以由逐行处理的代码报告并跳过；输入流整体无法继续读取，则往往需要结束这一批。把两者包进一个大 `catch`，会让程序无法区分“这一条记录不好”与“后续数据根本没有读到”。

保存为 `ParseReadings.java`：

```java
import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.io.UncheckedIOException;

public class ParseReadings {
    static final class FaultyResource implements AutoCloseable {
        @Override public void close() {
            throw new IllegalStateException("close failed");
        }
    }

    public static void main(String[] args) {
        int sum = 0;
        try (BufferedReader reader = new BufferedReader(new StringReader("12\nrain\n6\n"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                try {
                    sum += Integer.parseInt(line);
                } catch (NumberFormatException e) {
                    System.out.println("invalid=" + line);
                }
            }
            System.out.println("sum=" + sum);
        } catch (IOException e) {
            throw new UncheckedIOException("cannot read readings", e);
        } finally {
            System.out.println("finished");
        }

        try (FaultyResource resource = new FaultyResource()) {
            throw new IllegalArgumentException("operation failed");
        } catch (RuntimeException e) {
            System.out.println("primary=" + e.getMessage());
            for (Throwable suppressed : e.getSuppressed()) {
                System.out.println("suppressed=" + suppressed.getMessage());
            }
        }
    }
}
```

编译并运行：

```shell
javac -encoding UTF-8 ParseReadings.java
java ParseReadings
```

输出：

```text
invalid=rain
sum=18
finished
primary=operation failed
suppressed=close failed
```

第一个 `try` 演示每行恢复和资源关闭；第二个刻意让操作和关闭同时失败，用于观察异常信息的保留方式。真实业务是否允许跳过错误行，需要明确写入数据处理规则，不能因为能够捕获就默认忽略。

## Throwable 体系与编译器要求

`Throwable` 是可抛出对象的共同父类，下面主要有 `Error` 与 `Exception`。`RuntimeException` 是 `Exception` 的子类。编译器要求处理或声明的受检异常，通常是除 `RuntimeException`、`Error` 及它们子类之外的 `Throwable` 类型。

“受检”指编译器检查调用链有没有按规则捕获或声明，并不是异常在编译时发生。`IOException` 是常见受检异常；`NumberFormatException`、`NullPointerException`、`ArrayIndexOutOfBoundsException`、`ClassCastException`、`ArithmeticException` 通常属于运行时异常，没有同样的强制声明义务。

`StackOverflowError`、`OutOfMemoryError` 则属于 `Error`。它们可以在语法上被捕获，但普通业务代码通常缺乏可靠恢复条件，不宜用 `catch (Throwable)` 一把吞掉。数组越界、空指针等也应先修正前置条件与程序逻辑，不要靠反复捕获掩盖错误；外部文本解析失败则是可以预见的输入边界。`Scanner.nextInt()` 遇到不符合整数格式的 token 时，还可能抛出 `InputMismatchException`，可以先检查输入或在对应输入边界处理。

## 抛出后从哪里继续

抛出异常时，当前语句后的正常执行路径中止。运行时沿调用栈寻找兼容的处理器，经过必要的清理后进入对应 `catch`。捕获成功后，从整个 `try/catch` 之后继续，不会自动跳回刚才失败的那条语句。

示例将解析的 `try` 放在循环内部，因此每轮可以独立处理，下一行照常读取。若把它放在循环外，第一条格式错误就会离开整个循环。未捕获异常到达线程边界时，该线程会因异常结束；`main` 可以声明受检异常而由启动器报告，并不存在“所有异常都必须在 main 中被 catch”的语言要求。

多个 `catch` 从具体子类写到较宽的父类，否则后面分支可能永远无法到达。处理方式相同的无继承关系异常可以用 `catch (A | B e)` 合并；不能同时把父类和子类列在同一个多重捕获中。

## finally 用于清理，不用于覆盖结果

普通 `try` 后可跟 `catch`、`finally` 或两者。`finally` 通常在正常离开、`return` 或异常离开时运行；不是只有发生异常才执行。它也不是绝对保证：进程被强制终止、虚拟机崩溃、调用退出方法，或者执行始终未离开 `try`，都可能不发生预期的清理。

不要在 `finally` 写 `return` 或再抛一个无关异常。它们可能覆盖原来准备返回的结果或正在传播的异常，破坏真正故障的诊断。示例只在 `finally` 输出完成标记，资源交由自动关闭。

## 自动关闭保留哪一个失败

实现 `AutoCloseable` 的资源适合 `try (resource...)`。资源按声明的相反顺序关闭，正常结束和异常结束都进入关闭流程。如果主体已失败、关闭又失败，主体异常保持为主异常，关闭失败通过 `getSuppressed()` 关联进去。示例因此得到 `operation failed` 和 `close failed` 两条不同信息。

若主体成功但关闭失败，关闭异常本身会向外传播。手写 `finally { resource.close(); }` 容易覆盖原异常或忘记处理部分初始化失败，优先使用 try-with-resources 更稳妥。文件、连接等资源需要确定性关闭，不能把垃圾回收当关闭协议。

## 保留诊断，再转换用户提示

`getMessage()` 只给出异常自己的说明，可能为 `null`，也不一定适合直接展示给用户。`printStackTrace()` 默认向标准错误打印类型、调用栈、cause 与 suppressed，调试时有用；正式服务通常将完整异常交给日志框架，并给用户稳定、适当的提示。

转换异常时保留 cause，例如示例的 `new UncheckedIOException("cannot read readings", e)`。只复制 `e.getMessage()` 会丢失原始类型和调用链。异常对象的诊断约定可查 [JDK 24 Throwable 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/lang/Throwable.html)。
