---
title: Maven 4 新特性：用候选版检查项目兼容性
image: ./images/maven-4-preview-cover.webp
published: 2026-12-02
description: 在隔离环境试用 Maven 4.0.0-rc-7，了解 Java 17 基线、POM 4.1.0、项目根目录与升级检查顺序。
tags: [Java, Maven, 构建]
category: Maven
slug: maven/maven-4-preview
series: Maven 项目构建
seriesOrder: 6
showLicense: false
sourceLink: https://maven.apache.org/whatsnewinmaven4.html
---

准备让一个项目使用 Maven 4，先不要同时修改所有 POM。先用新 Maven 运行原项目，再逐项引入新版模型能力，才能看清问题来自运行时、插件还是 POM。

截至 **2026-12-02**，Maven 官方稳定版是 **3.10.2**，Maven 4 最新候选版为 **4.0.0-rc-7**。本文明确以该候选版为边界，示例在独立目录运行；RC 的行为可能在后续版本调整。[官方版本记录](https://maven.apache.org/docs/history.html)。

## 先区分三个版本号

| 名称 | 例子 | 决定什么 |
| --- | --- | --- |
| Maven 核心 | 3.10.2、4.0.0-rc-7 | 运行构建的程序 |
| POM modelVersion | 4.0.0、4.1.0 | 项目模型格式与能力 |
| 插件版本 | Compiler Plugin 3.16.0 / 4.x | 具体目标的实现与运行要求 |

Maven 4 运行时需要 **Java 17 或以上**。这不代表每个项目都必须生成 Java 17 class；目标 Java 由编译器 release 和工具链决定。Maven 4 可以读取 POM 4.0.0，新模型能力才要求 POM 4.1.0。[Maven 4 新功能](https://maven.apache.org/whatsnewinmaven4.html)。

## 第一步：保持原 POM，换构建程序

单独下载、解压 4.0.0-rc-7。对[最小项目](/lueurs-sous-la-pluie/examples/maven/garden-app/pom.xml)，先用这个发行版的 `bin/mvn` 或 Windows 的 `bin/mvn.cmd` 执行：

```bash
mvn --version
mvn --batch-mode --no-transfer-progress clean verify
```

第一条输出必须是 4.0.0-rc-7，并确认 Java 版本。这里 `mvn` 指你刚选定的候选版；在脚本里可使用完整路径，避免误用全局稳定版。先查看插件验证提示、模型警告和测试结果，再决定升级哪一层。

不要仅凭“能够读取 POM”就认定所有插件都兼容。插件可能依赖旧 Maven 内部 API，旧扩展也需要单独检查。[Starting with Maven 4](https://maven.apache.org/guides/mini/guide-migration-to-mvn4.html)。

## 第二步：用最小例子认识 POM 4.1.0

以下 POM 用 `root="true"` 显式标记项目根。它需要 Maven 4，不能交给 Maven 3 当作通用格式：

```xml
<project xmlns="http://maven.apache.org/POM/4.1.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.1.0 https://maven.apache.org/xsd/maven-4.1.0.xsd"
         root="true">
  <modelVersion>4.1.0</modelVersion>
  <groupId>example.garden</groupId>
  <artifactId>garden-preview</artifactId>
  <version>1.0.0</version>
  <properties>
    <maven.compiler.release>24</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  </properties>
  <build><plugins><plugin>
    <groupId>org.apache.maven.plugins</groupId>
    <artifactId>maven-compiler-plugin</artifactId><version>3.16.0</version>
  </plugin></plugins></build>
</project>
```

保存 `src/main/java/example/garden/App.java`：

```java
package example.garden;

public class App {
    public static void main(String[] args) {
        System.out.println("Garden opens at 09:00");
    }
}
```

执行：

```bash
mvn clean package
java -cp target/garden-preview-1.0.0.jar example.garden.App
```

成功后输出 `Garden opens at 09:00`。完整文件：[POM](/lueurs-sous-la-pluie/examples/maven/garden-preview/pom.xml)、[App.java](/lueurs-sous-la-pluie/examples/maven/garden-preview/src/main/java/example/garden/App.java)。这里有意只增加模型与根标记，编译插件仍使用兼容该任务的 3.x 版本；不是所有插件都必须随核心一起改成 4.x。

## 还有哪些变化值得按需使用

| 方向 | 改变与使用边界 |
| --- | --- |
| Build / Consumer POM | 构建模型与发布给依赖方的模型分离；检查安装、发布后的 POM，而非只看源文件 |
| 项目根与多项目 | 根目录识别和项目选择改进；不要把聚合、继承、源码目录混成同一关系 |
| 更严格的模型与插件检查 | 重复或无效声明更容易暴露；先修正模型，别仅隐藏警告 |
| 构建恢复与选择 | 查看本版 CLI 的 resume、project selection 行为，恢复前确认所需依赖产物 |
| 新插件 API | 插件和扩展作者可采用新版 API，应用项目仍要逐一核对插件兼容性 |
| 新式处理器声明 | Compiler Plugin 4.x 提供 processor 依赖类型，要求匹配的 Maven 4 版本 |

新功能以该版文档为准。Maven 3.10 也使用 Resolver 2.0，所以不能再简单把“Resolver 2”当成 Maven 4 独有功能。

## 一套可追溯的升级检查

先在稳定版执行 clean verify 留下结果，然后在候选版用相同 JDK、相同输入运行同一项目；接着检查测试数、JAR 内容、有效 POM 与插件警告。项目确实需要 4.1.0 能力时再修改模型，发布制品前还要检查依赖方能否正确消费其 POM。

如果想用 Wrapper 试用候选版，给试验分支生成指定版本的 Wrapper，确认 distributionUrl 与 `--version`，不要在团队尚未验证时只改一个全局 PATH。对于已经依赖新版模型的项目，回退 Maven 程序本身还不够，模型配置也需要一并恢复。
