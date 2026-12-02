---
title: Java 11 新特性
image: ./images/java-11-cover.webp
published: 2026-12-02
description: 用正式 HTTP Client 请求本地服务，学习超时、响应体与单文件运行，并检查被移除的旧组件。
tags: [Java, Java 11, HTTP]
category: Java
slug: java/java-11
series: Java 版本新特性
seriesOrder: 4
showLicense: false
sourceLink: https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-11.html
---

写一个请求 HTTP 接口的小工具，需要连接、超时、响应状态和文本解码。Java 11 将 HTTP Client 正式放入 `java.net.http`，不用再使用 Java 9、10 的孵化模块。它同时支持同步与异步请求，代码可以先从最容易观察的同步流程开始。

下面的程序自己启动一个只监听本机的 HTTP 服务，再发起请求并关闭服务。这样不依赖外部网站、代理和公网证书，也能验证完整的请求与响应。

## 完整示例：请求本地回执

保存为 `HttpLocalDemo.java`：

```java
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

public class HttpLocalDemo {
    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/receipt", exchange -> {
            byte[] body = "hello, HTTP client".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set(
                    "Content-Type", "text/plain; charset=UTF-8");
            exchange.sendResponseHeaders(200, body.length);
            try (var output = exchange.getResponseBody()) {
                output.write(body);
            }
        });
        server.start();
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(3)).build();
            URI uri = URI.create("http://127.0.0.1:"
                    + server.getAddress().getPort() + "/receipt");
            HttpRequest request = HttpRequest.newBuilder(uri)
                    .timeout(Duration.ofSeconds(5)).GET().build();
            HttpResponse<String> response = client.send(request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            System.out.println(response.statusCode());
            System.out.println(response.body());
        } finally {
            server.stop(0);
        }
    }
}
```

这里的服务端来自 JDK 自带的 `jdk.httpserver` 模块，不是 Java SE 核心模块。示例按普通 class path 编译运行：

```bash
javac -encoding UTF-8 --release 11 HttpLocalDemo.java
java HttpLocalDemo
```

输出：

```text
200
hello, HTTP client
```

也可用 Java 11 的单源文件启动模式执行：

```bash
java HttpLocalDemo.java
```

该命令在内存中编译源码再运行，不必先生成 `.class` 文件。它适合小工具，不能直接替代复杂项目的依赖管理和构建。程序使用端口 `0` 由系统分配可用端口；`finally` 确保请求失败后也会关闭服务。

## 从能请求到能处理失败

`connectTimeout` 约束新连接建立，`HttpRequest.timeout` 约束请求等待，不应把两者当成同一个配置。`send` 阻塞当前线程，并可能抛出 I/O 或中断异常。HTTP 404、500 则是正常返回的状态码，需要业务自行判断，不能只靠 catch 识别失败。

`BodyHandlers.ofString` 适合小文本，下载大文件应使用文件或流处理器，避免一次把整个响应载入内存。复用 `HttpClient` 可以利用连接管理；异步 `sendAsync` 返回 `CompletableFuture`，仍要安排超时、异常和消费响应体的流程。

正式客户端支持 HTTP/2 和 WebSocket，默认协议偏好不保证每次都协商成 HTTP/2。本地示例服务使用 HTTP/1.1，足以验证 API。生产 HTTPS 请求应继续使用证书验证与主机名验证，不要为跑通示例关掉它们。

## 为每类失败安排处理路径

请求生命周期里，连接失败、超时、中断、HTTP 非成功状态和响应内容无效是不同问题。连接拒绝可能表示服务尚未启动；超时可能是网络拥塞或远程执行过慢；中断通常来自上层取消；状态码则是服务主动给出的协议响应。保留这些区别，日志才能帮助定位问题。

如果把 `InterruptedException` 吞掉后继续工作，上层取消可能失效。方法不能直接继续抛出时，通常需要恢复当前线程的中断状态，并按应用策略结束当前操作。重试也应区分方法语义：重复 GET 与重复提交订单不是同一种风险，需要考虑幂等键和服务端行为。

响应为 200 还不代表业务成功。JSON 解析失败、字段缺失、版本不匹配都属于后续验证；应该在有界的响应体上解析，并保留状态和必要上下文。写日志时避免完整输出令牌、Cookie 或敏感正文，记录用于排查的请求标识和错误类别即可。

异步请求也没有消除等待，只是把完成通知交给 Future。链式 `thenApply` 中的 CPU 密集任务可能占用完成线程，阻塞处理则需要合适执行器；不要把所有工作都堆进一个没有容量规划的公共池。多个请求组合时，要定义一个失败是否取消其他请求，以及最终谁负责消费或关闭响应资源。

重定向也是明确策略。HttpClient 默认不自动跟随重定向，业务需要时可配置 Redirect，但跨站跳转可能改变请求目标与凭证边界。正式环境还应明确代理、认证和 TLS 配置；本地示例刻意只验证请求基本流程，不能用它推断所有网络环境行为。

## 语言与常用 API

Java 11 允许在隐式类型 Lambda 参数中使用 `var`，主要价值是给参数加注解；同一参数列表不能混用 `var`、显式类型和裸参数名。它并没有放宽普通方法参数必须声明类型的规则。

`String.isBlank`、`strip`、`lines`、`repeat` 让文本处理更直接；`strip` 按 Unicode 空白判定，和历史 `trim` 的边界不同。`Files.readString`、`writeString` 适合小文本文件，默认使用 UTF-8。不要对大文件不加判断地调用整文件读入方法。

TLS 1.3 是安全连接的重要更新。ZGC 和 Epsilon 在 Java 11 都属于实验 GC：ZGC 当时不能写成正式产品功能，Epsilon 不回收内存，更适合有明确生命周期与容量控制的测试任务。

## 升级时检查组件来源

JDK 11 移除了 Java EE/CORBA 相关模块，包括 JAXB、JAX-WS、Activation、CORBA 等，以及相关工具。旧应用若引用这些 API，需要明确引入独立依赖或改用替代方案；`--add-modules java.se.ee` 已不能把被删除模块找回来。这也不代表整个 `javax.*` 命名空间都被移除，例如 Swing 的 `javax.swing` 仍在。

JavaFX 不再随 JDK 分发；Applet、Web Start 部署栈也被移除。安装新 JDK 后能运行 `java -version`，不代表桌面应用或旧部署链已经完整。应将应用所需运行库、打包方式、构建插件与实际入口一起验证，再处理模块和反射警告。

参阅 [Java 11 迁移摘要](https://docs.oracle.com/en/java/javase/24/migrate/significant-changes-jdk-11.html)、[HTTP Client API](https://docs.oracle.com/en/java/javase/11/docs/api/java.net.http/java/net/http/HttpClient.html) 与 [移除组件清单](https://docs.oracle.com/en/java/javase/24/migrate/removed-tools-and-components.html)。源码：[HttpLocalDemo.java](/lueurs-sous-la-pluie/examples/java/features/java-11/HttpLocalDemo.java)。
