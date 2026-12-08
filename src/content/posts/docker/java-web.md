---
title: Docker：部署一个 Java Web 应用
image: ./images/java-web-cover.webp
published: 2026-12-08
description: 用 JDK 21、Maven 和 PostgreSQL 构建一个完整 HTTP 服务，完成多阶段镜像、Compose 部署、数据库查询和持久化验证。
tags: [Docker, Java, Maven, PostgreSQL]
category: Docker
slug: docker/java-web
series: Docker 从入门到部署
seriesOrder: 12
showLicense: false
---

一个 Java 服务要在另一台机器运行，除了 JAR，还要准备运行时、数据库、连接配置和持久存储。本篇把这些内容放进一个可重复的本机部署流程：构建镜像，启动数据库，再通过 HTTP 读出数据库里的笔记。

[按问题查阅本系列](../../../docker/)

需要 Docker Linux 容器引擎、Compose 插件、Bash 和 OpenSSL。编译在构建容器内完成，宿主不必预装 Maven 或 JDK。示例固定采用 Java 21、Maven 3.9.11 与 PostgreSQL 17，便于说明兼容边界，不代表当前最新版本。

## 先看要交付的目录

在一个新的 `java-web` 目录中保存这些文件：

```text
java-web/
├── src/main/java/demo/App.java
├── pom.xml
├── Dockerfile
├── compose.yaml
├── init.sql
├── .dockerignore
├── .gitignore
├── .env
└── secrets/db-password.txt
```

应用有四个 GET 地址：`/` 返回版本，`/health` 检查 HTTP 进程，`/ready` 实际连接数据库，`/notes` 查询笔记。后两项用于区分“进程存在”和“业务依赖可用”。

## HTTP 服务与 JDBC 查询

`src/main/java/demo/App.java` 使用 JDK 自带的 HTTP Server。它每次查询建立一个数据库连接，并设置连接与读取超时：

```java
package demo;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.util.Properties;
import java.util.concurrent.Executors;

public final class App {
    private static Connection connect() throws Exception {
        var properties = new Properties();
        properties.setProperty("user", System.getenv().getOrDefault("DB_USER", "notes"));
        String passwordFile = System.getenv().getOrDefault("DB_PASSWORD_FILE", "/run/secrets/db_password");
        properties.setProperty("password", Files.readString(Path.of(passwordFile)).strip());
        properties.setProperty("connectTimeout", "3");
        properties.setProperty("socketTimeout", "5");
        return DriverManager.getConnection(
            System.getenv().getOrDefault("JDBC_URL", "jdbc:postgresql://db:5432/notes"), properties);
    }

    private static String ready() throws Exception {
        try (var connection = connect(); var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT 1")) {
            if (!result.next()) throw new IllegalStateException("No database response");
            return "ready\n";
        }
    }

    private static String notes() throws Exception {
        try (var connection = connect(); var statement = connection.createStatement();
             var rows = statement.executeQuery("SELECT id, body FROM notes ORDER BY id LIMIT 100")) {
            var output = new StringBuilder();
            while (rows.next()) output.append(rows.getLong("id")).append(": ")
                .append(rows.getString("body")).append('\n');
            return output.toString();
        }
    }

    private static void send(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (var output = exchange.getResponseBody()) { output.write(bytes); }
    }

    private static void handle(HttpExchange exchange) throws IOException {
        if (!exchange.getRequestMethod().equals("GET")) {
            exchange.getResponseHeaders().set("Allow", "GET");
            send(exchange, 405, "method not allowed\n");
            return;
        }
        try {
            String body = switch (exchange.getRequestURI().getPath()) {
                case "/" -> "notes-web " + System.getenv().getOrDefault("APP_VERSION", "1.0") + "\n";
                case "/health" -> "ok\n";
                case "/ready" -> ready();
                case "/notes" -> notes();
                default -> null;
            };
            send(exchange, body == null ? 404 : 200, body == null ? "not found\n" : body);
        } catch (Exception error) {
            System.err.println("request failed: " + error.getClass().getSimpleName());
            send(exchange, 503, "database unavailable\n");
        }
    }

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        var server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
        var executor = Executors.newFixedThreadPool(4);
        server.createContext("/", App::handle);
        server.setExecutor(executor);
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop(3);
            executor.shutdown();
        }));
        server.start();
        System.out.println("notes-web listening on " + port);
    }
}
```

