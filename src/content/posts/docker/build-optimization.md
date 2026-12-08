---
title: Dockerfile：加快构建并缩小镜像
image: ./images/build-optimization-cover.webp
published: 2026-12-08
description: 用 Java 多阶段镜像分离编译与运行，调整复制顺序复用缓存，排除无关文件，并通过 BuildKit 挂载构建密钥。
tags: [Docker, Dockerfile, Java]
category: Docker
slug: docker/build-optimization
series: Docker 从入门到部署
seriesOrder: 8
showLicense: false
---

应用只改了一行代码，却重新下载所有依赖；部署镜像里还装着编译器、缓存和本机配置。这通常是构建输入与运行内容没有分开。

[按问题查阅本系列](../../../docker/)

本文在已安装 Buildx 的 Linux 容器环境中操作，终端为 Bash。目标是让构建只处理必要输入，并把运行所需文件复制到独立的最终阶段。

## 用一个完整例子分离编译和运行

新建目录，保存 `Main.java`：

```java
public class Main {
    public static void main(String[] args) {
        System.out.println("Hello from the runtime image");
    }
}
```

同目录的 `Dockerfile`：

```dockerfile
# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
COPY Main.java .
RUN javac --release 21 -d /out Main.java

FROM eclipse-temurin:21-jre AS runtime
WORKDIR /app
COPY --from=build --chown=10001:10001 /out/ /app/
USER 10001:10001
ENTRYPOINT ["java", "Main"]
```

构建并运行：

```bash
docker build -t java-message:1.0 .
docker run --rm java-message:1.0
```

预期输出：

```text
Hello from the runtime image
```

第一阶段有 JDK，第二阶段只带 JRE 和编译后的类。`COPY --from=build` 读取前一阶段的文件系统；没有复制的源码、编译器和构建中间文件，不会因为使用了前一阶段就自动进入最终镜像。

## 先排除不应进入上下文的文件

在上下文根目录保存 `.dockerignore`：

```text
.git
.env
.env.*
secrets/
target/
*.log
```

这减少发送给构建器的输入，也降低误把本地配置复制进镜像的概率。它不是通用密钥保险箱：其他文件、构建参数和命令输出仍可能泄露敏感内容，需要逐项检查。

如果 Dockerfile 需要复制宿主已构建的 `target/app.jar`，就不能把它同时忽略。本例在镜像里编译，所以不需要宿主 `target/`。

## 把变化慢的输入放在前面

构建缓存依据指令和相关输入判断能否复用。前面的复制步骤变化后，后续构建通常需要重新执行。Maven 项目可以按下面顺序组织构建阶段：

```dockerfile
FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B package
```

这是适用于已有 `pom.xml` 与 `src/` 的构建片段。只改源码时，复制 POM 和依赖预热步骤更容易命中缓存。预热不保证所有插件、profile 和动态依赖已经下载，`package` 仍可能访问仓库。

缓存挂载保存下载结果以加速后续构建，不会自动成为最终镜像内容，也不应影响构建正确性。删除缓存之后，构建仍应能够从声明的输入重新完成。

## 在命令输出里观察缓存

```bash
docker build --progress=plain -t java-message:1.0 .
docker build --progress=plain -t java-message:1.0 .
```

第二次通常会看到 `CACHED`。修改 `Main.java` 后再构建，复制源码及其后的相关步骤会重新执行。

`--no-cache` 禁止复用构建步骤缓存，但不等于拉取新的基础镜像。要检查基础标签是否更新，应使用 `--pull`。两者解决不同问题，日常不需要每次都禁用缓存。

镜像大小可以用 `docker image ls java-message` 比较，但显示大小不完全等于推送流量或真实磁盘占用，共享层会影响结果。

## 构建需要凭据时使用 secret 挂载

不要通过 `ARG TOKEN`、`ENV TOKEN` 或 `COPY` 把私有仓库凭据写入构建层。即使后续再删除文件，也可能仍能从旧层或构建记录中找回。

下面用一份没有敏感内容的文件验证 secret 挂载机制。在独立目录保存 `demo-secret.txt`，内容为 `local-demo`，以及 `Dockerfile.secret`：

```dockerfile
# syntax=docker/dockerfile:1
FROM alpine:3.22
RUN --mount=type=secret,id=token,required=true test -s /run/secrets/token
CMD ["sh", "-c", "test ! -e /run/secrets/token && echo secret-not-in-image"]
```

运行：

```bash
docker build -f Dockerfile.secret --secret id=token,src=demo-secret.txt -t secret-demo:1.0 .
docker run --rm secret-demo:1.0
```

结果应是 `secret-not-in-image`。构建步骤能读取临时挂载，最终容器里没有这个 secret 文件。真实构建还要防止工具把密钥写进缓存、产物或日志，避免在命令中输出它。

多阶段、缓存和凭据各解决一类问题。完整 Java Web 项目见[部署实战](../java-web/)，机制细节见[多阶段构建](https://docs.docker.com/build/building/multi-stage/)、[缓存优化](https://docs.docker.com/build/cache/optimize/)与[构建密钥](https://docs.docker.com/build/building/secrets/)。
