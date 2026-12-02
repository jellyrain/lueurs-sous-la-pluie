---
title: Java：定位文件并整理目录
image: ./images/files-and-paths-cover.webp
published: 2026-12-02
description: 用 Path 与 Files 创建、复制、移动和列出文件，正确关闭目录流，并理解路径、实际文件和符号链接的区别。
tags: [Java, 标准库]
category: Java
slug: java/files-and-paths
series: Java 标准库与并发
seriesOrder: 5
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E6%96%87%E4%BB%B6%E4%B8%8EIO/
---

整理下载目录时，程序先要定位路径，再判断对象类型、创建子目录、复制和移动文件。路径对象本身并不包含文件内容，也不会因为被创建就自动在磁盘上生成文件。

本文以 JDK 24 为基线，示例最低 JDK 11：`Path`、`Files` 从 JDK 7 提供，`Path.of`、`Files.readString`、`Files.writeString` 从 JDK 11 提供。所有操作都在程序创建的临时目录内完成，结束时逐项删除自己的文件。

## 把路径与实际文件分开

`Path.of("notes", "rain.txt")` 表达一个路径。相对路径相对于 Java 进程的工作目录解析，不一定是源码目录或 IDE 项目根目录。排查“文件找不到”时，可以先打印 `path.toAbsolutePath()` 和 `System.getProperty("user.dir")`。

`resolve` 在目录后拼接子路径，`getFileName` 取末段名称，`getParent` 取父路径。路径只有一段时父路径可能是 `null`。`normalize` 消除 `.`、`..` 等词法片段；`toRealPath` 访问文件系统并解析真实路径，要求路径存在，涉及符号链接时两者含义不能互换。

Windows 的盘符、UNC 路径和 Unix 根目录规则不同，让 `Path` 处理分隔符比手工拼斜线稳妥。Java 字符串里的反斜线还要转义，例如 `"C:\\notes\\rain.txt"`；为了让教程能跨机器运行，下面用临时目录作为起点。

## 完整例子：建立目录并归档一份文本

保存为 `Paths.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/files-and-paths/Paths.java)。

```java
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.stream.Stream;

public class Paths {
	public static void main(String[] args) throws Exception {
		Path root = Files.createTempDirectory("java-paths-");
		Path folder = Files.createDirectories(root.resolve("notes/daily"));
		Path original = folder.resolve("rain.txt");
		Files.writeString(original, "rain\n", StandardCharsets.UTF_8);
		Path copy = Files.copy(original, folder.resolve("copy.txt"));
		Path moved = Files.move(copy, folder.resolve("archive.txt"));
		System.out.println("name=" + moved.getFileName());
		System.out.println("size=" + Files.size(moved));
		System.out.println("file=" + Files.isRegularFile(moved));
		try (Stream<Path> children = Files.list(folder)) {
			children.map(p -> p.getFileName().toString()).sorted().forEach(System.out::println);
		}
		System.out.println("text=" + Files.readString(moved).strip());
		Files.delete(moved);
		Files.delete(original);
		Files.delete(folder);
		Files.delete(folder.getParent());
		Files.delete(root);
		System.out.println("clean=" + Files.notExists(root));
	}
}
```

运行：

```shell
javac -encoding UTF-8 Paths.java
java Paths
```

输出：

```text
name=archive.txt
size=5
file=true
archive.txt
rain.txt
text=rain
clean=true
```

`createDirectories` 连同缺失的父目录一起创建，目录已存在时也可继续；`createDirectory` 只创建一级，父目录必须先存在。示例写入 `rain` 加换行，共 5 个 UTF-8 字节，`Files.size` 统计的是字节数。

复制后原文件仍在，移动后 `copy.txt` 被改为 `archive.txt`。默认情况下，目标已存在通常会使复制、移动失败；确定需要覆盖时才传 `StandardCopyOption.REPLACE_EXISTING`。跨文件系统移动不应假定为原子操作，需要原子性时可尝试 `ATOMIC_MOVE` 并处理不支持的异常。

## 列目录也要管理资源

`Files.list` 只列直接子项，不递归，返回需要关闭的流。示例使用 try-with-resources，并在输出前排序，因为文件系统不承诺列目录的顺序。

需要递归时可用 `Files.walk`，返回的流也需要关闭；更细致地处理访问失败与目录进入、离开事件时，使用 `Files.walkFileTree`。不要把“先用 `exists` 检查，再操作”当作可靠保证，另一进程可能在两步之间删掉文件。直接尝试操作，再处理具体 `IOException` 更能反映实际结果。

`Files.exists` 返回 `false` 可能表示不存在，也可能表示无法判断；`isRegularFile`、`isDirectory`、`isReadable` 等也只是当时的观察，不是未来访问权限的保证。符号链接的跟随方式要按方法参数判断，必要时显式传 `NOFOLLOW_LINKS`。

删除普通文件用 `Files.delete`，路径不存在时会抛异常；`deleteIfExists` 在不存在时返回 `false`。删除目录要求目录为空，所以示例先删除文件，再由内向外删除目录，没有对用户指定的任意目录做递归删除。

## 与 File 接口互通

旧库常接收 `java.io.File`，可以用 `path.toFile()` 转换；反向用 `file.toPath()`。默认文件系统路径通常可以这样互通，其他文件系统提供者的 `Path` 不一定支持 `toFile`。

`new File(parent, child)` 也只表示路径。`getName`、`getParent`、`getAbsolutePath` 分别返回名称、父路径、绝对路径；`createNewFile` 创建空文件，`mkdir` 与 `mkdirs` 创建一级或多级目录，`listFiles` 列子项。`listFiles` 失败时可能返回 `null`，`delete`、`mkdir` 等历史方法多用布尔值表达结果，遇到失败通常不如 `Files` 的异常信息清楚。

`File.length()` 不应当作目录总大小，读取内容仍需 I/O；`canRead`、`canWrite`、`isHidden` 也只是文件属性查询。新代码优先使用 [Files API](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/nio/file/Files.html)，在已有库边界再转换为 `File`。

如果路径来自用户输入，`root.resolve(input).normalize()` 只是词法处理。还需要确认结果位于允许目录内，并考虑符号链接以及检查和使用之间的变化；不能把字符串拼接当成访问范围控制。

## 用异常保留失败的具体含义

目录不存在、目标已存在、权限不足、磁盘空间不足是不同问题。让失败的 `Files` 调用保留具体异常，或在应用边界转换成带上下文的错误，比统一输出“文件操作失败”更容易定位。转换时保留原始原因，路径信息也应只在适合的日志范围显示。

清理临时目录时，如果主操作已经失败，还要考虑清理异常是否会覆盖原异常。本文的顺序代码用于观察成功流程；可复用的文件任务通常在 `finally` 中安排清理，并对清理失败单独记录。若文件是正式产物，就应根据事务语义决定保留还是删除，不能把所有输出都当临时文件处理。

需要发布完整文件时，可以先在同一文件系统写入临时文件，关闭后再移动到目标位置；是否使用原子移动与覆盖策略必须明确。这样读者不会在生成过程中读到半个正式文件，但它仍不等于跨进程业务事务或断电持久化保证。
