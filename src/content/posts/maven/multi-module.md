---
title: Maven：用继承与聚合构建多模块项目
image: ./images/multi-module-cover.webp
published: 2026-12-02
description: 用一个核心库和命令行程序区分 parent、modules、dependencyManagement 与反应堆构建顺序。
tags: [Java, Maven, 构建]
category: Maven
slug: maven/multi-module
series: Maven 项目构建
seriesOrder: 4
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/Maven/继承/
---

一个项目同时包含核心算法库和命令行入口，复制两份插件配置容易发生偏差。可以用父 POM 共享配置，再由聚合项目一次构建两个模块。

本文使用 Maven 3.10.2、JDK 24。继承和聚合是两个机制：前者决定配置从哪里来，后者决定这次构建包含哪些项目；一个 POM 可以同时承担两种角色。

## 建立三个 POM

```text
garden-multi/
├── pom.xml
├── garden-core/
│   ├── pom.xml
│   └── src/main/java/example/garden/Ticket.java
└── garden-cli/
    ├── pom.xml
    └── src/main/java/example/garden/App.java
```

根 POM 完整内容：

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <groupId>example.garden</groupId>
  <artifactId>garden-parent</artifactId>
  <version>1.0.0</version>
  <packaging>pom</packaging>
  <modules><module>garden-core</module><module>garden-cli</module></modules>
  <properties>
    <maven.compiler.release>24</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  </properties>
  <dependencyManagement><dependencies><dependency>
    <groupId>example.garden</groupId><artifactId>garden-core</artifactId>
    <version>${project.version}</version>
  </dependency></dependencies></dependencyManagement>
  <build><pluginManagement><plugins>
    <plugin><groupId>org.apache.maven.plugins</groupId>
      <artifactId>maven-compiler-plugin</artifactId><version>3.16.0</version></plugin>
    <plugin><groupId>org.apache.maven.plugins</groupId>
      <artifactId>maven-jar-plugin</artifactId><version>3.4.2</version></plugin>
  </plugins></pluginManagement></build>
</project>
```

`packaging=pom` 表示这是 POM 制品，通常没有编译主代码或生成普通 JAR 的绑定；它仍是可以安装、发布的制品，不能简单理解为“不打包任何东西”。modules 路径相对于当前聚合 POM。

`garden-core/pom.xml`：

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <parent>
    <groupId>example.garden</groupId><artifactId>garden-parent</artifactId>
    <version>1.0.0</version><relativePath>../pom.xml</relativePath>
  </parent>
  <artifactId>garden-core</artifactId>

</project>
```

`garden-cli/pom.xml`：

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0">
  <modelVersion>4.0.0</modelVersion>
  <parent>
    <groupId>example.garden</groupId><artifactId>garden-parent</artifactId>
    <version>1.0.0</version><relativePath>../pom.xml</relativePath>
  </parent>
  <artifactId>garden-cli</artifactId>
  <dependencies><dependency>
    <groupId>example.garden</groupId><artifactId>garden-core</artifactId>
  </dependency></dependencies>
</project>
```

parent 的相对路径帮助 Maven 先在本地源树寻找父 POM；需要只从仓库寻找父 POM 时，可以显式写 `<relativePath/>`。子模块继承 groupId 和 version，不代表 artifactId 也相同。

## 两个模块各完成一件事

`garden-core` 中的 Ticket：

```java
package example.garden;

public class Ticket {
    public static int total(int count) {
        if (count < 0) throw new IllegalArgumentException("negative count");
        return Math.multiplyExact(count, 20);
    }
}
```

`garden-cli` 中的 App：

```java
package example.garden;
public class App {
    public static void main(String[] args) {
        System.out.println(Ticket.total(3));
    }
}
```

核心模块的声明只放在 dependencyManagement，不会自动让所有模块依赖它；cli 的 dependencies 才真正增加依赖。pluginManagement 同样主要负责统一配置：Compiler 和 JAR 已有 jar 项目的默认生命周期绑定，因此这些配置可被使用；不在生命周期中的任意插件不会因此自动运行。

## 从根目录构建反应堆

```bash
mvn --batch-mode --no-transfer-progress clean verify
```

Maven 将选择 parent、core、cli 的依赖顺序。modules 的列表顺序不是强制编译顺序，真实模块依赖会参与排序；只在 dependencyManagement 中列一个条目也不会形成实际依赖边。

Linux/macOS 运行：

```bash
java -cp "garden-cli/target/garden-cli-1.0.0.jar:garden-core/target/garden-core-1.0.0.jar" example.garden.App
```

Windows 将两个 JAR 之间的 `:` 换成 `;`。输出：

```text
60
```

只有 cli 的 JAR 不够，因为普通 JAR 不会自动把 core 合并进去。

## 只构建一个模块及它需要的项目

```bash
mvn -pl garden-cli -am verify
```

`-pl` 选择项目，`-am` 同时构建它在本次反应堆中的依赖。反向检查受影响模块可用 `-amd`。这些选项要在能识别整棵项目树的位置执行。

如果直接进入 cli 单独构建，未必能取得旁边 core 的最新源码；这时需要已有仓库制品，或者回根目录用反应堆构建。不要用“先随便安装一遍所有模块”代替明确的模块关系。

## 验证继承结果

```bash
mvn -pl garden-cli help:effective-pom
```

查看合并后的 compiler release、插件版本和 core 的依赖版本。有共同父 POM 不代表必须在一个聚合构建中；也可以由一个聚合项目纳入继承自不同父项目的模块。[POM 继承与聚合](https://maven.apache.org/pom.html)、[多模块构建指南](https://maven.apache.org/guides/mini/guide-multiple-modules.html)。

全部文件：[根 POM](/lueurs-sous-la-pluie/examples/maven/garden-multi/pom.xml)、[core POM](/lueurs-sous-la-pluie/examples/maven/garden-multi/garden-core/pom.xml)、[cli POM](/lueurs-sous-la-pluie/examples/maven/garden-multi/garden-cli/pom.xml)。