查询结果、连接、语句都通过 try-with-resources 关闭。密码从授权的 secret 文件读取，不写入镜像或响应。数据库失败返回 503，普通健康接口仍能工作。

这是聚焦容器部署的小型示例。对外服务还需要认证、请求保护、连接池和完整监控；这里没有开放任意 SQL 或写入 HTTP 接口。

## Maven 声明依赖和构建产物

`pom.xml`：

```xml
<project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <groupId>demo</groupId>
  <artifactId>notes-web</artifactId>
  <version>1.0</version>
  <properties>
    <maven.compiler.release>21</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
  </properties>
  <dependencies>
    <dependency>
      <groupId>org.postgresql</groupId>
      <artifactId>postgresql</artifactId>
      <version>42.7.7</version>
    </dependency>
  </dependencies>
  <build>
    <finalName>app</finalName>
    <plugins>
      <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-compiler-plugin</artifactId>
        <version>3.14.0</version>
      </plugin>
      <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-dependency-plugin</artifactId>
        <version>3.8.1</version>
        <executions>
          <execution>
            <id>runtime-dependencies</id>
            <phase>package</phase>
            <goals><goal>copy-dependencies</goal></goals>
            <configuration>
              <includeScope>runtime</includeScope>
              <outputDirectory>${project.build.directory}/lib</outputDirectory>
            </configuration>
          </execution>
        </executions>
      </plugin>
    </plugins>
  </build>
</project>
```

