---
title: Maven：用生命周期编译、测试与打包
image: ./images/lifecycle-and-plugins-cover.webp
published: 2026-12-02
description: 通过一个有成功和失败用例的票价项目，分清阶段、插件目标、测试跳过参数与本地安装。
tags: [Java, Maven, 构建]
category: Maven
slug: maven/lifecycle-and-plugins
series: Maven 项目构建
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/Maven/核心概念/
---

执行 `mvn package` 时为什么会先运行测试？因为 package 是生命周期中的一个阶段，Maven 会依次执行同一生命周期中此前的阶段，以及绑定在这些阶段上的插件目标。

本文用 Maven 3.10.2、JDK 24 和一个票价函数，观察构建什么时候应继续、什么时候应停止。完整项目文件见 [POM](/lueurs-sous-la-pluie/examples/maven/garden-tests/pom.xml)、[Ticket](/lueurs-sous-la-pluie/examples/maven/garden-tests/src/main/java/example/garden/Ticket.java)、[TicketTest](/lueurs-sous-la-pluie/examples/maven/garden-tests/src/test/java/example/garden/TicketTest.java)。

## 先建立真正会运行的测试

项目结构：

```text
garden-tests/
├── pom.xml
├── src/main/java/example/garden/Ticket.java
└── src/test/java/example/garden/TicketTest.java
```

业务代码：

```java
package example.garden;

public class Ticket {
    public static int total(int count) {
        if (count < 0) throw new IllegalArgumentException("negative count");
        return Math.multiplyExact(count, 20);
    }
}
```

测试代码：

```java
package example.garden;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TicketTest {
    @Test void totalsThreeTickets() { assertEquals(60, Ticket.total(3)); }
    @Test void rejectsNegativeCount() {
        assertThrows(IllegalArgumentException.class, () -> Ticket.total(-1));
    }
}
```

POM 中声明 JUnit Jupiter 5.13.4 的 test 依赖，并固定 Compiler Plugin 3.16.0、Surefire 3.6.1。测试框架与 Maven 核心版本独立；这里固定示例版本，而不是让构建当天自动选择版本。完整 POM 可直接下载，依赖部分如下：

```xml
<dependencies>
    <dependency>
      <groupId>org.junit.jupiter</groupId>
      <artifactId>junit-jupiter</artifactId>
      <version>5.13.4</version>
      <scope>test</scope>
    </dependency>
  </dependencies>
```

## 观察阶段与目标

```bash
mvn --batch-mode --no-transfer-progress clean verify
```

本例关键结果：

```text
Tests run: 2, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

实际日志还有插件版本、耗时等信息，不要求完全相同。若把断言中的 60 改成 61，构建应在测试阶段失败，后面的 package 不会正常完成。这是构建的停止条件，不是显示一条失败信息后继续发布。

| default 生命周期中的常见阶段 | 本例中的作用 |
| --- | --- |
| `validate` | 检查项目基本信息 |
| `process-resources` | 复制主资源 |
| `compile` | 编译主代码 |
| `test-compile` | 编译测试代码 |
| `test` | 执行测试 |
| `package` | 生成 JAR |
| `integration-test` / `verify` | 有相应插件绑定时执行集成测试和检查 |
| `install` | 安装到本地仓库 |
| `deploy` | 发布到配置的远程制品仓库 |

阶段本身并不凭空执行工作。对于 jar 项目，`compiler:compile` 通常绑定 compile，`surefire:test` 绑定 test，`jar:jar` 绑定 package。**phase 是时机，goal 是插件提供的操作。** `pre-clean` 是阶段，不是 Clean Plugin 的某个同名目标。[生命周期说明](https://maven.apache.org/guides/introduction/introduction-to-the-lifecycle.html)。

## clean 与 site 是独立生命周期

`mvn package` 不会自动先 clean；是否需要全量清理取决于任务。`clean` 生命周期包含 pre-clean、clean、post-clean；`site` 包含 pre-site、site、post-site、site-deploy。调用一个阶段会运行该生命周期之前的阶段，不会把所有生命周期一起运行。

```bash
mvn clean package
mvn install
```

第一条先清理再打包。第二条再次执行 default 到 install，并把制品装入本地仓库。`mvn site` 用于生成项目站点和报告；要生成哪些报告还需要对应插件配置，不代表测试、覆盖率等报告会全部自动出现。

## 直接运行目标与绑定目标

直接执行 `mvn compiler:compile` 是调用一个 goal，不等于从 validate 一路运行到 compile。要查看插件参数，可以执行：

```bash
mvn org.apache.maven.plugins:maven-compiler-plugin:3.16.0:help -Ddetail=true -Dgoal=compile
```

普通项目中编译器已经有默认阶段绑定，只需指定版本和配置。对没有默认绑定的自定义任务，才通过 plugin 的 executions 声明 phase 和 goals。`pluginManagement` 管理默认配置；对没有默认绑定的插件，它不会凭空触发执行。

## 跳过测试要分清跳过了什么

| 参数 | 常见效果 |
| --- | --- |
| `-DskipTests` | Surefire 不运行测试，通常仍编译测试代码 |
| `-Dmaven.test.skip=true` | Compiler、Surefire 等支持此属性的插件跳过测试编译或执行 |

这些参数不是修复失败测试的方法。定位问题可先用 `mvn -Dtest=TicketTest test` 只运行一类测试；查看 `target/surefire-reports` 的文本或 XML 报告。跨单元测试和集成测试的生命周期应使用对应插件，带启动与清理动作的集成测试宜运行到 verify，避免只调用 integration-test 留下资源。

最后看清制品：`target/garden-tests-1.0.0.jar` 包含主代码，测试依赖和测试类不会作为普通主 JAR 的一部分打包。[Surefire 使用文档](https://maven.apache.org/surefire/maven-surefire-plugin/usage.html)。
