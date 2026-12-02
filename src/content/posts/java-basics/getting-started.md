---
title: Java：编译并运行第一份程序
image: ./images/getting-started-cover.webp
published: 2026-12-02
description: 安装和检查 JDK，区分源码、字节码与运行时，用命令行编译第一份 Java 程序并排查入口和版本错误。
tags: [Java, Java SE]
category: Java
slug: java/getting-started
series: Java 语言基础
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E7%AE%80%E4%BB%8B/
---

第一次写 Java 程序，常见的卡点并不是语法，而是编辑器能保存文件，终端却找不到编译器；或者编译成功，运行时又说找不到主类。先把一份只依赖标准库的小程序跑通，后面使用 IDE 和构建工具时才知道它们替你完成了什么。

本文以 **JDK 24 正式功能**为环境基线，不启用预览。示例语言和 API 最低可在 Java 8 使用；单文件直接运行的命令需要 Java 11。后续文章会分别标出额外的最低版本。

## 准备开发工具，而不只是运行程序

Java SE 定义语言、虚拟机和标准类库。JDK 是开发工具包，提供 `javac`、`java`、`javadoc` 等工具，以及运行程序所需的实现。JVM 负责执行字节码；“运行时环境”还包括标准类库等部分，不能把 JVM 与完整运行环境等同。

开发本系列程序请安装适合操作系统和处理器架构的 **JDK 24**，例如 OpenJDK 的发行版。解压发行版与安装器的目录组织不同，检查安装目录中是否有 `bin/java` 和 `bin/javac`。现代发行版不一定附带一个单独名为 `jre` 的子目录，也不必另外寻找独立 JRE 安装包。

将 JDK 的 `bin` 加入 `PATH`，重新打开终端后执行：

```shell
java --version
javac --version
```

两条输出都应显示 24 系列。补丁号和发行商名称会随发行版不同，例如编译器行可能是：

```text
javac 24.0.2
```

如果只找到 `java`，通常是 `PATH` 指向了另一个运行环境。Windows PowerShell 可用 `Get-Command java,javac` 检查实际路径；Linux/macOS 可用 `command -v java javac`。`JAVA_HOME` 通常指向 JDK 根目录而非 `bin`，但命令行查找可执行文件主要取决于 `PATH`，只设置 `JAVA_HOME` 不会自动修复所有终端。

## 写一份有明确入口的程序

创建一个空目录，把下面代码保存为 UTF-8 文件 `HelloGarden.java`。注意扩展名是 `.java`，不要被编辑器保存成 `.java.txt`。

```java
public class HelloGarden {
    public static void main(String[] args) {
        // A complete program using only the standard library.
        int visitors = 2;
        System.out.println("Hello, garden!");
        System.out.println("visitors=" + visitors);
    }
}
```

文件名与 `public class HelloGarden` 一致，大小写也一致。`main` 是这里采用的标准入口：`public` 使启动器能够调用它，`static` 表示调用时不需要先创建对象，`void` 表示没有返回值，`String[] args` 接收命令行参数。

代码中的花括号形成类和方法的范围，分号结束输出语句。第一行 `//` 后面是注释；字符串用双引号包围。暂时把入口签名保持原样，等学习类、方法和数组后再逐项拆开理解。

## 分两步观察编译与执行

在文件所在目录打开终端：

```shell
javac -encoding UTF-8 HelloGarden.java
java -cp . HelloGarden
```

编译成功通常没有输出，目录中会增加 `HelloGarden.class`。第二条命令的结果为：

```text
Hello, garden!
visitors=2
```

`javac` 将源码检查并编译成字节码；`java` 启动运行时，找到类并调用入口。`-cp .` 把当前目录放进类路径。运行主类时写 `HelloGarden`，不要加 `.class`，也不要把源码文件路径当成类名。

也可以直接运行源码：

```shell
java HelloGarden.java
```

Java 11 起支持这种源码文件模式。启动器完成必要的编译再执行，适合独立小程序；它与显式生成 `.class` 文件的工作流不同，学习时先把两步方式弄清楚更容易排错。

## 字节码跨平台有哪些前提

同一份符合目标版本的字节码，通常能交给不同系统上相应的 JVM 执行，因此无需为每种处理器重新编译 Java 源码。但 JVM 的实现本身依赖平台，程序使用的本地库、文件路径、字体或外部命令也可能依赖操作系统。“一次编译，到处运行”需要运行时版本和外部条件都满足。

默认使用 JDK 24 编译的类不保证能在 Java 8 上运行。如果明确面向 Java 8，可用：

```shell
javac --release 8 -encoding UTF-8 HelloGarden.java
```

`--release` 同时约束语言、字节码和标准 API 的目标版本，仍需测试实际部署环境。Java 的类型检查、异常机制和自动内存管理可以减少一部分错误，并不保证程序没有逻辑漏洞。Java 也包含基本类型，不必用“所有值都是对象”来理解它。

## 让每次运行对应当前保存的代码

修改源文件后，显式编译工作流必须再次执行 `javac`，否则运行的可能仍是上一版 `.class`。先确认编辑器已经保存，再检查当前终端是否位于正确目录。文件夹里留有同名程序时，类路径顺序也会影响实际加载哪一个类。初学时每个例子放进独立目录，能减少这类干扰；编译成功只说明类型和语法通过检查，输出是否符合问题要求仍需实际验证。

## 根据错误发生的阶段排查

| 现象 | 优先检查 |
| --- | --- |
| 找不到 `javac` | 是否安装 JDK，当前 `PATH` 指向哪里 |
| `class ... is public, should be declared ...` | 公共类名与文件名是否完全相同 |
| `Could not find or load main class` | 当前目录、类名和类路径是否正确 |
| 找不到 `main` 方法 | 是否使用上述入口签名，是否运行了正确的类 |
| `UnsupportedClassVersionError` | 运行时是否比编译目标版本旧 |

Java 平台还包含不同用途的技术体系：Java SE 是本系列基础；企业应用规范如今通常称 Jakarta EE；Java ME 面向受限设备，Android 另有自身的运行时与 API。先掌握 SE 的编译、类型和对象模型，之后再根据应用需要选择框架。

启动器和编译选项可查 [JDK 24 的 java 文档](https://docs.oracle.com/en/java/javase/24/docs/specs/man/java.html)与 [javac 文档](https://docs.oracle.com/en/java/javase/24/docs/specs/man/javac.html)。