构建产生 `target/app.jar`，运行时依赖复制到 `target/lib/`。应用没有把 JDBC 驱动打成一个胖 JAR，因此启动时必须把两者都加入 classpath。驱动的加载和 URL 格式见 [pgJDBC 说明](https://jdbc.postgresql.org/documentation/use/)。

## 多阶段镜像只带运行内容

`Dockerfile`：

```dockerfile
# syntax=docker/dockerfile:1
FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build --chown=10001:10001 /src/target/app.jar /app/app.jar
COPY --from=build --chown=10001:10001 /src/target/lib/ /app/lib/
USER 10001:10001
EXPOSE 8080
ENTRYPOINT ["java", "-cp", "/app/app.jar:/app/lib/*", "demo.App"]
```

构建阶段使用 Maven 与 JDK，最终阶段使用 JRE，复制 JAR 和依赖，并以数字用户 `10001:10001` 运行。入口直接执行 Java，使它能够接收容器停止信号。

`.dockerignore`：

```text
.git
.env
.env.*
secrets/
target/
backups/
*.dump
```

这份配置避免把本地密码、构建缓存或备份意外发送进构建上下文。

## 数据库初始化脚本

`init.sql`：

```sql
CREATE TABLE notes (
    id bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    body text NOT NULL
);
INSERT INTO notes (body) VALUES ('first note');
```

官方 PostgreSQL 镜像只在**空数据目录首次初始化**时执行此目录下的脚本。已有数据卷时修改文件，不会自动修改现有表；后续结构变更应使用明确的数据库迁移流程。

## Compose 连接应用和数据库

`compose.yaml`：

```yaml
name: notes-demo

services:
  app:
    build: .
    image: notes-web:${APP_VERSION:-1.0}
    environment:
      APP_VERSION: ${APP_VERSION:-1.0}
      JDBC_URL: jdbc:postgresql://db:5432/notes
      DB_USER: notes
      DB_PASSWORD_FILE: /run/secrets/db_password
    secrets:
      - db_password
    ports:
      - "127.0.0.1:8080:8080"
    depends_on:
      db:
        condition: service_healthy
    restart: unless-stopped
    stop_grace_period: 15s
    mem_limit: 512m
    cpus: 1.0
    logging:
      driver: json-file
      options:
        max-size: "10m"
        max-file: "3"

  db:
    image: postgres:17-alpine
    environment:
      POSTGRES_DB: notes
      POSTGRES_USER: notes
      POSTGRES_PASSWORD_FILE: /run/secrets/db_password
    secrets:
      - db_password
    volumes:
      - db-data:/var/lib/postgresql/data
      - ./init.sql:/docker-entrypoint-initdb.d/01-schema.sql:ro
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U notes -d notes"]
      interval: 5s
      timeout: 3s
      retries: 12
      start_period: 10s
    restart: unless-stopped
    logging:
      driver: json-file
      options:
        max-size: "10m"
        max-file: "3"

volumes:
  db-data:

secrets:
  db_password:
    file: ./secrets/db-password.txt
```

应用连接 `db:5432`，而不是自身的 localhost。数据库端口没有发布到宿主，HTTP 入口仅绑定 `127.0.0.1:8080`。数据放进命名卷，应用镜像里不包含数据库文件。

`depends_on` 等待数据库健康检查。它不保证表一定存在，因此启动后仍要请求 `/notes` 验证初始化结果。日志设置限制单个容器的日志增长，应用另有内存与 CPU 上限。

本例的 `POSTGRES_USER=notes` 是教学环境的初始化管理用户，官方镜像会赋予它较高权限。对外部署应另建受限应用账号，将建表迁移与应用查询角色分开。

## 生成密码并启动

`.env` 只保存本例版本：

```dotenv
APP_VERSION=1.0
```

`.gitignore`：

```text
.env
secrets/
target/
backups/
```

在项目目录生成本地密码。不要覆盖已经投入使用的密码文件：

```bash
mkdir -p secrets
openssl rand -hex 32 > secrets/db-password.txt
docker compose config --quiet
docker compose up -d --build
docker compose ps
docker compose logs --tail 30 app
```

本机文件型 secret 依赖宿主文件权限。应用的非 root 用户也需要能读取挂载文件；遇到权限错误应检查实际 UID 和挂载权限，不要给整个目录开放写权限。

## 按层验证结果

```bash
curl --fail http://127.0.0.1:8080/
curl --fail http://127.0.0.1:8080/health
curl --fail http://127.0.0.1:8080/ready
curl --fail http://127.0.0.1:8080/notes
```

新数据卷首次运行的预期结果分别为：

```text
notes-web 1.0
ok
ready
1: first note
```

`/health` 成功而 `/ready` 失败时查连接和凭据；`/ready` 成功而 `/notes` 失败时查表结构、权限和初始化日志。等待容器创建完成后再请求，首次构建还需要下载基础镜像与 Maven 依赖。

通过数据库工具添加一条数据：

```bash
docker compose exec -T db psql -U notes -d notes -v ON_ERROR_STOP=1 -c "INSERT INTO notes (body) VALUES ('saved in PostgreSQL');"
curl --fail http://127.0.0.1:8080/notes
```

响应应增加第二条笔记。随后执行 `docker compose down` 和 `docker compose up -d`，再次查询，两条笔记仍应保留。这验证的是数据卷持久化，不能替代备份恢复演练。

## 部署到另一台机器时交付什么

开发环境可在目标机重新构建；更清晰的发布方式是先将镜像[推到仓库](../registry/)，在部署配置中使用可追溯版本或摘要，移除部署阶段的 `build`。

还需要安全交付 Compose 配置、初始化或迁移脚本、实际凭据及恢复流程。服务器首次运行前检查监听端口、反向代理、TLS 和资源容量，数据库不要直接套用本例的初始化管理账号权限。

运行命令也可查阅站点的[示例说明](../../../examples/docker/java-web/README.md)。停止本例使用 `docker compose down`，不要加 `-v`，除非明确要丢弃本项目的数据库。下一篇从[日志与状态排查故障](../troubleshooting/)继续。
