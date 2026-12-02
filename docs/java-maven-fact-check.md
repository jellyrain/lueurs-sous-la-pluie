# Maven 版本与构建配置核对

核对日期：2026-12-02。Java 内容的版本边界固定为 JDK 24；Maven 按用户要求采用本轮最新稳定版，并另设候选版文章。

| 项目 | 结论 | 官方依据 |
| --- | --- | --- |
| 稳定版 | Maven 3.10.2，2026-11-18 发布；3.9.16 是仍维护的前一系列。 | [下载](https://maven.apache.org/download.cgi)、[历史](https://maven.apache.org/docs/history.html) |
| 运行要求与解析器 | Maven 3.10.2 最低 Java 8；本批使用 JDK 24.0.2。3.10 已使用 Resolver 2.0 系列，不能再称 Resolver 2 为 Maven 4 独有。 | [3.10.2 发布说明](https://maven.apache.org/docs/3.10.2/release-notes.html) |
| 候选版 | Maven 4.0.0-rc-7 尚未 GA，运行要求 Java 17+；仍可读取 POM 4.0.0，新模型使用 4.1.0。 | [Maven 4 变化](https://maven.apache.org/whatsnewinmaven4.html)、[升级指南](https://maven.apache.org/guides/mini/guide-migration-to-mvn4.html) |
| 编译与测试 | 固定 Compiler Plugin 3.16.0、Surefire 3.6.1，显式 release；测试示例固定 JUnit Jupiter 5.13.4，不声称 JUnit 为最新。 | [编译插件](https://maven.apache.org/plugins/maven-compiler-plugin/usage.html)、[Surefire](https://maven.apache.org/surefire/maven-surefire-plugin/plugin-info.html)、[JUnit](https://docs.junit.org/5.13.4/user-guide/) |
| Wrapper 与工具链 | Wrapper 固定 Maven，不安装 JDK；Toolchains 选择编译等任务使用的已安装 JDK，区别于运行 Maven 的 JVM 和 release 目标。 | [Wrapper](https://maven.apache.org/tools/wrapper/)、[Toolchains](https://maven.apache.org/guides/mini/guide-using-toolchains.html) |
| 注解处理 | JDK 23+ 须显式配置或请求处理器；区分 Maven 3 的 annotationProcessorPaths 与 Maven 4/Compiler 4.x 的 processor 类型依赖。 | [处理器配置](https://maven.apache.org/plugins/maven-compiler-plugin-4.x/examples/annotation-processor.html) |
| Settings | 主线使用 SETTINGS/1.3.0；本机仓库、代理、镜像与认证属于用户环境，项目依赖与插件属于 POM。 | [3.10.2 Settings](https://maven.apache.org/ref/3.10.2/maven-settings/settings.html) |
| 依赖与生命周期 | 依赖传递要按 scope 组合判断；dependencyManagement 不直接添加依赖；phase 与 goal、继承与聚合分别说明。 | [依赖机制](https://maven.apache.org/guides/introduction/introduction-to-dependency-mechanism.html)、[生命周期](https://maven.apache.org/guides/introduction/introduction-to-the-lifecycle.html)、[POM](https://maven.apache.org/pom.html) |

本批下载包均对官方 SHA-256 / SHA-512 核验。Maven 3、Maven 4、Wrapper、工具链、可选 Java 17 profile 的实际结果见 `outputs/java-migration/maven-validation.json`、`maven4-validation.json` 和 `maven-tools-validation.json`；最终交付状态见 [Java 迁移记录](java-migration.md)。构建均在隔离副本与隔离缓存中完成，不改变用户全局 Java/Maven 配置。
