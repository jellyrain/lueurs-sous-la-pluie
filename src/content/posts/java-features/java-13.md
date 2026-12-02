---
title: Java 13 新特性
image: ./images/java-13-cover.webp
published: 2026-12-02
description: 用新的 Path 重载打开 ZIP 文件系统，理解动态 CDS 归档，以及文本块和 switch 的预览边界。
tags: [Java, Java 13, CDS, NIO]
category: Java
slug: java/java-13
series: Java 版本新特性
seriesOrder: 6
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-13.html
---

读取压缩包中的配置，不一定要先解压整份文件。Java 的文件系统提供者可以把 ZIP 暴露成路径树，应用继续使用 `Files` 读取里面的内容。Java 13 新增 `FileSystems.newFileSystem(Path)` 等便利重载，让“打开一个已有归档”少了不必要的参数。

本篇用正式 API 演示这个流程，再说明同版动态 CDS 的启动优化。文本块与 switch 在 Java 13 仍处于预览阶段，不能把后来稳定的写法倒填成这一版已经正式支持的语法。

## 完整示例：直接读取 ZIP 内部文件

保存为 `ZipNotebook.java`：

```java
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class ZipNotebook {
    public static void main(String[] args) throws Exception {
        Path archive = Files.createTempFile("notebook-", ".zip");
        try {
            try (var output = new ZipOutputStream(Files.newOutputStream(archive))) {
                output.putNextEntry(new ZipEntry("notes/today.txt"));
                output.write("inside a zip".getBytes(StandardCharsets.UTF_8));
                output.closeEntry();
            }
            try (var zip = FileSystems.newFileSystem(archive)) {
                Path note = zip.getPath("/notes/today.txt");
                System.out.println(Files.readString(note, StandardCharsets.UTF_8));
            }
        } finally {
            Files.deleteIfExists(archive);
        }
    }
}
```

在完整 JDK 13 或更高版本中编译运行：

```bash
javac -encoding UTF-8 --release 13 ZipNotebook.java
java ZipNotebook
```

输出：

```text
inside a zip
```

程序创建临时归档、写入一个条目、关闭输出流，再通过 ZIP 文件系统读取。两层 try-with-resources 各自管理自己的资源，最外层 `finally` 删除临时文件。源码可下载为 [ZipNotebook.java](/lueurs-sous-la-pluie/examples/java/features/java-13/ZipNotebook.java)。

## 路径属于哪个文件系统

`archive` 是宿主文件系统中的 ZIP 文件，`note` 则属于刚打开的 ZIP 文件系统。不要用宿主的 `Path.of("notes/today.txt")` 去猜 ZIP 内部路径。归档关闭后，相关路径也不能再当成打开的文件访问。

这个例子依赖 JDK 的 ZIP 文件系统提供者 `jdk.zipfs`。如果用 `jlink` 裁剪运行时，需要确保包含该模块，否则“开发机能运行”不能保证裁剪后的镜像仍有提供者。对于已有 ZIP，便利重载足够；创建新文件系统或指定编码等选项时，应选择带环境参数的重载。

ZIP 文件系统并不意味着任何归档都安全或适合一次遍历。处理外部输入仍应限制条目数量、解压规模与允许路径；若最终写到宿主目录，需要检查规范化后的路径边界。文件系统抽象统一了访问接口，并不会替业务定义输入限制。

## 动态 CDS：把一次运行变成归档

Class Data Sharing 共享的是类相关的运行时数据，目标是改善启动时间和内存占用。Java 13 的动态 CDS 归档让应用可以在退出时记录运行中加载的类，避免先人工维护完整类列表。

使用 JDK 13 对本例做一次试验，可在当前示例目录执行：

```bash
java -XX:ArchiveClassesAtExit=notebook.jsa ZipNotebook
java -XX:SharedArchiveFile=notebook.jsa -Xlog:cds=info ZipNotebook
```

第一条运行会在正常退出时尝试生成动态归档；第二条指定归档并输出 CDS 诊断。日志内容取决于发行版和类加载情况，不将其中地址、耗时写成固定结果。这里的 JVM 选项描述 Java 13 的能力，`javac --release 13` 本身不会把正在使用的 JVM 变成 JDK 13。

归档和 JDK 构建、类路径等环境有关，不能把开发机生成的 `.jsa` 当成跨环境通用二进制。应在实际部署镜像中生成并测量，依赖或 JDK 更新后重新验证。程序很短时，测到的时间也可能主要是系统调度与缓存差异。

## 判断归档优化是否值得保留

评估 CDS 时，先选真实的启动路径，而不是只运行一个没有依赖的小类。应用可能在首次请求才延迟加载框架和驱动，如果录制过程只启动后立即退出，归档未必覆盖真正影响冷启动的工作。应在可重复的代表性路径下录制，同时保留不使用归档的对照运行。

比较时固定 JDK 构建、类路径、堆设置与容器资源，重复运行并观察波动。文件缓存、磁盘速度、杀毒扫描和其他进程都可能影响短程序启动。只记录一次最快值，会把噪声当成优化收益；至少需要能说明测量条件与差异范围。

归档是部署产物，应与代码和运行时一起管理。更新依赖后继续拿旧归档启动，可能失效或退回普通加载；查看日志确认实际命中，比仅检查文件存在更可靠。不要把生成的归档放进源码仓库后假定所有机器通用。

ZIP 示例的资源边界也值得沿用到其他文件系统：谁创建文件系统，谁负责关闭；返回给外部的若是内部 Path，还要说明有效期。若希望调用者长期使用内容，可以在作用域内读出字符串或复制到由调用者管理的对象，而不是返回一个已经关闭的访问入口。

便利重载减少的是调用噪声，资源、生命周期和提供者依赖仍要写清楚。这也是应用使用新 API 后仍需要部署验证的原因。

## 本版其他变化及状态

| 项目 | Java 13 状态 | 应如何理解 |
| --- | --- | --- |
| 文本块 | 首次预览 | 多行字符串语法试验，Java 15 才正式 |
| switch 表达式 | 第二次预览 | 引入 `yield`，Java 14 才正式 |
| Socket API 实现重写 | 正式 | 保持既有 API，同时更新底层实现 |
| ZGC 归还未使用内存 | 正式交付的改进，ZGC 本身仍实验 | 不能把这一条写成 ZGC 已正式 |
| 动态 CDS | 正式 | 用实际运行生成应用类归档 |

Java 12 曾使用的 switch 预览返回值写法不能直接作为现代教程。旧预览 class 也不保证可由新 JVM 继续运行；需要保留旧试验时，使用对应的 JDK 编译器和运行时，并同时开启预览。

升级时应检查依赖是否识别新的 class 文件版本、是否用了内部 Socket 实现或 JDK 私有反射。对网络服务，连接超时、取消和异常路径仍应做实际回归；底层实现更新不改变应用必须关闭资源和处理失败的责任。

参阅 [Java 13 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-13.html)、[Java 13 FileSystems API](https://docs.oracle.com/en/java/javase/13/docs/api/java.base/java/nio/file/FileSystems.html) 与 [Java 13 java 命令](https://docs.oracle.com/en/java/javase/13/docs/specs/man/java.html)。
