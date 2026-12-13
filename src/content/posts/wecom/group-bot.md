---
title: 企业微信：用群机器人推送通知与文件
image: ./images/group-bot-cover.webp
published: 2026-12-13
description: 为企业微信群配置消息推送，使用独立 Webhook 发送文本、Markdown 和文件，说明机器人素材、频率控制与发送结果的边界。
tags: [企业微信, Java, Spring Boot, Webhook, 群机器人]
category: 企业微信
slug: wecom/group-bot
series: 企业微信应用与消息推送
seriesOrder: 7
showLicense: false
---

日报需要同时通知项目组，构建失败也希望在值班群里提醒。接收对象已经是一个群时，可以为群配置消息推送，使用该入口对应的 Webhook 发送通知。

本文沿用“群机器人”这一常见叫法。当前客户端也可能把入口称为“消息推送”，具体名称和可用范围以群设置为准。它与[自建应用向成员推送消息](../message-push/)使用不同凭证、接口和素材范围。

示例使用 **Java 17+、Spring Boot 3.5.16**，完整演示文本、Markdown，以及先上传再推送 Excel/PDF 文件。协议可对照[消息推送配置文档副本](https://github.com/KevinShiCN/WxWorkAPI/blob/main/docs/%E6%9C%8D%E5%8A%A1%E7%AB%AFAPI/%E6%B6%88%E6%81%AF%E6%8E%A5%E6%94%B6%E4%B8%8E%E5%8F%91%E9%80%81/%E6%B6%88%E6%81%AF%E6%8E%A8%E9%80%81%EF%BC%88%E5%8E%9F%E2%80%9C%E7%BE%A4%E6%9C%BA%E5%99%A8%E4%BA%BA%E2%80%9D%EF%BC%89/%E6%B6%88%E6%81%AF%E6%8E%A8%E9%80%81%E9%85%8D%E7%BD%AE%E8%AF%B4%E6%98%8E.md)。

## 为测试群创建推送入口

先在企业微信的测试群里打开群设置，找到消息推送或添加机器人的入口，创建“日报通知”，复制生成的 Webhook。能否添加与群类型、管理权限等条件有关；如果没有入口，先让群管理员确认该群是否支持。

地址形式类似：

```text
https://qyapi.weixin.qq.com/cgi-bin/webhook/send?key=此处是推送凭证
```

这个地址携带调用凭证。示例只从运行环境读取 `key`，请求主机和接口路径由程序固定，避免在业务代码中到处传递完整地址。

| 项目 | 自建应用消息 | 群消息推送 |
| --- | --- | --- |
| 凭证 | CorpID、Secret 换取 access_token | 该推送入口的 Webhook key |
| 发送接口 | `/cgi-bin/message/send` | `/cgi-bin/webhook/send` |
| 接收范围 | 请求指定成员、部门或标签，并受应用权限约束 | 该入口配置的群 |
| 文件上传 | 应用临时素材接口 | `/cgi-bin/webhook/upload_media` |
| 请求字段 | 有 AgentId、接收对象等 | 按 Webhook 消息格式构造 |

因此，群推送模式不要求先配置自建应用的 CorpID、Secret 和 AgentId。示例的 `bot` 模式也不会绑定这些应用凭证。

## 构建项目并设置推送凭证

下载[完整项目](/lueurs-sous-la-pluie/examples/wecom/wecom-demo.zip)，解压后构建：

```bash
mvn clean verify
```

在 **PowerShell 7** 中，把 Webhook 的 `key=` 后的值输入当前终端环境：

```powershell
$env:WECOM_BOT_KEY = Read-Host "输入测试群的 Webhook key" -MaskInput
```

下面的发送命令会向这个群真实投递消息。先使用单独的测试群，确认接收范围和样例文件，再接入值班或业务群。

## 发一条文本消息

请求体只描述消息类型和内容：

```json
{
  "msgtype": "text",
  "text": {
    "content": "测试环境：日报已生成。"
  }
}
```

运行：

```bash
java -jar target/wecom-demo-1.0.0.jar --spring.profiles.active=bot --demo.action=bot-text
```

成功后控制台会显示接口已接受请求。然后到测试群里确认收到消息；接口成功不等于每一位群成员都已经阅读。

## 用 Markdown 表达构建状态

例如，把“构建通过”和可点击的业务入口放在一条通知里：

```json
{
  "msgtype": "markdown",
  "markdown": {
    "content": "## 构建通过\n环境：测试\n[查看日报](https://reports.example.com/)"
  }
}
```

项目提供固定的日报 Markdown 演示：

```bash
java -jar target/wecom-demo-1.0.0.jar --spring.profiles.active=bot --demo.action=bot-markdown
```

普通 Markdown 消息使用平台支持的语法子集，不能假定完整网页 Markdown 都可原样显示。示例按文本 2048 字节、Markdown 4096 字节检查 UTF-8 内容，不把字符个数误当成字节数。

## 文件由该推送入口先上传

文件流程分两步：

```http
POST /cgi-bin/webhook/upload_media?key=WEBHOOK_KEY&type=file
POST /cgi-bin/webhook/send?key=WEBHOOK_KEY
```

第一步使用 `multipart/form-data`，文件部分名为 `media`，返回 `media_id`；第二步把它放进文件消息：

```json
{
  "msgtype": "file",
  "file": {
    "media_id": "本推送入口上传得到的ID"
  }
}
```

该素材 ID 有三天有效期，并且只能用于对应的消息推送入口。不要把另一个机器人的 ID，或自建应用临时素材的 ID 直接混进这里。

推送项目附带的 Excel 或 PDF，每条命令各发一个文件：

```bash
java -jar target/wecom-demo-1.0.0.jar --spring.profiles.active=bot --demo.action=bot-file --demo.file=./samples/report.xlsx
java -jar target/wecom-demo-1.0.0.jar --spring.profiles.active=bot --demo.action=bot-file --demo.file=./samples/report.pdf
```

示例只接受可读的普通文件，大小大于 5 字节且不超过保守的 20,000,000 字节阈值。超过体积时，改发经过权限控制的业务下载链接，或按业务要求拆分报表；不要截断原文件。

## 完整 Webhook 客户端

<!-- example:start src/main/java/example/wecom/bot/WebhookClient.java -->

```java title="WebhookClient.java"
package example.wecom.bot;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

public final class WebhookClient {
    private final RestClient http;
    private final String key;
    public WebhookClient(RestClient http, String key) {
        if (key == null || key.isBlank()) throw new IllegalArgumentException("请设置 WECOM_BOT_KEY");
        this.http = http;
        this.key = key;
    }

    public void text(String text) { sendText("text", text, 2048); }
    public void markdown(String text) { sendText("markdown", text, 4096); }
    private void sendText(String type, String text, int maximum) {
        if (text == null || text.isBlank() || text.getBytes(StandardCharsets.UTF_8).length > maximum) {
            throw new IllegalArgumentException("消息内容为空或超过 UTF-8 字节上限");
        }
        send(Map.of("msgtype", type, type, Map.of("content", text)));
    }

    public void file(Path file) throws IOException {
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) throw new IllegalArgumentException("文件不可读");
        long size = Files.size(file);
        if (size <= 5 || size > 20_000_000L) throw new IllegalArgumentException("文件需大于 5 字节且不超过 20 MB");
        var headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.formData().name("media").filename(file.getFileName().toString()).build());
        headers.set(HttpHeaders.CONTENT_DISPOSITION, headers.getFirst(HttpHeaders.CONTENT_DISPOSITION) + "; filelength=" + size);
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentLength(size);
        var parts = new LinkedMultiValueMap<String, Object>();
        parts.add("media", new HttpEntity<>(new FileSystemResource(file), headers));
        JsonNode body = request(() -> http.post().uri(uri -> uri.path("/cgi-bin/webhook/upload_media")
                .queryParam("key", "{key}").queryParam("type", "file").build(key))
                .contentType(MediaType.MULTIPART_FORM_DATA).body(parts).retrieve().body(JsonNode.class));
        String mediaId = body.path("media_id").asText("");
        if (mediaId.isBlank()) throw new IllegalStateException("上传未返回 media_id");
        send(Map.of("msgtype", "file", "file", Map.of("media_id", mediaId)));
    }

    private void send(Map<String, Object> body) {
        request(() -> http.post().uri(uri -> uri.path("/cgi-bin/webhook/send").queryParam("key", "{key}").build(key))
                .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class));
    }

    private static JsonNode request(java.util.function.Supplier<JsonNode> call) {
        try {
            JsonNode body = call.get();
            if (body == null || !body.isObject() || body.path("errcode").asInt(-1) != 0) {
                throw new IllegalStateException("群消息接口拒绝请求，errcode=" + (body == null ? -1 : body.path("errcode").asInt(-1)));
            }
            return body;
        } catch (RestClientException exception) {
            throw new IllegalStateException("群消息 HTTP 请求失败，未自动重试；请核对发送结果");
        }
    }
}
```

<!-- example:end -->

这个客户端不携带应用的 access_token、AgentId 或 `touser`。它在上传失败时停止，不继续构造文件消息；HTTP 异常也不会把含 key 的底层 URL 原样带到新异常中。

完整命令入口和超时配置如下：

<!-- example:start src/main/java/example/wecom/bot/BotConfiguration.java -->

```java title="BotConfiguration.java"
package example.wecom.bot;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@Profile("bot & !web")
public class BotConfiguration {
    @Bean
    ApplicationRunner bot(Environment env) {
        return args -> {
            var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
            factory.setReadTimeout(Duration.ofSeconds(30));
            var client = new WebhookClient(RestClient.builder().baseUrl("https://qyapi.weixin.qq.com")
                    .requestFactory(factory).build(), env.getProperty("demo.bot.key", ""));
            switch (env.getProperty("demo.action", "bot-text")) {
                case "bot-text" -> client.text(env.getProperty("demo.text", "测试环境：日报已生成。"));
                case "bot-markdown" -> client.markdown("## 日报已生成\n请查收本群的文件消息。");
                case "bot-file" -> client.file(Path.of(env.getProperty("demo.file", "./samples/report.xlsx")));
                default -> throw new IllegalArgumentException("bot 模式可选 bot-text、bot-markdown、bot-file");
            }
            System.out.println("群消息接口已接受请求；不代表群成员已读。");
        };
    }
}
```

<!-- example:end -->

## 控制频率，并把告警归并成可处理的信息

文档对每个推送入口有频率限制；当前常用上限为每分钟 20 条，部署时应再次核对正式配置说明。多个服务共用同一个 key 时，总量需要一起计算。

一条构建失败告警通常应包含系统、环境、发生时间和可访问的详情链接。相同错误持续出现时，按业务事件聚合、降噪并限制发送频率，比每次失败都发一条更容易处理。

| 结果 | 建议处理 |
| --- | --- |
| 接口明确提示限频 | 排队退避，合并相同事件，不立即循环重发 |
| 文件上传失败 | 保留原文件和任务状态，核对大小与返回码，不发送空 ID |
| 发送请求超时 | 标记结果待确认，结合业务事件键决定是否重试 |
| key 已泄漏 | 在群管理入口按产品能力重建或更换推送配置，并更新运行环境 |

Webhook 没有提供本例自建应用消息里的相同去重选项。业务应持久化稳定的事件键、文件版本和任务结果；重试时重新上传会产生新的素材引用，不能据此保证不会重复投递。

项目测试使用模拟接口验证 Webhook 路径与 key、Markdown 格式、文件上传引用、UTF-8 字节限制和限频时不自动重试。真实群类型、权限、投递与客户端展示效果，需要在测试群完成最后一轮确认。
