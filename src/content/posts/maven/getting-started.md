---
title: Maven：安装并构建第一个 Java 项目
image: ./images/getting-started-cover.webp
published: 2026-12-02
description: 使用 Maven 3.10.2 与 JDK 24，从目录结构和完整 POM 开始，编译、打包并运行一个 Java 程序。
tags: [Java, Maven, 构建]
category: Maven
slug: maven/getting-started
series: Maven 项目构建
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/Maven/简介/
---

给别人一个 Java 源文件，对方还需要知道编译命令、依赖和打包方式。Maven 将这些约定写入 `pom.xml`，让命令行、IDE 与持续集成使用同一套构建过程。

本文使用 **Maven 3.10.2、JDK 24**。截至 2026-12-02，3.10.2 是官方稳定版，Maven 4.0.0-rc-7 是候选版。Maven 3.10.2 自身最低需要 Java 8；本例编译 Java 24，因此实际选用 JDK 24。[下载页](https://maven.apache.org/download.cgi)、[版本记录](https://maven.apache.org/docs/history.html)。

## 先确认两种工具

从 JDK 提供方安装 JDK 24，从 Apache 下载 Maven 的 **binary zip / tar.gz** 并解压。`JAVA_HOME` 指向 JDK 根目录，`PATH` 加入 JDK 与 Maven 的 `bin`。可以使用带空格的目录，命令中正确引用即可。

PowerShell 当前会话示例，路径按实际安装位置修改：

```powershell
$env:JAVA_HOME = "C:\Tools\jdk-24"
$env:Path = "$env:JAVA_HOME\bin;C:\Tools\apache-maven-3.10.2\bin;$env:Path"
java --version
javac --version
mvn --version
```

在 Bash 中对应为：

```bash
export JAVA_HOME="$HOME/tools/jdk-24"
export PATH="$JAVA_HOME/bin:$HOME/tools/apache-maven-3.10.2/bin:$PATH"
mvn --version
```

检查 Maven 输出里的 **Maven 版本、Java 版本与 Java home**。终端里的 `java` 与 IDE 中运行 Maven 的 JDK 可能不同；IDE 中应分别确认 Maven 发行版或 Wrapper、运行 JDK、用户 settings 文件，界面名称以所用 IDE 为准。[安装说明](https://maven.apache.org/install.html)。

## 创建一个按约定组织的项目

创建以下三个目录层次，包目录必须与 Java 的 `package` 一致：

```text
garden-app/
├── pom.xml
└── src/main/java/example/garden/App.java
```

Maven 通常使用 `src/main/java` 放业务代码、`src/main/resources` 放资源、`src/test/java` 放测试、`src/test/resources` 放测试资源，生成物在 `target`。这些目录可以配置，但先遵循约定能减少配置。

`pom.xml` 完整内容：

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <groupId>example.garden</groupId>
  <artifactId>garden-app</artifactId>
  <version>1.0.0</version>
  <properties>
    <maven.compiler.release>24</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  </properties>
  <build>
    <plugins>
      <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-compiler-plugin</artifactId>
        <version>3.16.0</version>
      </plugin>
      <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-surefire-plugin</artifactId>
        <version>3.6.1</version>
      </plugin>
      <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-jar-plugin</artifactId>
        <version>3.4.2</version>
      </plugin>
    </plugins>
  </build>

</project>
```

POM 是项目对象模型。`groupId`、`artifactId`、`version` 标识项目；groupId 常采用组织域名倒序，但这属于命名惯例。这里的模型版本 `4.0.0` 是 **POM 格式版本**，与 Maven 程序版本 3.10.2 不矛盾。

`maven.compiler.release` 约束语言、class 目标版本及该平台公开 API；不是单纯改变文件头。插件版本独立于 Maven 核心版本，因此显式固定。[Compiler Plugin](https://maven.apache.org/plugins/maven-compiler-plugin/usage.html)。

`App.java`：

```java
package example.garden;

public class App {
    public static void main(String[] args) {
        System.out.println("Garden opens at 09:00");
    }
}
```

## 打包并运行

在 `pom.xml` 所在目录执行：

```bash
mvn --batch-mode --no-transfer-progress clean package
java -cp target/garden-app-1.0.0.jar example.garden.App
```

构建成功时 Maven 最后显示 `BUILD SUCCESS`，应用输出：

```text
Garden opens at 09:00
```

第一次构建会下载插件和依赖，需要可访问仓库。`package` 会走到打包阶段；`clean` 是另一条生命周期中的清理阶段。普通 JAR 不会自动包含所有第三方依赖，本例没有运行时依赖，所以可以直接用 `-cp` 运行。

## 分清构建、安装与部署

| 操作 | 结果 |
| --- | --- |
| `mvn compile` | 编译至 `target/classes` |
| `mvn test` | 编译并运行测试 |
| `mvn package` | 在 `target` 生成项目制品 |
| `mvn install` | 再把制品及 POM 安装进本地仓库 |
| `mvn deploy` | 再发布至配置好的远程制品仓库 |

这里的 deploy 指发布制品，不能直接理解为启动线上服务。Maven 也不会替你决定怎样拆业务模块；模块关系仍由项目声明。

## 遇到错误时先看哪一层

`mvn` 找不到：检查 Maven `bin` 是否进入当前进程的 PATH。`release version 24 not supported`：检查 `mvn --version` 实际使用的 JDK。提示没有 POM：切回项目根目录或用 `mvn -f path/to/pom.xml package`。下载失败：检查仓库、代理与证书，区分网络失败和依赖坐标错误。

完整文件：[pom.xml](/lueurs-sous-la-pluie/examples/maven/garden-app/pom.xml)、[App.java](/lueurs-sous-la-pluie/examples/maven/garden-app/src/main/java/example/garden/App.java)。
