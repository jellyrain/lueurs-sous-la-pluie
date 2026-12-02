---
title: Maven：固定构建工具与 Java 编译版本
image: ./images/toolchains-and-wrapper-cover.webp
published: 2026-12-02
description: 区分运行 Maven 的 JDK、编译工具链和目标平台，用 Wrapper、release 与 Toolchains 固定团队构建环境。
tags: [Java, Maven, 构建]
category: Maven
slug: maven/toolchains-and-wrapper
series: Maven 项目构建
seriesOrder: 5
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/Maven/配置/
---

同一份 POM 在两台机器上得到不同结果，可能不是源码变了，而是 Maven、JDK 或插件版本不同。要让构建可复现，先把三个版本问题分开：谁运行 Maven、谁编译代码、代码准备在哪个平台运行。

本文使用 Maven 3.10.2 与 JDK 24，采用官方 Wrapper 和 Toolchains。以下配置不会自动替人安装 JDK；需要的 JDK 仍须在开发机或 CI 中准备。

## 用 Wrapper 固定 Maven

在已有 POM 的项目根目录执行：

```bash
mvn wrapper:wrapper -Dmaven=3.10.2
```

它生成 `mvnw`、`mvnw.cmd` 和 `.mvn/wrapper/maven-wrapper.properties` 等文件，具体附带文件取决于 Wrapper 分发类型。将生成的项目文件纳入版本控制，随后 Linux/macOS 使用：

```bash
./mvnw --version
./mvnw clean verify
```

PowerShell 使用：

```powershell
.\mvnw.cmd --version
.\mvnw.cmd clean verify
```

properties 中的 distributionUrl 指向 Maven 3.10.2。首次运行需要下载，之后使用已缓存的发行包。Wrapper 固定 Maven，不会固定 JDK，也不会替代 POM 中的插件版本。[官方 Wrapper 文档](https://maven.apache.org/tools/wrapper/)。

## release 决定目标平台

对于前文的[最小项目 POM](/lueurs-sous-la-pluie/examples/maven/garden-app/pom.xml)，默认编译 Java 24。想生成能在 Java 17 上运行的普通 class，可执行：

```bash
mvn -Dmaven.compiler.release=17 clean package
```

`--release 17` 同时约束语法、字节码版本和 Java 17 的公开平台 API。例如 `List.getFirst()` 属于较新版本，不能只让它生成旧 class 文件而指望 Java 17 提供该方法。

release 也不会检查所有第三方库是否兼容目标 JVM，依赖自身的 class 版本和运行环境仍需验证。不能用编译器参数把一个较老 JDK 变成能编译未来 Java 的编译器。[Compiler release 说明](https://maven.apache.org/plugins/maven-compiler-plugin/examples/set-compiler-release.html)。

## Toolchains 选择真正使用的 JDK

希望 Maven 使用某个 JDK 启动，而编译与测试使用另一个已安装 JDK 时，用 Toolchains，而不是在各插件里重复写可执行文件路径。

把以下配置放入用户的 `~/.m2/toolchains.xml`，将示例 jdkHome 改成实际路径：

```xml
<toolchains xmlns="http://maven.apache.org/TOOLCHAINS/1.1.0"
            xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
            xsi:schemaLocation="http://maven.apache.org/TOOLCHAINS/1.1.0 https://maven.apache.org/xsd/toolchains-1.1.0.xsd">
  <toolchain>
    <type>jdk</type>
    <provides><version>24</version></provides>
    <configuration><jdkHome>C:/Tools/jdk-24</jdkHome></configuration>
  </toolchain>
</toolchains>
```

在项目 `build/plugins` 中加入：

```xml
<plugin>
  <groupId>org.apache.maven.plugins</groupId>
  <artifactId>maven-toolchains-plugin</artifactId>
  <version>3.2.0</version>
  <executions><execution><goals><goal>toolchain</goal></goals></execution></executions>
  <configuration><toolchains><jdk><version>24</version></jdk></toolchains></configuration>
</plugin>
```

随后 `mvn verify` 会先选择匹配的 JDK，支持 Toolchains 的编译、测试和 Javadoc 插件可共用它。没有匹配项应失败，而不是悄悄假定 PATH 中的 Java 就正确。[Toolchains 指南](https://maven.apache.org/guides/mini/guide-using-toolchains.html)。

Toolchains Plugin 3.2.0 还提供自动发现和选择机制，可先执行：

```bash
mvn org.apache.maven.plugins:maven-toolchains-plugin:3.2.0:display-discovered-jdk-toolchains
```

本地记录有误时，自动发现也不会神奇补全所有非标准安装路径；显式 toolchains.xml 更容易检查。

## 配置文件各放在哪里

| 文件 | 适合保存的内容 |
| --- | --- |
| `pom.xml` | 依赖、插件版本、release、编码、项目行为 |
| `.mvn/wrapper/maven-wrapper.properties` | Maven 分发版本 |
| `.mvn/maven.config` | 项目约定的 Maven 命令行参数 |
| `.mvn/jvm.config` | 运行 Maven JVM 的参数，例如堆大小 |
| 用户 `settings.xml` | 仓库镜像、代理、服务器认证 |
| 用户 `toolchains.xml` | 本机 JDK 位置与工具链描述 |

Maven 3.9+ 的 maven.config 多个参数应分别成行，不把一串空格分隔参数照搬进去。例如一行 `--no-transfer-progress`、下一行 `--batch-mode`。Maven JVM 的内存参数不等于 Surefire 分叉测试 JVM 的参数。[配置指南](https://maven.apache.org/configure.html)。

## 用 profile 表达可选构建配置

同一项目还需要检查 Java 17 兼容性时，可以在 POM 顶层添加一个显式启用的 profile：

```xml
<profiles>
  <profile>
    <id>java17</id>
    <properties>
      <maven.compiler.release>17</maven.compiler.release>
    </properties>
  </profile>
</profiles>
```

这个 profile 只覆盖编译目标，不会更换运行 Maven 的 JDK，也不会自动下载 Java 17。示例的 [garden-app POM](/lueurs-sous-la-pluie/examples/maven/garden-app/pom.xml) 已包含它，可以分别检查有效配置和执行构建：

```bash
mvn -Pjava17 help:effective-pom
mvn -Pjava17 clean verify
```

不加 `-Pjava17` 时仍使用默认的 release 24。profile 也能按属性、JDK 或操作系统条件激活；这些条件可能让两台机器得到不同配置，所以排查时先确认实际激活了哪些 profile，再查看有效 POM。`mvn help:active-profiles` 可列出当前激活项。[Profiles 官方说明](https://maven.apache.org/guides/introduction/introduction-to-profiles.html)。

## JDK 23+ 的注解处理要显式配置

需要注解处理器生成源码的项目，应在 Compiler Plugin 中明确列出处理器，例如用 annotationProcessorPaths 指定实际处理器依赖。JDK 23 起不能再依赖普通 classpath 的默认自动发现；只设置宽泛的 `proc=full` 也没有表达项目究竟要运行谁。

Maven 4 配合 Compiler Plugin 4.x 可用 processor 类型依赖描述处理器，这与 Maven 3 的配置入口不同，不应混用。[注解处理官方说明](https://maven.apache.org/plugins/maven-compiler-plugin-4.x/examples/annotation-processor.html)。

最后用 Wrapper 的 `--version` 看启动环境，用编译日志看所选工具链，并在目标 Java 上实际运行构建产物。固定版本解决可复现的一部分，不能代替这些检查。
