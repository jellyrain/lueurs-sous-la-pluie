---
title: 企业微信：推送业务消息与文件附件
image: ./images/message-push-cover.webp
published: 2026-12-12
description: 用 Java 和 Spring Boot 向企业成员发送文本、卡片与图片，完整演示 Excel、PDF 附件的上传、发送、结果检查及失败处理。
tags: [企业微信, Java, Spring Boot, 消息推送, 文件上传]
category: 企业微信
slug: wecom/message-push
series: 企业微信应用与消息推送
seriesOrder: 2
showLicense: false
---

日报已经生成，通知同事“报表好了”只是第一步。接收人还需要能打开业务页面，或直接收到 Excel、PDF 文件。文本、卡片、图片和文件消息的请求结构不同，其中图片与文件还要先上传素材。

这篇使用一个“日报通知”场景，逐一发送这些消息，并检查上传失败、部分成员不可接收和发送超时各该怎么处理。示例使用 **Java 17 及以上、Spring Boot 3.5.16**，发送对象是企业内部成员。

需要先按[创建应用并完成服务端接入](../application/)配置自建应用、测试成员、可信 IP，以及 `WECOM_CORP_ID`、`WECOM_SECRET`、`WECOM_AGENT_ID`、`WECOM_TO_USER` 四个环境变量。也可以直接下载[完整项目](/lueurs-sous-la-pluie/examples/wecom/wecom-demo.zip)，解压后在 `wecom-demo` 目录构建：

```bash
mvn clean verify
java -jar target/wecom-demo-1.0.0.jar --demo.action=check
```

下面的发送命令会向 `WECOM_TO_USER` 指定的真实成员发送消息。练习时把应用可见范围和接收人设为测试成员。项目随附的 `samples/report.xlsx`、`samples/report.pdf` 和 `samples/chart.png` 都是无私人数据的有效演示文件。

## 先选择消息形态

| 需求 | `msgtype` | 数据从哪里来 |
| --- | --- | --- |
| 告诉同事任务状态、提醒查看附件 | `text` | `text.content` 中的文字 |
| 用标题和摘要引导同事进入业务页面 | `textcard` | 标题、描述和业务 URL |
| 在会话里显示一张报表缩略图 | `image` | 先按 `type=image` 上传图片，再使用返回的 `media_id` |
| 让同事打开或下载 Excel、PDF 等文件 | `file` | 先按 `type=file` 上传文件，再使用返回的 `media_id` |

