---
title: Java 18 新特性
image: ./images/java-18-cover.webp
published: 2026-12-02
description: 验证默认 UTF-8 对文本读取的影响，用 jwebserver 预览文件，并认识 snippet 与资源释放的升级要求。
tags: [Java, Java 18, UTF-8]
category: Java
slug: java/java-18
series: Java 版本新特性
seriesOrder: 11
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-18.html
---

同一个文本程序在两台电脑上读出不同内容，经常不是文件变了，而是某个读写接口使用了不同的默认字符集。Java 18 把默认字符集统一为 UTF-8，减少了这种环境差异；升级现有程序时，却也会暴露过去隐含依赖本机编码的地方。

本篇用一个临时文本文件观察默认字符集的作用。程序不依赖终端编码来创建中文内容，源码使用 Unicode 转义，便于把文件编码和控制台呈现区分开来。

## 完整示例：写 UTF-8，再通过默认字符集读取

保存为 `Utf8Notebook.java`：

```java
import java.io.BufferedReader;
import java.io.FileReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

public class Utf8Notebook {
    public static void main(String[] args) throws Exception {
        var note = Files.createTempFile("utf8-note-", ".txt");
        try {
            Files.writeString(note, "\u96e8\u540e\u5496\u5561",
                    StandardCharsets.UTF_8);
            System.out.println(Charset.defaultCharset().name());
            try (var reader = new BufferedReader(new FileReader(note.toFile()))) {
                System.out.println(reader.readLine());
            }
        } finally {
            Files.deleteIfExists(note);
        }
    }
}
```

使用默认配置的 JDK 18 或更高版本运行：

```bash
javac -encoding UTF-8 --release 18 Utf8Notebook.java
java Utf8Notebook
```

输出：

```text
UTF-8
雨后咖啡
```

`Files.writeString` 明确写入 UTF-8；旧式 `FileReader(File)` 没传字符集，会使用默认字符集。从 Java 18 起默认配置下两者一致，因此读回原文。若控制台字体或输出编码不匹配，第二行的显示仍可能有问题，这不能说明文件字节一定错误。

## 默认统一后仍要写清协议

UTF-8 默认值并不意味着所有 Java 输入输出都被强制为 UTF-8。控制台流有自己的编码行为，外部文件也可能是 GBK、Shift_JIS 或其他格式。解析已知编码的文件，应选择带 Charset 的构造器或 `Files.newBufferedReader(path, charset)`，而非赌环境默认值。

`Files.readString`、`writeString` 无 Charset 重载本来就规定使用 UTF-8；它们不是到 Java 18 才突然变成 UTF-8。受升级影响的是那些规范上采用默认字符集的接口，包括部分流构造器与 `String.getBytes()`。检查时要逐个看方法契约。

对历史文件，可以选取包含中文、特殊符号和换行的样本，确认实际字节编码；先以旧编码读入，再明确写成 UTF-8。不要对乱码结果再编码来“修复”，那常常把第一次错误永久保存。过渡时可以评估 `-Dfile.encoding=COMPAT` 的兼容模式，但应把外部格式最终写入接口约定。

源码编译也涉及编码。命令始终写 `javac -encoding UTF-8`，让构建意图明确；`--release 18` 只选择目标语法与 API，不会更改正在运行的 JVM、操作系统或者终端。

## 用 jwebserver 预览静态目录

Java 18 带来简单 Web 服务器工具。在希望公开的文件目录下运行：

```bash
jwebserver -b 127.0.0.1 -p 8000 -d .
```

浏览器打开 `http://127.0.0.1:8000/` 即可查看静态内容，用 Ctrl+C 停止。它适合本地试验和演示，不提供完整生产 Web 服务的认证、动态业务和运维能力。选好目录再启动，避免把不打算展示的本地文件一并置于服务根目录。

## 文档、网络与反射

Javadoc 的 `@snippet` 标签在本版正式提供，可把示例与 API 文档组织得更紧密，并支持片段区域与展示标记。引用外部片段时，要让文档构建能找到对应文件；示例能渲染不代表已经执行验证，应继续编译关键代码。

Internet-Address Resolution SPI 为自定义地址解析提供标准扩展点。核心反射则使用 Method Handles 重新实现，这主要是底层结构变化，不意味着应用应该依赖新的私有字段或绕开模块边界。

## 区分字节损坏和终端显示问题

看到乱码时，先确认文件字节，再确认读取时的 Charset，最后确认输出设备如何解码。把这三个步骤拆开，可以避免为了修复显示问题去覆盖本来正确的文件。必要时比较 Unicode 码点，或把内容明确写入 UTF-8 文件交给已知编辑器查看。

BOM 也需要按文件格式处理。UTF-8 文本是否允许带 BOM，取决于消费者；不能默认每个读取 API 都会自动移除它。若第一列字段名称前多出不可见字符，应检查真实字节和格式约定，而不是任意 trim 后就认为问题消失。

对于无法按目标编码解释的字节，解码器可能报告错误，也可能按具体 API 的策略替换字符。转换程序应明确是拒绝损坏输入、记录错误位置，还是允许替换；一旦保存了替换后的文本，原字节信息可能已经丢失。

测试旧系统时，可以保留一组只读样本，包含历史编码、UTF-8、带与不带 BOM、不同换行和损坏序列。先记录预期读法，再升级 JDK。不要只用英文样本验证，因为 ASCII 字符在许多编码里相同，恰好会掩盖真正的差异。

统一默认值的收益是让新程序更一致；已有外部协议仍需显式约定。把这些约定写到文件导入导出接口上，比在所有代码里搜索乱码后逐个打补丁更可靠。

## 预览范围与升级检查

Java 18 的模式 switch 仍为预览，FFM 和 Vector 仍为孵化，主例不需要它们。不要把 Java 21 的最终模式或 Java 22 的正式外部内存 API 当成 Java 18 正式能力。

finalization 在本版弃用待删除。资源释放应使用 `AutoCloseable` 与 try-with-resources；垃圾回收不保证及时执行 `finalize()`。截至 Java 24，`Object.finalize()` 仍存在且标为待删除，不能写成 Java 18 已移除。升级检查应覆盖编码、资源关闭、反射依赖和工具链，并用真实旧文件验证输入输出。

参阅 [Java 18 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-18.html)、[JEP 400：UTF-8 默认字符集](https://openjdk.org/jeps/400) 与 [JDK 18 jwebserver 命令](https://docs.oracle.com/en/java/javase/18/docs/specs/man/jwebserver.html)。源码：[Utf8Notebook.java](/lueurs-sous-la-pluie/examples/java/features/java-18/Utf8Notebook.java)。
