---
title: Java：复制文件并读写文本
image: ./images/byte-and-character-streams-cover.webp
published: 2026-12-02
description: 用字节流无损复制二进制文件，用字符流读写文本，掌握有效长度、换行、缓冲、刷新与关闭。
tags: [Java, 标准库]
category: Java
slug: java/byte-and-character-streams
series: Java 标准库与并发
seriesOrder: 6
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E6%96%87%E4%BB%B6%E4%B8%8EIO/
---

复制图片时要逐字节保留内容，统计文本行时则需要正确解码。字节流与字符流处理的对象不同，选错之后，即使程序不抛异常，也可能把文件悄悄改坏。

本文以 JDK 24 为基线，完整示例最低 JDK 11。输入、输出都以当前程序为参照：从文件、网络进入程序的是输入，程序写到外部的是输出。

## 为数据选择合适的流

| 数据 | 输入抽象 | 输出抽象 | 常见包装 |
| --- | --- | --- | --- |
| 图片、压缩包、任意二进制 | `InputStream` | `OutputStream` | `BufferedInputStream` / `BufferedOutputStream` |
| 已指定编码的文本 | `Reader` | `Writer` | `BufferedReader` / `BufferedWriter` |
| 内存中的字节或字符 | `ByteArrayInputStream` / `StringReader` | `ByteArrayOutputStream` / `StringWriter` | 可与其他包装组合 |

`FileInputStream`、`FileOutputStream` 连接文件；`InputStreamReader`、`OutputStreamWriter` 连接字节和字符两个层次；缓冲流在外层暂存数据，减少小块访问底层资源的次数。这种一层包一层的组合体现装饰器思路，不要求为每种组合创建新的继承类。

管道流 `PipedInputStream` / `PipedOutputStream` 以及字符版本还可以连接线程，但需要正确安排两端和关闭时机；普通生产者消费者任务通常更适合使用阻塞队列。

## 完整例子：无损复制与逐行读取

保存为 `Streams.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/byte-and-character-streams/Streams.java)。

```java
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Arrays;

public class Streams {
	public static void main(String[] args) throws Exception {
		Path dir = Files.createTempDirectory("java-streams-");
		Path source = dir.resolve("source.bin");
		Path target = dir.resolve("copy.bin");
		Files.write(source, new byte[]{0, 1, 2, (byte) 255, 3});
		try (InputStream in = new BufferedInputStream(Files.newInputStream(source));
			OutputStream out = new BufferedOutputStream(Files.newOutputStream(target))) {
			byte[] block = new byte[2];
			int count;
			while ((count = in.read(block)) != -1) out.write(block, 0, count);
		}
		System.out.println("same=" + Arrays.equals(Files.readAllBytes(source), Files.readAllBytes(target)));
		Path text = dir.resolve("notes.txt");
		try (BufferedWriter out = Files.newBufferedWriter(text, StandardCharsets.UTF_8)) {
			out.write("雨");
			out.newLine();
			out.write("sun");
		}
		try (BufferedReader in = Files.newBufferedReader(text, StandardCharsets.UTF_8)) {
			String line;
			while ((line = in.readLine()) != null) System.out.println("line=" + line);
		}
		for (Path p : new Path[]{text, target, source, dir}) Files.delete(p);
	}
}
```

运行：

```shell
javac -encoding UTF-8 Streams.java
java Streams
```

输出：

```text
same=true
line=雨
line=sun
```

程序先自己创建包含 `0xFF` 的五字节输入，再用长度为 2 的缓冲数组复制。最后一次读取只有一个有效字节，因此必须 `write(block, 0, count)`；写整个数组会把上一次残留的数据带进目标。`same=true` 表明复制结果与原始数据完全一致。

## 读取次数与文件大小不是一回事

`InputStream.read()` 返回 `int`：正常字节是 0–255，末尾用 `-1` 表示。不要先强制转为 `byte` 再判断，否则 `0xFF` 会与结束标记混淆。

`read(byte[])` 的返回值是本次有效数量，可能小于数组长度；读到末尾返回 `-1`。缓冲数组只是每批最多能容纳多少字节，不保证每次填满。`available()` 表示无需阻塞即可读取的估计量，不能用来可靠获取完整文件大小或判断网络消息是否结束。

字节流可以复制任何文件。不能把每一小块任意转成字符串后再写回：多字节字符可能恰好跨块，而且图片、压缩包本来就不是文本。一次性 `readAllBytes` 很方便，却会让文件整体进入内存，大文件应分块处理；单纯复制文件也可考虑 `Files.copy`。

## 文本读取需要编码与行边界

示例的 Reader 与 Writer 都显式选择 UTF-8。`Reader.read()` 读取的是 UTF-16 代码单元，补充字符可能占两个 `char`，因此“读取一个 char”不总等于读取一个用户看到的字符。

`BufferedReader.readLine()` 在末尾返回 `null`，空行则返回空字符串；它移除了行结束符，所以按行读取再写出可能改变原来的换行形式。`BufferedWriter.newLine()` 使用当前系统行分隔符：Windows 通常为 CRLF，Linux 与现代 macOS 通常为 LF。如果文件格式或网络协议明确要求 `\n` 或 `\r\n`，应写固定的协议分隔符。

`FileReader`、`FileWriter` 是处理文件文本的便利类，JDK 11 起有显式字符集构造器。使用不带字符集的重载会依赖默认编码；新代码直接写清编码更便于跨环境运行。字节与字符转换的进一步边界见[编码与资源关闭](../encoding-and-resources/)。

## 刷新与关闭各负责什么

`flush` 推送 Java 层缓冲中的输出，让流继续可用；`close` 完成必要刷新并释放资源，之后不能继续写。关闭外层包装通常会关闭底层流，所以示例用 try-with-resources 管理整条链。两项资源按声明的逆序关闭，输出会先关闭，再关闭输入。

创建 `FileOutputStream(path)` 或默认的文件 Writer 会覆盖现有文件内容，缺失的文件可被创建，但父目录不会自动创建。需要追加时用对应的 append 构造器，或 `Files.newOutputStream` 配合 `CREATE`、`APPEND`。不要等到打开输出流之后才决定是否覆盖，因为截断可能已经发生。

缓冲能减少小块读写的开销，但不是任意场景都更快；本例故意用小数组展示正确性，实际文件传输可采用数 KiB 的块，并按真实任务测量。通用读写约定见 [InputStream](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/io/InputStream.html) 与 [Reader](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/io/Reader.html)。

## 用结果验证复制完整性

文件大小相同只是第一步，并不能证明每个字节相同。示例用 `Arrays.equals` 比较两份小文件的全部字节；真实大文件可以流式计算摘要再比较，或者在需求允许时逐块比较。不要用文本编辑器打开二进制文件后的显示效果判断复制是否完整。

源和目标还必须是不同文件。若先打开输出端把同一文件截断，再打开输入端，原始数据可能已经丢失；路径文字不同也可能通过符号链接指向同一文件，可按场景使用 `Files.isSameFile` 检查。文件复制的正确性同时涉及数据循环、目标选择与失败后的残留处理，不能只观察循环是否正常退出。
