---
title: Java：正确转换编码并关闭资源
image: ./images/encoding-and-resources-cover.webp
published: 2026-12-02
description: 将 GBK 文件转换为 UTF-8，报告无效字节序列，并用 try-with-resources 与明确的资源所有权完成清理。
tags: [Java, 标准库]
category: Java
slug: java/encoding-and-resources
series: Java 标准库与并发
seriesOrder: 7
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E6%96%87%E4%BB%B6%E4%B8%8EIO/
---

收到一份 GBK 文本，却按 UTF-8 打开，常会出现乱码；输出流没有关闭，又可能只写了一部分内容。字符编码决定如何解释字节，资源管理决定何时完成写入和释放句柄，这两件事都需要写进程序的约定。

本文以 JDK 24 为基线，完整示例最低 JDK 11。JDK 18 起标准 API 的默认字符集统一为 UTF-8，但控制台等仍有专门规则；不要再假定“中文 Windows 上默认一定是 GBK”。

## 字符集与编码规则

![ASCII GBK与Unicode以及相应编码方案的关系](./images/charset.jpg)

图中 Unicode 对应 UTF-8、UTF-16、UTF-32 三种编码方案，应重点看右侧的一对多关系：抽象字符与码点是一层，如何变成字节是另一层。Java 的 `Charset` API 为实际转换提供统一入口。

ASCII 定义 128 个字符；ISO-8859-1 使用单字节表示它自己的字符范围，“扩展 ASCII”并不是一个唯一编码。GB2312、GBK、GB18030 属于不同标准或兼容体系，不能只因为文件含中文就随意选一个。Unicode 也不是“每个字符固定四字节”：UTF-8 使用一至四字节，UTF-16 使用一个或两个 16 位代码单元。

通常一个常用汉字在 UTF-8 中占 3 字节，但 emoji 等补充字符可占 4 字节；字符串的 `length()` 统计 UTF-16 代码单元数，不是 UTF-8 字节数。

## 完整例子：把 GBK 文件转换为 UTF-8

保存为 `Encoding.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/encoding-and-resources/Encoding.java)。示例自己建立 GBK 输入文件，不依赖编辑器编码设置；标准 OpenJDK 发行版提供这里使用的 GBK 字符集。

```java
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.*;
import java.nio.file.*;

public class Encoding {
	public static void main(String[] args) throws Exception {
		Path dir = Files.createTempDirectory("java-encoding-");
		Path gbk = dir.resolve("gbk.txt");
		Path utf8 = dir.resolve("utf8.txt");
		Charset sourceCharset = Charset.forName("GBK");
		Files.write(gbk, "你好".getBytes(sourceCharset));
		try (Reader in = new InputStreamReader(Files.newInputStream(gbk), sourceCharset);
			Writer out = new OutputStreamWriter(Files.newOutputStream(utf8), StandardCharsets.UTF_8)) {
			char[] buffer = new char[16];
			int count;
			while ((count = in.read(buffer)) != -1) out.write(buffer, 0, count);
		}
		System.out.println("text=" + Files.readString(utf8, StandardCharsets.UTF_8));
		System.out.println("bytes=" + Files.size(gbk) + "->" + Files.size(utf8));
		try {
			StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
				.decode(ByteBuffer.wrap(new byte[]{(byte) 0xC3, 0x28}));
		} catch (CharacterCodingException ex) {
			System.out.println("invalid=rejected");
		}
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (PrintStream log = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
			log.println("saved");
			if (log.checkError()) throw new IOException("print failed");
		}
		System.out.println("log=" + bytes.toString(StandardCharsets.UTF_8).strip());
		Files.delete(utf8);
		Files.delete(gbk);
		Files.delete(dir);
	}
}
```

运行：

```shell
javac -encoding UTF-8 Encoding.java
java Encoding
```

输出：

```text
text=你好
bytes=4->6
invalid=rejected
log=saved
```

输入端使用 GBK 解码，输出端使用 UTF-8 编码，两个转换方向明确分开。两个汉字从 4 字节变成 6 字节，说明改变的是存储方式，不是文字内容。

只把文件扩展名改成 `.utf8` 不会转换任何内容；已经用错误编码解成了替换字符，再对替换后的字符串转码，通常也无法恢复原字节。应保留原始文件，在第一次解码时就选择正确规则。

## 对损坏输入选择失败策略

有些便利方法遇到无效序列会采用替换策略，有些会报告异常。导入配置、签名校验或数据交换时，通常希望尽早知道数据损坏，可显式建立 `CharsetDecoder` 并用 `CodingErrorAction.REPORT`。

示例中的 `0xC3 0x28` 不是合法的 UTF-8 序列，因此输出 `invalid=rejected`。编码方向也有 `CharsetEncoder`，可控制无法映射字符的处理方式；导出到 GBK 等字符集时，输入文字可能根本不在目标范围内。

`StandardCharsets.UTF_8` 等标准常量避免拼错名称；特定区域编码用 `Charset.forName`，需要对发行版提供的字符集有明确前提。不要把一次任意 `read(byte[])` 的结果直接各自解码，多字节序列可能跨越两次读取，Reader 或增量解码器会维护所需状态。

## 用作用域保证资源被关闭

try-with-resources 从 JDK 7 提供，用于实现 `AutoCloseable` 的资源。正常返回或发生异常都会尝试关闭；多个资源按声明的逆序关闭，关闭一个失败仍会继续处理其他资源。若业务代码与关闭同时失败，业务异常通常保留为主异常，关闭异常可通过 `getSuppressed()` 查看。

关闭包装后的 Writer 会刷新并关闭它包装的输出流。若后一个资源初始化失败，前面已成功初始化的资源也会被关闭；这比在末尾手写若干 `close` 更完整。JDK 9 还允许把已有的 final 或有效 final 资源变量放进资源列表。

`flush` 只保证把当前 Java 缓冲内容向下层推送，不等于磁盘已经完成持久化，也不等于远端应用已经处理消息。需要断电恢复或事务保证时，应按存储接口另行设计。

## 打印流的方便与边界

`System.in` 是标准输入字节流，`System.out`、`System.err` 是打印流。`PrintStream` 可以把各种值转换成文本，示例直接把日志写入内存，不修改进程全局输出目标；它的打印方法会记录 I/O 错误状态，因此需要时调用 `checkError` 检查。

`System.setOut` 可以重定向标准输出，但影响整个进程。如果确实使用，应保存原打印流，在 `finally` 中恢复，并单独管理自己的目标流。库代码通常更适合接收 Writer 或日志接口，也不应随意关闭由调用者持有的 `System.out`。

默认字符集变化见 [JEP 400](https://openjdk.org/jeps/400)，关闭及异常处理语义见 [try-with-resources 说明](https://docs.oracle.com/javase/tutorial/essential/exceptions/tryResourceClose.html)。

如果文件内容正确而终端显示异常，应分开检查源码编码、文件编码与终端输出编码。`javac -encoding UTF-8` 解决源码读取问题，不会自动改写已有数据文件，也不会强制所有终端采用 UTF-8。先检查输出文件的实际字节与显式解码结果，再调整终端设置，能避免把显示问题误判为转换程序损坏了文本。