消息格式可对照[应用消息类型文档副本](https://qiyeweixin.apifox.cn/doc-1776833)。本文中的“附件推送”具体采用**文件消息**；文本说明和文件作为两条消息发送，各自有自己的返回结果。

## 确定发送人和接收人

自建应用统一调用下面的消息接口，凭证由上一篇的客户端取得：

```http
POST https://qyapi.weixin.qq.com/cgi-bin/message/send?access_token=ACCESS_TOKEN
Content-Type: application/json
```

每条消息需要 `agentid` 和 `msgtype`，并通过 `touser`、`toparty`、`totag` 中至少一项指定目标。以下只用 `touser`，接收人填写成员账号 `userid`，多个账号用竖线分隔，例如 `zhangsan|lisi`。接收人需要处于应用可见范围内；接口也可能返回部分接收对象不可用的信息，见[发送应用消息文档副本](https://qiyeweixin.apifox.cn/api-10061348)。

下载项目会检查成员列表，拒绝空账号和 `@all`，让每次演示的接收对象保持明确。业务里要按部门或标签发送时，再根据发送范围构造对应字段。

## 发送一条文本通知

文本消息的请求体可以这样构造。这里的 AgentId 和成员账号仍是示例值：

```json
{
  "touser": "zhangsan",
  "agentid": 1000002,
  "msgtype": "text",
  "text": {
    "content": "日报已生成，请查收附件。"
  },
  "enable_duplicate_check": 1,
  "duplicate_check_interval": 1800
}
```

运行项目里的对应动作：

```bash
java -jar target/wecom-demo-1.0.0.jar --demo.action=text
```

也可以替换文字，将包含空格的整个参数放在引号里：

```bash
java -jar target/wecom-demo-1.0.0.jar --demo.action=text "--demo.text=今日订单已核对完成，请查收日报。"
```

文本长度按 **UTF-8 字节数**计算。示例主动拒绝超过 2048 字节的文本，避免平台截断后丢失关键信息。Java 中使用 `content.getBytes(StandardCharsets.UTF_8).length` 检查，比 `content.length()` 更符合接口的长度单位。

## 用卡片链接到业务页面

如果同事需要查看实时数据，发送一张卡片可以把标题、摘要和入口放在一起：

```json
{
  "touser": "zhangsan",
  "agentid": 1000002,
  "msgtype": "textcard",
  "textcard": {
    "title": "日报已生成",
    "description": "请进入业务系统查看今日报表。",
    "url": "https://example.com/reports/42",
    "btntxt": "查看报表"
  }
}
```

把下面的占位 URL 换成自己的业务页面，再执行：

```bash
java -jar target/wecom-demo-1.0.0.jar --demo.action=card --demo.url=https://example.com/reports/42
```

示例按接口字段分别检查标题、描述和 URL 的字节长度，并要求一个绝对 HTTPS 地址。卡片里的链接只是业务入口，页面仍需要检查当前用户是否能查看这份报表。需要企业微信网页授权登录时，应另外实现授权流程，不能把应用的 Secret 或 access_token 拼进链接。

## 附件推送分为上传和发送

本地路径只在当前服务器上有意义。企业微信需要先收到文件，返回一个可引用的 `media_id`，之后的消息体再引用它：

```mermaid
sequenceDiagram
    participant Service as 业务服务端
    participant API as 企业微信 API
    participant Member as 测试成员
    Service->>API: 上传文件，type=file，表单字段 media
    API-->>Service: 返回 media_id
    Service->>API: 发送 file 消息，引用 media_id
    API-->>Service: 返回错误码和接收对象结果
    API-->>Member: 投递文件消息
```

这里使用的是 **`/cgi-bin/media/upload` 上传临时素材**。客户联系的 `/cgi-bin/media/upload_attachment` 有自己的使用场景和权限；不要因为接口名里有“附件”就替换成它。相关约束可分别对照[临时素材上传文档副本](https://s.apifox.cn/apidoc/docs-site/406014/api-10061360)与[客户联系附件资源文档副本](https://s.apifox.cn/apidoc/docs-site/406014/api-10061612)。

### 第一步：上传文件

请求形式是：

```http
POST https://qyapi.weixin.qq.com/cgi-bin/media/upload?access_token=ACCESS_TOKEN&type=file
Content-Type: multipart/form-data; boundary=由HTTP客户端生成
```

上传部分的**字段名必须是 `media`**。文件本身以二进制放进表单，`filename` 决定文件消息显示的文件名。请求中要保留文件名、长度和内容类型等信息；整个 multipart 请求的边界和编码交给 HTTP 客户端生成。

上一篇完整客户端里的 `upload()` 使用 Spring 的 `FileSystemResource` 表达文件，用 `HttpEntity` 携带文件部分的头，再放入 `LinkedMultiValueMap<String, Object>`。关键请求是：

```java
var parts = new LinkedMultiValueMap<String, Object>();
parts.add("media", new HttpEntity<>(new FileSystemResource(file), headers));

JsonNode body = authenticated(token -> http.post().uri(uri -> uri.path("/cgi-bin/media/upload")
        .queryParam("access_token", "{token}").queryParam("type", type).build(token))
        .contentType(MediaType.MULTIPART_FORM_DATA).body(parts).retrieve().body(JsonNode.class));
return requiredText(body, "media_id");
```

这是 `WeComClient.upload()` 的节选，方法的大小检查、文件名处理和错误处理都包含在[完整项目](/lueurs-sous-la-pluie/examples/wecom/wecom-demo.zip)中。Spring 的文件部分处理方式可对照 [RestClient multipart 说明](https://docs.spring.io/spring-framework/reference/integration/rest-clients.html#rest-restclient-multipart)。

### 第二步：引用 media_id 发送文件

上传成功的响应会包含类似字段，实际 ID 由平台生成：

```json
{
  "type": "file",
  "media_id": "MEDIA_ID_FROM_UPLOAD",
  "created_at": "1797033600"
}
```

临时素材的 `media_id` 有三天有效期，不能长期写死。示例在发送前上传文件，紧接着使用这次返回的 ID。持久化上传结果的业务，需要同时记录素材类型、创建时间和文件版本，过期后重新上传。

文件消息体使用 `msgtype=file`，并把 ID 放在 `file.media_id`：

```json
{
  "touser": "zhangsan",
  "agentid": 1000002,
  "msgtype": "file",
  "file": {
    "media_id": "MEDIA_ID_FROM_UPLOAD"
  },
  "enable_duplicate_check": 1,
  "duplicate_check_interval": 1800
}
```

执行 Excel 与 PDF 的推送示例，每条命令各发送一个文件：

```bash
java -jar target/wecom-demo-1.0.0.jar --demo.action=file --demo.file=./samples/report.xlsx
java -jar target/wecom-demo-1.0.0.jar --demo.action=file --demo.file=./samples/report.pdf
```

业务生成报表后，把同一个方法的文件路径参数换成生成结果即可。例如目录或文件名中有空格时：

```bash
java -jar target/wecom-demo-1.0.0.jar --demo.action=file "--demo.file=./daily reports/日报.pdf"
```

程序会检查路径是否可读、是否为普通文件，以及大小是否符合本地阈值。这个命令会先上传文件，再向测试成员发送文件消息；上传失败时不会进入发送步骤。

### 文件大小与类型怎样检查

| 示例接受的上传类型 | 本地检查 | 消息中的引用 |
| --- | --- | --- |
| `file` | 大于 5 字节，不超过 20,000,000 字节 | `file.media_id` |
| `image` | 大于 5 字节，不超过 2,000,000 字节，扩展名为 PNG 或 JPEG | `image.media_id` |

普通文件采用 20 MB 的保守字节阈值，图片在示例里主动限制为 2 MB。**这里是示例的本地限制**；平台接受的格式和最大体积会调整，部署前应核对[正式素材接口文档](https://developer.work.weixin.qq.com/document/path/90253)。扩展名检查也不能证明文件内容有效，实际内容仍需通过平台校验。

不要把超大的文件截断后上传，也不要只改扩展名。需要推送更大的报表时，可以发送带权限控制的业务下载链接，让文件继续由业务系统管理。

## 图片消息使用图片素材

在会话中展示图表时，将图片按 `type=image` 上传，再构造 `msgtype=image` 的消息。对应动作是：

```bash
java -jar target/wecom-demo-1.0.0.jar --demo.action=image --demo.image=./samples/chart.png
```

图片上传得到的 ID 放入 `image.media_id`；按 `type=file` 上传的图片则按普通文件处理。应让上传类型与消息类型配套，不能只把 JSON 字段名从 `file` 改成 `image`。

## 把四种发送方式封装成业务方法

下面是项目中的完整 `Notifications` 类。业务代码只传接收成员、文字、链接或文件路径，凭证与 HTTP 传输由 `WeComClient` 处理。

<!-- example:start src/main/java/example/wecom/Notifications.java -->

```java title="Notifications.java"
package example.wecom;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Notifications {
    private final WeComClient client;
    private final long agentId;

    public Notifications(WeComClient client, long agentId) {
        this.client = client;
        this.agentId = agentId;
    }

    public JsonNode text(String users, String content) {
        checkBytes(content, 2048, "文本内容");
        return client.send(message(users, "text", Map.of("content", content)));
    }

    public JsonNode card(String users, String title, String description, URI url) {
        checkBytes(title, 128, "卡片标题");
        checkBytes(description, 512, "卡片描述");
        checkBytes(url.toString(), 2048, "卡片链接");
        if (!"https".equalsIgnoreCase(url.getScheme()) || url.getHost() == null
                || url.getUserInfo() != null) {
            throw new IllegalArgumentException("示例卡片链接需为不含凭证的绝对 HTTPS URL");
        }
        return client.send(message(users, "textcard", Map.of(
                "title", title, "description", description, "url", url.toString(), "btntxt", "查看报表")));
    }

    public JsonNode file(String users, Path file) throws IOException {
        checkUsers(users);
        String mediaId = client.upload(file, "file");
        return client.send(message(users, "file", Map.of("media_id", mediaId)));
    }

    public JsonNode image(String users, Path image) throws IOException {
        checkUsers(users);
        String mediaId = client.upload(image, "image");
        return client.send(message(users, "image", Map.of("media_id", mediaId)));
    }

    private Map<String, Object> message(String users, String type, Object content) {
        checkUsers(users);
        var message = new LinkedHashMap<String, Object>();
        message.put("touser", users);
        message.put("agentid", agentId);
        message.put("msgtype", type);
        message.put(type, content);
        message.put("enable_duplicate_check", 1);
        message.put("duplicate_check_interval", 1800);
        return message;
    }

    private static void checkUsers(String users) {
        if (users == null || users.isBlank()) {
            throw new IllegalArgumentException("请设置 WECOM_TO_USER");
        }
        String[] ids = users.split("\\|", -1);
        if (ids.length > 1000) {
            throw new IllegalArgumentException("单次最多指定 1000 个成员 ID");
        }
        for (String id : ids) {
            if (id.isBlank() || "@all".equalsIgnoreCase(id) || id.chars().anyMatch(Character::isWhitespace)) {
                throw new IllegalArgumentException("请使用明确的成员 ID，用 | 分隔；示例不接受 @all");
            }
        }
    }

    private static void checkBytes(String value, int limit, String name) {
        if (value == null || value.isBlank() || value.getBytes(StandardCharsets.UTF_8).length > limit) {
            throw new IllegalArgumentException(name + "不能为空，且 UTF-8 长度不能超过 " + limit + " 字节");
        }
    }
}
```

<!-- example:end -->

在常驻 Spring Boot 业务服务中，可以注入这个对象，在文件生成完成后调用：

```java
JsonNode result = notifications.file("zhangsan", generatedReportPath);
// 继续检查 result 中的接收对象结果，并持久化本次任务状态。
```

文字通知与文件发送是两个独立操作。如果先发送文字，再发送文件，需要分别记录两次结果，才能处理“文字已接受、附件失败”的情况。

## 检查平台返回结果

只检查 HTTP 200 或 `errcode=0` 还不够。下面这个响应表示请求被接受，但 `missing-user` 没有被接受为有效接收人：

```json
{
  "errcode": 0,
  "errmsg": "ok",
  "invaliduser": "missing-user",
  "invalidparty": "",
  "invalidtag": "",
  "unlicenseduser": "",
  "msgid": "MSG_ID_FROM_PLATFORM"
}
```

项目会检查 `invaliduser`、`invalidparty`、`invalidtag`、`unlicenseduser`。任一非空都会报告失败；其余已经被接受的成员仍可能收到消息。因此补发时应针对失败范围处理，避免把整批成员一遍遍重发。

| 结果 | 如何理解 | 下一步 |
| --- | --- | --- |
| HTTP 请求失败或超时 | 无法仅凭这个结果确认是否已经执行 | 标记结果待核对，结合业务状态决定是否重发 |
| 平台返回非零 `errcode` | 业务请求被拒绝 | 按错误码处理凭证、权限、素材或频率问题 |
| `errcode=0`，但接收对象错误字段非空 | 存在部分接收对象未被接受 | 记录失败范围，核对账号与应用可见范围 |
| `errcode=0`，接收对象错误字段为空 | 平台接受了本次请求 | 保存业务任务、目标、文件版本与返回的消息 ID |

平台接受请求也不代表成员已读。需要人工确认的业务，应在业务页面保留确认动作和处理状态。

## 重试与去重放在业务任务里考虑

示例启用了 1800 秒的重复消息检查，平台会对时间窗口内相同请求 JSON 做去重。这有助于减少重复通知，但不能代替业务任务状态：重新上传文件后 `media_id` 可能变化，重新生成的消息就未必与上次相同。

实际日报任务可以使用“报表日期 + 文件版本 + 接收对象 + 消息类型”作为唯一键，记录生成、上传、发送待核对、平台已接受和明确失败等状态。遇到限频时排队并退避；遇到超时先保留待核对状态。通知应在报表已经生成、业务事务已经提交后执行。

下载项目的模拟接口测试覆盖凭证缓存、失效后的重试上限、multipart 二进制内容与中文文件名、四种消息、部分接收人失败，以及网络故障不自动重发。它验证代码的请求与处理逻辑；应用权限、服务器出口和客户端实际收件效果，需要用自己的测试成员完成最后一轮联调。

需要让同事点击通知后进入系统，可以继续阅读[网页授权登录](../oauth-login/)；接收应用消息与进入应用事件则见[消息回调](../callbacks/)。
