---
title: Maven：管理依赖、版本与仓库
image: ./images/dependencies-and-repositories-cover.webp
published: 2026-12-02
description: 读懂依赖坐标、范围和传递关系，用 dependency:tree 找到冲突，并区分项目 POM 与本机 settings。
tags: [Java, Maven, 构建]
category: Maven
slug: maven/dependencies-and-repositories
series: Maven 项目构建
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/Maven/核心概念/
---

想调用一个第三方工具方法，手动复制 JAR 很快就会遇到版本、间接依赖和测试依赖的问题。Maven 用坐标描述需要的制品，再由依赖解析器构建依赖图。

本文使用 Maven 3.10.2、JDK 24。Maven 3.10 系列采用 Resolver 2.0 系列，项目仍使用 POM 4.0.0；核心、解析器与插件的版本号是不同层次。[3.10.2 发布说明](https://maven.apache.org/docs/3.10.2/release-notes.html)。

## 从一条直接依赖开始

在一个项目的 POM 顶层加入以下完整 `dependencies` 元素：

```xml
<dependencies>
    <dependency>
      <groupId>org.apache.commons</groupId>
      <artifactId>commons-lang3</artifactId>
      <version>3.18.0</version>
    </dependency>
  </dependencies>
```

这里固定 3.18.0 作为示例，不把浮动版本交给每台机器自行选择。仓库中的路径由坐标计算，例如：

```text
org/apache/commons/commons-lang3/3.18.0/commons-lang3-3.18.0.jar
```

更完整的制品身份还包括类型和 classifier，例如同版本的主 JAR、sources 与 javadoc JAR 不相同。`SNAPSHOT` 是可变化的开发版本语义，不应当作永远不变的发布文件。

配合[完整 POM](/lueurs-sous-la-pluie/examples/maven/garden-dependencies/pom.xml)，创建 `src/main/java/example/garden/Visitor.java`：

```java
package example.garden;
import org.apache.commons.lang3.StringUtils;

public class Visitor {
    public static void main(String[] args) {
        System.out.println(StringUtils.isBlank("  "));
    }
}
```

运行时依赖也需要进入 classpath。先让插件复制运行时依赖，再运行：

```bash
mvn package
mvn org.apache.maven.plugins:maven-dependency-plugin:3.8.1:copy-dependencies
java -cp "target/classes:target/dependency/*" example.garden.Visitor
```

上面的 classpath 分隔符适用于 Linux/macOS；Windows 改用 `"target/classes;target/dependency/*"`。输出为 `true`。普通 JAR 打包不会把这份工具库自动塞进去。

## 依赖范围决定在哪些阶段可见

| scope | 主代码编译 | 测试 | 应用运行 | 典型用途 |
| --- | --- | --- | --- | --- |
| `compile`（默认） | 是 | 是 | 是 | 业务使用的普通库 |
| `provided` | 是 | 是 | 由运行环境提供 | 容器提供的 API |
| `runtime` | 否 | 是 | 是 | 只在运行时使用的实现 |
| `test` | 否 | 是 | 否 | 测试框架 |
| `system` | 是 | 是 | 由系统路径提供 | 依赖机器路径，通常应避免 |
| `import` | 不直接加入类路径 | 不直接加入 | 不直接加入 | 在 dependencyManagement 中导入 POM/BOM |

范围如何传递取决于路径上的范围组合，不是“所有间接依赖都可见”，也不是“只有 compile 才可能传递”。例如运行时依赖也可参与传递；test、provided 的非传递边界要按官方表判断。[Dependency Mechanism](https://maven.apache.org/guides/introduction/introduction-to-dependency-mechanism.html)。

## 用依赖树解释版本选择

```bash
mvn org.apache.maven.plugins:maven-dependency-plugin:3.8.1:tree
```

对本例应看到根项目下的 `org.apache.commons:commons-lang3:jar:3.18.0:compile`。复杂项目出现两个库间接引入同一制品的不同版本时，通常由较近路径胜出；深度相同时，先声明路径优先。项目自身的 dependencyManagement 和直接声明也会影响结果，不能只盯着某一段树。

集中管理版本的片段，放在 POM 顶层：

```xml
<properties><commons-lang3.version>3.18.0</commons-lang3.version></properties>
<dependencyManagement>
  <dependencies><dependency>
    <groupId>org.apache.commons</groupId>
    <artifactId>commons-lang3</artifactId>
    <version>${commons-lang3.version}</version>
  </dependency></dependencies>
</dependencyManagement>
```

随后在 `dependencies` 中声明该库而省略 version。**管理版本不会自动添加依赖。** 导入 BOM 也遵循这个边界。要排除某条路径上的间接依赖，在引入它的 dependency 下声明 exclusions；不是全局删除所有路径，更不能排除后不检查运行结果：

```xml
<exclusions><exclusion>
  <groupId>example.vendor</groupId><artifactId>legacy-helper</artifactId>
</exclusion></exclusions>
```

上述坐标只表示配置位置；实际项目应从依赖树选出要排除的制品，再验证替代实现。

## POM、仓库与本机配置各管什么

本地仓库默认是 `~/.m2/repository`，既缓存远程下载，也保存 `install` 的本机制品。远程仓库包括 Central、组织制品库等；插件仓库与普通依赖仓库有不同的配置入口。`install` 不会把制品发布到 Central。

项目所需依赖放 POM；本机仓库位置、代理、镜像和服务器认证放用户的 `~/.m2/settings.xml`。用户配置会与 Maven 安装目录下的全局 settings 合并，通常用户值优先。下面是可选的完整配置，将名为 central 的仓库映射到官方 HTTPS 地址；默认已经能访问 Central 时无需添加：

```xml
<settings xmlns="http://maven.apache.org/SETTINGS/1.3.0"
          xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
          xsi:schemaLocation="http://maven.apache.org/SETTINGS/1.3.0 https://maven.apache.org/xsd/settings-1.3.0.xsd">
  <mirrors><mirror>
    <id>central-https</id><mirrorOf>central</mirrorOf>
    <url>https://repo.maven.apache.org/maven2</url>
  </mirror></mirrors>
</settings>
```

镜像是按仓库 ID 选择的替代地址，`mirrorOf="*"` 会影响更多仓库，不能当作无条件加速按钮。现代 Maven 默认阻断不安全的外部 HTTP 仓库；应使用仓库提供的 HTTPS 地址。[Settings 参考](https://maven.apache.org/ref/3.10.2/maven-settings/settings.html)。

用 `mvn help:effective-pom` 看继承与 profile 合并后的 POM，用 `mvn help:effective-settings` 看本机有效设置。认证信息属于开发环境或 CI 凭据配置，不写进公开 POM。首次下载失败留下缓存标记时，先修复真正的地址或网络问题，再用 `mvn -U ...` 请求重新检查；反复删除整个仓库会掩盖原因。
