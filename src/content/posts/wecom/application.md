---
title: 企业微信：创建应用并完成服务端接入
image: ./images/application-cover.webp
published: 2026-12-12
description: 创建企业微信自建应用，配置成员可见范围与可信 IP，用 Java 和 Spring Boot 获取、缓存接口凭证并验证应用身份。
tags: [企业微信, Java, Spring Boot, API]
category: 企业微信
slug: wecom/application
series: 企业微信应用与消息推送
seriesOrder: 1
showLicense: false
---

业务系统每天生成一份日报，希望把结果发给负责的同事。写发送代码之前，需要先回答三个问题：由哪个企业的哪个应用发送，服务端怎样取得调用凭证，接收人是否在应用的可见范围内。

这篇先创建一个“业务通知”自建应用，再用 Java 查询它的详情，确认配置和网络可以配合工作。[下一篇](../message-push/)在同一项目里发送文本、卡片、图片和文件附件。

示例使用 **Java 17 及以上、Maven 3.6.3 及以上、Spring Boot 3.5.16**，版本要求见 [Spring Boot 系统要求](https://docs.spring.io/spring-boot/3.5/system-requirements.html)。项目默认以命令行形式执行后退出；后面的[网页登录](../oauth-login/)与[事件回调](../callbacks/)通过独立配置启用 Web 服务。

## 先确定应用和接收对象

企业微信里有几种接入方式，凭证和消息入口并不相同：

| 接入方式 | 适用的问题 | 调用身份 |
| --- | --- | --- |
| 企业内部自建应用 | 企业自己的业务系统向内部成员提供功能或通知 | 企业 ID、应用 Secret 与应用 AgentId |
| 群机器人 | 向已经配置机器人的群发送通知 | 该机器人的 Webhook |
| 第三方应用 | 服务商把同一个产品提供给多个企业 | 企业授权后的服务商接入流程 |

以下选择**企业内部自建应用，接收对象为本企业成员**。管理员需要能创建应用，并能为它配置一位测试成员。[腾讯 HiFlow 的自建应用说明](https://hiflow.tencent.com/docs/applications/wwx-app/)也按创建应用、取得应用配置的方式介绍这一入口。

## 创建“业务通知”应用

在[企业微信管理后台](https://work.weixin.qq.com/)进入应用管理，找到自建应用的创建入口。后台菜单名称可能调整，操作时以“自建应用”这一类型为准。

1. 填写名称“业务通知”、应用介绍和图标。
2. 将可见范围先设为一位测试成员，确认该成员已加入企业。
3. 创建后进入应用详情，记录 **AgentId**，按后台要求查看 **Secret**。
4. 在企业信息中取得 **企业 ID，也称 CorpID**。
5. 检查应用开发配置中的安全要求。如果后台要求先设置**企业可信域名**，用企业持有的域名完成归属验证，再进入**企业可信 IP**，加入实际发起接口调用的服务器公网出口 IP。

最后一步最容易填错。如果程序在内网服务器、容器或云主机里，通过 NAT 网关访问外网，就应按网络路径确认出口地址。开发电脑的私网地址、网站域名对应的入站地址，都不能直接代表请求的公网出口。可对照[腾讯 iOA 的可信 IP 配置说明](https://ioa.cloud.tencent.com/support/199261691721359360/)，具体入口以你的应用后台为准。

后台要求的可信域名归属验证也应在这里完成，域名条件与操作可对照[腾讯 OneID 的自建应用配置说明](https://identity.tencent.com/docs/admin/?nodeId=228818893850947584)。完成域名验证，不等于已经实现了业务系统登录。应用主页、网页授权登录和接收消息回调各有用途：后续要让员工打开业务网页、通过授权登录，或让平台回调服务器时，再实现对应能力。

### 分清几种参数

| 参数 | 从哪里取得 | 在这个示例里做什么 |
| --- | --- | --- |
| `CorpID` | 企业信息中的企业 ID | 确定所属企业 |
| `AgentId` | 自建应用详情 | 查询和发送时指定应用，按整数处理 |
| `Secret` | 同一自建应用详情 | 与 CorpID 一起换取接口凭证 |
| `access_token` | 服务端调用凭证接口后获得 | 后续 API 请求携带的临时凭证 |
| `userid` | 管理员查看成员账号，或从获授权的成员接口取得 | 下一篇指定接收成员 |

这些参数要成套使用。不要把另一个应用的 Secret 与当前 AgentId 拼在一起。成员的姓名、手机号码和微信号也不能直接当作 `userid`。

## 下载并构建完整项目

下载[完整示例项目](/lueurs-sous-la-pluie/examples/wecom/wecom-demo.zip)，解压后进入 `wecom-demo`。项目包含本系列的完整代码、模拟接口测试，以及可以推送的 Excel、PDF 和 PNG 示例文件。

```text
wecom-demo/
├── pom.xml
├── samples/
│   ├── report.xlsx
│   ├── report.pdf
│   └── chart.png
└── src/
    ├── main/
    │   ├── java/example/wecom/
    │   │   ├── WeComDemoApplication.java
    │   │   ├── WeComProperties.java
    │   │   ├── WeComClient.java
    │   │   ├── Notifications.java
    │   │   ├── DirectorySnapshot.java
    │   │   ├── web/
    │   │   ├── callback/
    │   │   └── bot/
    │   └── resources/
    │       ├── application.yml
    │       ├── application-web.yml
    │       ├── application-callback.yml
    │       ├── application-bot.yml
    │       └── static/
    └── test/
```

构建并运行测试：

```bash
mvn clean verify
```

首次构建会从 Maven 仓库下载依赖。测试使用模拟 HTTP 响应，不需要企业微信账号或真实 Secret。成功后，`target/wecom-demo-1.0.0.jar` 是下面要运行的程序。

POM 固定示例使用的 Spring Boot 版本，避免只写一个无法复现的版本占位符：

<!-- example:start pom.xml -->

```xml title="pom.xml"
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>3.5.16</version>
    <relativePath/>
  </parent>
  <groupId>example</groupId>
  <artifactId>wecom-demo</artifactId>
  <version>1.0.0</version>
  <properties>
    <java.version>17</java.version>
    <demo.build.directory>target</demo.build.directory>
  </properties>
  <dependencies>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-test</artifactId>
      <scope>test</scope>
    </dependency>
    <dependency>
      <groupId>com.h2database</groupId>
      <artifactId>h2</artifactId>
      <scope>runtime</scope>
    </dependency>
  </dependencies>
  <build>
    <directory>${demo.build.directory}</directory>
    <plugins>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
      </plugin>
    </plugins>
  </build>
</project>
```

<!-- example:end -->

## 从运行环境读取凭证

配置文件只引用环境变量：

<!-- example:start src/main/resources/application.yml -->

```yaml title="application.yml"
spring:
  main:
    web-application-type: none
    banner-mode: off
logging:
  level:
    root: WARN
wecom:
  corp-id: ${WECOM_CORP_ID:}
  secret: ${WECOM_SECRET:}
  agent-id: ${WECOM_AGENT_ID:0}
demo:
  action: check
  to-user: ${WECOM_TO_USER:}
  file: ./samples/report.xlsx
  image: ./samples/chart.png
```

<!-- example:end -->

`web-application-type: none` 让示例以命令行方式运行。执行 `check` 时只会读取应用详情；下一篇的其他动作才会发送消息。

在 **PowerShell 7** 中为当前终端设置配置。下面的企业 ID、AgentId 和成员账号都是占位值，需要换成自己的配置；Secret 通过交互输入：

```powershell
$env:WECOM_CORP_ID = "ww替换为企业ID"
$env:WECOM_AGENT_ID = "1000002"
$env:WECOM_TO_USER = "替换为测试成员userid"
$env:WECOM_SECRET = Read-Host "输入该应用的 Secret" -MaskInput
```

在 Bash 中可以这样设置：

```bash
export WECOM_CORP_ID='ww替换为企业ID'
export WECOM_AGENT_ID='1000002'
export WECOM_TO_USER='替换为测试成员userid'
read -rsp '输入该应用的 Secret: ' WECOM_SECRET
export WECOM_SECRET
printf '\n'
```

这些变量只对当前终端及其启动的子进程生效。部署到服务端时，通过部署环境注入真实值；Secret 和 access_token 都应留在服务端。日志里也要去掉凭证和含有凭证的完整请求 URL。

Java 用配置对象检查必填项，并覆盖默认的 `toString()`，避免对象被打印时带出 Secret：

<!-- example:start src/main/java/example/wecom/WeComProperties.java -->

```java title="WeComProperties.java"
package example.wecom;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("wecom")
public record WeComProperties(String corpId, String secret, long agentId) {
    public WeComProperties {
        if (corpId == null || corpId.isBlank() || secret == null || secret.isBlank()
                || agentId <= 0) {
            throw new IllegalArgumentException("请设置 WECOM_CORP_ID、WECOM_SECRET 和 WECOM_AGENT_ID");
        }
    }

    @Override
    public String toString() {
        return "WeComProperties[credentials=REDACTED, agentId=" + agentId + "]";
    }
}
```

<!-- example:end -->

## 获取并缓存 access_token

换取凭证的请求形式是：

```http
GET https://qyapi.weixin.qq.com/cgi-bin/gettoken?corpid=CORP_ID&corpsecret=APP_SECRET
```

成功响应包含 `access_token` 和 `expires_in`。例如：

```json
{
  "errcode": 0,
  "errmsg": "ok",
  "access_token": "此处为示意值，不是真实凭证",
  "expires_in": 7200
}
```

缓存以返回的 `expires_in` 为准。接口通常返回两小时，但平台也可能提前使凭证失效，因此缓存和失效处理都需要实现。每个应用按各自的 Secret 获取凭证，缓存键至少应区分企业和应用。细节可对照[获取 access_token 文档副本](https://s.apifox.cn/apidoc/docs-site/406014/api-10061194)。

下面是项目里的完整客户端。它把凭证获取、应用查询、消息发送和素材上传集中在同一个对象中；后两项在下一篇使用。

<!-- example:start src/main/java/example/wecom/WeComClient.java -->

```java title="WeComClient.java"
package example.wecom;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

public final class WeComClient {
    private final RestClient http;
    private final WeComProperties properties;
    private final Clock clock;
    private String cachedToken;
    private Instant refreshAt = Instant.MIN;

    public WeComClient(RestClient http, WeComProperties properties, Clock clock) {
        this.http = http;
        this.properties = properties;
        this.clock = clock;
    }

    private synchronized String accessToken() {
        Instant started = clock.instant();
        if (cachedToken != null && started.isBefore(refreshAt)) {
            return cachedToken;
        }
        JsonNode body = request(() -> http.get().uri(uri -> uri.path("/cgi-bin/gettoken")
                .queryParam("corpid", "{corpId}").queryParam("corpsecret", "{secret}")
                .build(properties.corpId(), properties.secret())).retrieve().body(JsonNode.class));
        checkApiError(body);
        String token = requiredText(body, "access_token");
        long ttl = body.path("expires_in").asLong(0);
        if (ttl <= 0) {
            throw new IllegalStateException("凭证响应缺少有效的 expires_in");
        }
        cachedToken = token;
        refreshAt = started.plusSeconds(ttl - Math.min(60, ttl / 10));
        return token;
    }

    private synchronized void invalidateIfSame(String rejectedToken) {
        if (rejectedToken.equals(cachedToken)) {
            cachedToken = null;
            refreshAt = Instant.MIN;
        }
    }

    private JsonNode authenticated(Function<String, JsonNode> operation) {
        for (int attempt = 0; attempt < 2; attempt++) {
            String token = accessToken();
            JsonNode body = request(() -> operation.apply(token));
            int code = body.path("errcode").asInt(0);
            if ((code == 40014 || code == 42001) && attempt == 0) {
                invalidateIfSame(token);
                continue;
            }
            checkApiError(body);
            return body;
        }
        throw new IllegalStateException("凭证刷新后调用仍未成功");
    }

    public JsonNode application() {
        JsonNode body = authenticated(token -> http.get().uri(uri -> uri.path("/cgi-bin/agent/get")
                .queryParam("access_token", "{token}").queryParam("agentid", properties.agentId())
                .build(token)).retrieve().body(JsonNode.class));
        requireSuccessCode(body);
        requiredText(body, "name");
        return body;
    }

    public JsonNode send(Map<String, Object> message) {
        JsonNode body = authenticated(token -> http.post().uri(uri -> uri.path("/cgi-bin/message/send")
                .queryParam("access_token", "{token}").build(token))
                .contentType(MediaType.APPLICATION_JSON).body(message).retrieve().body(JsonNode.class));
        requireSuccessCode(body);
        return body;
    }

    public JsonNode identity(String code) {
        return get("/cgi-bin/auth/getuserinfo", Map.of("code", code));
    }

    public JsonNode corpTicket() {
        return get("/cgi-bin/get_jsapi_ticket", Map.of());
    }

    public JsonNode departments(long root) {
        return get("/cgi-bin/department/list", Map.of("id", Long.toString(root)));
    }

    public JsonNode members(long department) {
        return get("/cgi-bin/user/simplelist", Map.of("department_id", Long.toString(department)));
    }

    private JsonNode get(String path, Map<String, String> parameters) {
        JsonNode body = authenticated(token -> http.get().uri(uri -> {
            uri.path(path).queryParam("access_token", "{token}");
            var values = new java.util.ArrayList<Object>();
            values.add(token);
            for (var entry : parameters.entrySet()) {
                uri.queryParam(entry.getKey(), "{" + entry.getKey() + "}");
                values.add(entry.getValue());
            }
            return uri.build(values.toArray());
        }).retrieve().body(JsonNode.class));
        requireSuccessCode(body);
        return body;
    }

    public String upload(Path file, String type) throws IOException {
        boolean image = "image".equals(type);
        if (!image && !"file".equals(type)) {
            throw new IllegalArgumentException("示例仅上传 file 或 image");
        }
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            throw new IllegalArgumentException("上传路径必须是可读的普通文件");
        }
        long size = Files.size(file);
        long limit = image ? 2_000_000L : 20_000_000L;
        if (size <= 5 || size > limit) {
            throw new IllegalArgumentException("文件需大于 5 字节且不超过 " + limit + " 字节");
        }
        String filename = file.getFileName().toString();
        String lower = filename.toLowerCase(Locale.ROOT);
        if (image && !(lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg"))) {
            throw new IllegalArgumentException("图片示例仅接受 PNG 或 JPEG，内容也必须是真实图片");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.formData().name("media").filename(filename).build());
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                headers.getFirst(HttpHeaders.CONTENT_DISPOSITION) + "; filelength=" + size);
        headers.setContentLength(size);
        headers.setContentType(image
                ? (lower.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG)
                : MediaType.APPLICATION_OCTET_STREAM);
        var parts = new LinkedMultiValueMap<String, Object>();
        parts.add("media", new HttpEntity<>(new FileSystemResource(file), headers));
        JsonNode body = authenticated(token -> http.post().uri(uri -> uri.path("/cgi-bin/media/upload")
                .queryParam("access_token", "{token}").queryParam("type", type).build(token))
                .contentType(MediaType.MULTIPART_FORM_DATA).body(parts).retrieve().body(JsonNode.class));
        return requiredText(body, "media_id");
    }

    private static JsonNode request(Supplier<JsonNode> operation) {
        try {
            JsonNode body = operation.get();
            if (body == null || !body.isObject()) {
                throw new IllegalStateException("企业微信响应必须是 JSON 对象");
            }
            return body;
        } catch (RestClientException exception) {
            // RestClient 异常可能包含带凭证的 URL，不保留其 message 或 cause。
            throw new IllegalStateException("企业微信 HTTP 请求失败，请检查网络、超时和 HTTP 状态");
        }
    }

    private static void checkApiError(JsonNode body) {
        if (body.has("errcode") && body.path("errcode").asInt(-1) != 0) {
            // 不原样输出 errmsg；部分平台错误信息可能携带请求上下文。
            throw new IllegalStateException("企业微信业务错误，errcode=" + body.path("errcode").asInt(-1));
        }
    }

    private static void requireSuccessCode(JsonNode body) {
        if (!body.has("errcode") || body.path("errcode").asInt(-1) != 0) {
            throw new IllegalStateException("企业微信响应缺少成功状态");
        }
    }

    private static String requiredText(JsonNode body, String name) {
        JsonNode value = body.path(name);
        if (!value.isTextual() || value.textValue().isBlank()) {
            throw new IllegalStateException("企业微信响应缺少 " + name);
        }
        return value.textValue();
    }
}
```

<!-- example:end -->

先看凭证相关的三个行为：

| 行为 | 代码如何处理 | 原因 |
| --- | --- | --- |
| 有效期内重复调用 | 返回内存里的同一份凭证 | 避免每条业务请求都重新获取 |
| 即将到期 | 按有效期预留最多 60 秒后刷新 | 给传输和调度留出余量 |
| 收到明确的 `40014` 或 `42001` | 清掉被拒绝的那份缓存，重新获取后再执行一次 | 处理无效或提前过期的凭证，并限制重试次数 |

`synchronized` 约束的是**同一进程、同一个客户端实例**中的凭证刷新。多实例服务应把按应用区分的缓存、刷新协调放到共享存储中；这段内存缓存不能协调不同进程。

网络超时和 HTTP 错误没有自动重试，因为发送请求后没拿到响应，无法仅凭超时判断对方是否已经执行。`request()` 也不会把底层异常原样附到新异常中，防止请求 URL 上的凭证随堆栈输出。

## 查询应用，确认配置能配合工作

项目用 `GET /cgi-bin/agent/get` 查询当前凭证对应的应用。请求里同时携带 `access_token` 和 `agentid`；权限关系见[获取应用详情文档副本](https://qiyeweixin.apifox.cn/api-10061339)。

Spring Boot 入口配置了连接与读取超时，并在命令结束后关闭应用上下文：

<!-- example:start src/main/java/example/wecom/WeComDemoApplication.java -->

```java title="WeComDemoApplication.java"
package example.wecom;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@SpringBootApplication
public class WeComDemoApplication {
    public static void main(String[] args) {
        var context = SpringApplication.run(WeComDemoApplication.class, args);
        if (!(context instanceof WebServerApplicationContext)) context.close();
    }

    @Configuration(proxyBeanMethods = false)
    @Profile("!bot")
    @EnableConfigurationProperties(WeComProperties.class)
    static class ApplicationCredentials { }

    @Bean
    @Profile("!bot")
    WeComClient weComClient(WeComProperties properties) {
        var jdk = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        var factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofSeconds(30));
        RestClient http = RestClient.builder().baseUrl("https://qyapi.weixin.qq.com")
                .requestFactory(factory).build();
        return new WeComClient(http, properties, Clock.systemUTC());
    }

    @Bean
    @Profile("!bot")
    Notifications notifications(WeComClient client, WeComProperties properties) {
        return new Notifications(client, properties.agentId());
    }

    @Bean
    @Profile("!web & !bot")
    ApplicationRunner demo(WeComClient client, Notifications notifications, WeComProperties properties, Environment env) {
        return args -> {
            String action = env.getProperty("demo.action", "check");
            if ("directory".equals(action)) {
                long root = Long.parseLong(env.getRequiredProperty("demo.department-id"));
                var snapshot = new DirectorySnapshot(client, properties.corpId(), Clock.systemUTC())
                        .save(root, Path.of(env.getProperty("demo.snapshot", "./data/directory.json")));
                System.out.printf("快照完成：%d 个部门，%d 位成员%n", snapshot.departments().size(), snapshot.members().size());
                return;
            }
            if ("check".equals(action)) {
                JsonNode application = client.application();
                System.out.printf("应用可调用：%s（agentid=%d）%n",
                        application.path("name").asText(), application.path("agentid").asLong());
                return;
            }
            String users = env.getProperty("demo.to-user", "");
            JsonNode result = switch (action) {
                case "text" -> notifications.text(users, env.getProperty("demo.text", "日报已生成，请查收附件。"));
                case "card" -> notifications.card(users, "日报已生成", "请进入业务系统查看今日报表。",
                        URI.create(env.getRequiredProperty("demo.url")));
                case "file" -> notifications.file(users, Path.of(env.getRequiredProperty("demo.file")));
                case "image" -> notifications.image(users, Path.of(env.getRequiredProperty("demo.image")));
                default -> throw new IllegalArgumentException("demo.action 可选 check、text、card、file、image、directory");
            };
            System.out.println("接口已接受请求；msgid=" + result.path("msgid").asText("未返回"));
            checkRecipients(result);
        };
    }

    static void checkRecipients(JsonNode result) {
        for (String field : new String[]{"invaliduser", "invalidparty", "invalidtag", "unlicenseduser"}) {
            if (!result.path(field).asText("").isBlank()) {
                throw new IllegalStateException("存在未被接受的接收对象：" + field + "=" + result.path(field).asText());
            }
        }
    }
}
```

<!-- example:end -->

`Notifications` 是下一篇讲解的消息构造类，已经包含在下载项目中。先执行查询动作：

```bash
java -jar target/wecom-demo-1.0.0.jar --demo.action=check
```

配置正确时，最后会看到类似结果，应用名称和 ID 以自己的后台为准：

```text
应用可调用：业务通知（agentid=1000002）
```

这一步验证了当前运行环境能取得凭证，并能查询指定应用。它还没有验证某一位成员能否接收消息；成员可见范围和实际发送结果会在[消息推送与附件教程](../message-push/)中继续检查。

## 出错时沿调用顺序检查

| 现象 | 先检查什么 |
| --- | --- |
| 程序提示缺少配置 | 环境变量是否在启动程序的同一个终端或服务环境中设置；AgentId 是否为正整数 |
| 取不到凭证 | CorpID 与 Secret 是否属于同一企业、同一应用；应用是否启用；网络与企业可信 IP 是否符合要求 |
| 业务接口提示凭证无效 | 是否误用了其他应用的 token；是否依据有效期缓存；刷新后是否仍使用了旧值 |
| 能获取凭证但查不到应用 | AgentId 是否来自同一个自建应用；应用凭证和权限是否匹配 |
| 本机正常，部署后失败 | 部署环境的实际出口 IP、环境变量和网络访问策略是否与本机相同 |

保留错误码、发生时间、业务操作和经过脱敏的诊断信息，再对照[企业微信开发文档](https://developer.work.weixin.qq.com/document/path/91039)查询。确认应用名称和 AgentId 正确后，就可以把同一个客户端接到业务通知流程里。
