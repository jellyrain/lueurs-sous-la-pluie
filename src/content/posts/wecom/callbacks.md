---
title: 企业微信：接收消息与事件回调
image: ./images/callbacks-cover.webp
published: 2026-12-13
description: 配置企业微信应用回调，验证地址与签名，严格解密消息并校验企业、应用身份，用持久化收件箱处理重复投递。
tags: [企业微信, Java, Spring Boot, Webhook, 消息处理]
category: 企业微信
slug: wecom/callbacks
series: 企业微信应用与消息推送
seriesOrder: 4
showLicense: false
---

应用可以主动发日报，也可以接收成员发来的消息和进入应用等事件。此时企业微信会主动请求你的服务器，服务端需要确认请求可信，再把消息交给后续业务。

“能解出一段 XML”还不够。签名、填充、消息长度、接收企业和目标应用都需要检查；同一消息也可能因为重试送达多次。

这篇用 **Java 17+、Spring Boot 3.5.16 与 H2 文件数据库**实现一个可运行的接收入口。示例接收同一自建应用的消息与携带 `AgentID` 的应用事件，先持久化收件箱，再返回确认。协议可对照[接收消息与事件说明](https://wdk-docs.github.io/wework-docs/server/basic/message-push/receive-messages-and-events/)和[加解密方案](https://wdk-docs.github.io/wework-docs/appendix/encryption-and-decryption/)。

## 同一地址接住两类请求

| 请求 | 发生时机 | 示例返回 |
| --- | --- | --- |
| GET `/wecom/callback` | 管理员保存接收地址，平台验证 URL | `echostr` 验签并解密后的原文 |
| POST `/wecom/callback` | 平台推送消息或事件 | 消息验证、保存成功后返回纯文本 `success` |

GET 的返回值必须是解密后的内容，不能包装 JSON、加引号或擅自换成 `success`。POST 示例不构造被动回复，确认后由收件箱承接后续处理。其他业务回调或被动回复的响应形式，应按对应接口分别实现。

## 配置 Token 和 EncodingAESKey

下载[完整项目](/lueurs-sous-la-pluie/examples/wecom/wecom-demo.zip)，按[网页应用配置](../oauth-login/)准备应用凭证、公开 HTTPS 地址与 Web 模式。然后在该自建应用的接收消息配置中，取得或生成回调的 **Token** 和 **EncodingAESKey**。

| 名称 | 职责 |
| --- | --- |
| 应用 Secret | 服务端调用 API 时换取 access_token |
| 回调 Token | 参与回调消息签名计算 |
| EncodingAESKey | 解码后用于回调的 AES 加解密 |
| CorpID | 校验解密消息的接收企业 |
| AgentId | 校验收到的消息属于哪个应用 |

这些值不能互相替代。先让服务端具备对应配置并运行，再回到后台保存回调地址，平台才能立即完成验证。

PowerShell 7 示例：

```powershell
$env:WECOM_CALLBACK_TOKEN = Read-Host "输入回调 Token" -MaskInput
$env:WECOM_CALLBACK_AES_KEY = Read-Host "输入 43 位 EncodingAESKey" -MaskInput
$env:WECOM_INBOX_JDBC = "jdbc:h2:file:./data/callback-inbox"
mvn clean verify
java -jar target/wecom-demo-1.0.0.jar --spring.profiles.active=web,callback
```

后台 URL 填 `https://reports.example.com/wecom/callback`，其中域名替换为自己的公开地址。Java 仍监听回环端口，由[反向代理](../deployment/)提供外部 HTTPS 访问。不要在云端回调地址中填写开发电脑的 `127.0.0.1`。

## 消息为什么先验签，再解密

请求查询参数含 `msg_signature`、`timestamp`、`nonce`。GET 的密文在 `echostr` 中，POST 的密文在外层 XML 的 `Encrypt` 中。

签名按四个字符串的字典序排序、拼接，再计算 SHA-1：

```text
SHA1(sort(Token, timestamp, nonce, 密文))
```

这里的排序是协议定义，不是对完整查询字符串排序。请求参数由 Web 框架完成一次 URL 解码；不要再随意替换密文中的 `+` 或重复解码。

本例另检查请求时间与服务器相差不超过五分钟，降低旧请求被重放的机会。部署服务器需要正常校时。这个时间窗口是示例策略，和平台实际的投递、重试时序应一并验证。

## 严格检查解密结构

EncodingAESKey 补齐 Base64 填充后解码为 32 字节密钥；AES 使用 CBC 模式，IV 取密钥前 16 字节。协议的 PKCS#7 填充按 32 字节分组计算，需要显式去掉并逐字节校验。

去掉填充后的布局是：

```text
16 字节随机串 | 4 字节大端消息长度 | 消息正文 | 接收企业标识
```

完整实现如下：

<!-- example:start src/main/java/example/wecom/callback/CallbackCrypto.java -->

```java title="CallbackCrypto.java"
package example.wecom.callback;

import java.nio.ByteBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class CallbackCrypto {
    private final String token;
    private final byte[] key;
    private final byte[] corpId;
    private final Clock clock;

    public CallbackCrypto(String token, String encodingAesKey, String corpId, Clock clock) {
        if (token == null || token.isBlank() || encodingAesKey == null || encodingAesKey.length() != 43) {
            throw new IllegalArgumentException("请配置回调 Token 和 43 位 EncodingAESKey");
        }
        this.token = token;
        this.key = Base64.getDecoder().decode(encodingAesKey + "=");
        if (key.length != 32) throw new IllegalArgumentException("EncodingAESKey 必须解码为 32 字节");
        this.corpId = corpId.getBytes(StandardCharsets.UTF_8);
        this.clock = clock;
    }

    public String verifyAndDecrypt(String encrypted, String signature, String timestamp, String nonce) {
        try {
            if (encrypted == null || encrypted.length() > 1_048_576 || signature == null || signature.length() != 40
                    || nonce == null || nonce.isBlank() || nonce.length() > 256) throw new IllegalArgumentException();
            long time = Long.parseLong(timestamp);
            long now = clock.instant().getEpochSecond();
            if (time < now - 300 || time > now + 300) throw new IllegalArgumentException();
            String[] pieces = {token, timestamp, nonce, encrypted};
            Arrays.sort(pieces);
            byte[] digest = MessageDigest.getInstance("SHA-1")
                    .digest(String.join("", pieces).getBytes(StandardCharsets.UTF_8));
            if (!MessageDigest.isEqual(digest, HexFormat.of().parseHex(signature))) throw new IllegalArgumentException();
            byte[] ciphertext = Base64.getDecoder().decode(encrypted);
            if (ciphertext.length == 0 || ciphertext.length % 16 != 0) throw new IllegalArgumentException();
            var cipher = Cipher.getInstance("AES/CBC/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"), new IvParameterSpec(key, 0, 16));
            byte[] padded = cipher.doFinal(ciphertext);
            int padding = padded[padded.length - 1] & 255;
            if (padding < 1 || padding > 32 || padding > padded.length) throw new IllegalArgumentException();
            for (int index = padded.length - padding; index < padded.length; index++) {
                if ((padded[index] & 255) != padding) throw new IllegalArgumentException();
            }
            int end = padded.length - padding;
            if (end < 20) throw new IllegalArgumentException();
            int length = ByteBuffer.wrap(padded, 16, 4).getInt();
            if (length < 0 || length > end - 20) throw new IllegalArgumentException();
            byte[] receiver = Arrays.copyOfRange(padded, 20 + length, end);
            if (!MessageDigest.isEqual(corpId, receiver)) throw new IllegalArgumentException();
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(padded, 20, length)).toString();
        } catch (Exception exception) {
            throw new IllegalArgumentException("回调签名、时间或密文校验失败");
        }
    }
}
```

<!-- example:end -->

| 检查 | 防止什么问题 |
| --- | --- |
| 密文字节数非零且为 AES 块长度的倍数 | 把截断或无效数据交给解密器 |
| 每个填充字节都与填充长度一致 | 只看最后一个字节造成错误解包 |
| 消息长度位于明文边界内 | 越界截取或把尾部身份混入正文 |
| 尾部企业标识一致 | 错误企业的消息进入当前处理流程 |
| 正文是有效 UTF-8 | 静默替换损坏字符，影响后续解析 |

这段代码用于展示协议边界，并随项目提供独立 Node.js 生成的固定密文样例。生产采用官方加解密库时，也应保留同样的签名、身份与失败处理测试。

## XML 只按消息字段解析

外部 XML 需要禁止 DTD、外部实体与外部 Schema。示例也只读根元素下的直接子字段，并拒绝同名字段重复出现：

<!-- example:start src/main/java/example/wecom/callback/SafeXml.java -->

```java title="SafeXml.java"
package example.wecom.callback;

import java.io.StringReader;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

public final class SafeXml {
    private SafeXml() { }
    public static Document parse(String xml) {
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            var builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler() {
                @Override public void error(org.xml.sax.SAXParseException e) throws SAXException { throw e; }
                @Override public void fatalError(org.xml.sax.SAXParseException e) throws SAXException { throw e; }
            });
            Document document = builder.parse(new InputSource(new StringReader(xml)));
            if (!"xml".equals(document.getDocumentElement().getTagName())) throw new IllegalArgumentException();
            return document;
        } catch (Exception exception) {
            throw new IllegalArgumentException("回调 XML 无效");
        }
    }

    public static String field(Document document, String name) {
        String value = null;
        var children = document.getDocumentElement().getChildNodes();
        for (int index = 0; index < children.getLength(); index++) {
            if (children.item(index) instanceof Element element && name.equals(element.getTagName())) {
                if (value != null) throw new IllegalArgumentException("回调包含重复字段");
                value = element.getTextContent();
            }
        }
        return value == null ? "" : value;
    }
}
```

<!-- example:end -->

解析器出错时返回固定诊断，不把原消息正文或底层解析异常原样写入日志。消息里可能有成员账号和业务内容，保存与访问都应遵循业务的数据权限。

## 先保存，再确认接收

平台的回调需要快速响应；耗时的报表生成、远程调用和通知发送应放到后续任务中。本例接收时只做验证和数据库写入。

```mermaid
flowchart TB
    A[接收请求] --> B[验签与解密]
    B --> C[核对企业与应用]
    C --> D[提交收件箱记录]
    D --> E[返回 success]
    D -. 保存失败 .-> F[返回 503]
```

普通消息优先用 `MsgId` 构造去重身份；没有 `MsgId` 的事件使用完整明文摘要，识别相同内容的重投。后者不声称能区分所有语义相近的事件，具体业务仍应使用自己的幂等键。

收件箱把企业、应用和消息身份的摘要设为主键。数据库唯一约束处理并发重复投递，已经持久化的重复消息可以直接确认：

<!-- example:start src/main/java/example/wecom/callback/CallbackInbox.java -->

```java title="CallbackInbox.java"
package example.wecom.callback;

import java.sql.DriverManager;
import java.sql.SQLException;

public final class CallbackInbox {
    private final String jdbcUrl;
    public CallbackInbox(String jdbcUrl) throws SQLException {
        this.jdbcUrl = jdbcUrl;
        try (var connection = DriverManager.getConnection(jdbcUrl, "sa", "");
             var statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS callback_inbox ("
                    + "event_key VARCHAR(64) PRIMARY KEY, payload CLOB NOT NULL, "
                    + "status VARCHAR(16) DEFAULT 'pending' NOT NULL, "
                    + "received_at TIMESTAMP WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP NOT NULL)");
        }
    }

    public boolean accept(String key, String payload) throws SQLException {
        try (var connection = DriverManager.getConnection(jdbcUrl, "sa", "");
             var statement = connection.prepareStatement("INSERT INTO callback_inbox(event_key, payload) VALUES (?, ?)")) {
            statement.setString(1, key);
            statement.setString(2, payload);
            statement.executeUpdate(); // 自动提交成功后，HTTP 层才确认接收。
            return true;
        } catch (SQLException exception) {
            if ("23505".equals(exception.getSQLState())) return false;
            throw exception;
        }
    }

    public long pendingCount() throws SQLException {
        try (var connection = DriverManager.getConnection(jdbcUrl, "sa", "");
             var statement = connection.createStatement();
             var result = statement.executeQuery("SELECT COUNT(*) FROM callback_inbox WHERE status='pending'")) {
            result.next();
            return result.getLong(1);
        }
    }
}
```

<!-- example:end -->

`pending` 表示已经收下，业务尚未完成。示例到可靠接收为止，不会自动生成日报或发通知。接入业务消费者后，应在业务操作成功时更新状态，并给失败记录保留重试次数和诊断信息。

H2 文件数据库适合这个单实例演示。多实例服务应使用共享数据库或可靠队列，并将去重记录与接收状态放在可协调的持久化存储中。

## 完整回调控制器

<!-- example:start src/main/java/example/wecom/callback/CallbackController.java -->

```java title="CallbackController.java"
package example.wecom.callback;

import example.wecom.WeComProperties;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile("web & callback")
public class CallbackController {
    private final CallbackCrypto crypto;
    private final CallbackInbox inbox;
    private final WeComProperties properties;
    public CallbackController(CallbackCrypto crypto, CallbackInbox inbox, WeComProperties properties) {
        this.crypto = crypto;
        this.inbox = inbox;
        this.properties = properties;
    }

    @GetMapping(value = "/wecom/callback", produces = MediaType.TEXT_PLAIN_VALUE)
    String verify(@RequestParam String msg_signature, @RequestParam String timestamp,
                  @RequestParam String nonce, @RequestParam String echostr) {
        try { return crypto.verifyAndDecrypt(echostr, msg_signature, timestamp, nonce); }
        catch (IllegalArgumentException exception) { throw rejected(); }
    }

    @PostMapping(value = "/wecom/callback", produces = MediaType.TEXT_PLAIN_VALUE)
    String receive(HttpServletRequest request, @RequestParam String msg_signature,
                   @RequestParam String timestamp, @RequestParam String nonce) throws IOException {
        byte[] bytes = request.getInputStream().readNBytes(1_048_577);
        if (bytes.length > 1_048_576) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        String plain;
        String key;
        try {
            var envelope = SafeXml.parse(new String(bytes, StandardCharsets.UTF_8));
            plain = crypto.verifyAndDecrypt(SafeXml.field(envelope, "Encrypt"), msg_signature, timestamp, nonce);
            var message = SafeXml.parse(plain);
            if (!properties.corpId().equals(SafeXml.field(message, "ToUserName"))
                    || !Long.toString(properties.agentId()).equals(SafeXml.field(message, "AgentID"))) throw rejected();
            String id = SafeXml.field(message, "MsgId");
            String identity = id.isBlank() ? "event:" + plain : "message:" + id;
            key = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(
                    (properties.corpId() + ":" + properties.agentId() + ":" + identity).getBytes(StandardCharsets.UTF_8)));
        } catch (IllegalArgumentException exception) { throw rejected(); }
        catch (java.security.NoSuchAlgorithmException exception) { throw new IllegalStateException("缺少 SHA-256"); }
        try { inbox.accept(key, plain); }
        catch (java.sql.SQLException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "回调暂未保存，请稍后重试");
        }
        return "success";
    }

    private static ResponseStatusException rejected() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "回调校验失败");
    }
}
```

<!-- example:end -->

控制器限制请求体为 1 MiB，并在正文里再次校验 `ToUserName` 和 `AgentID`。因此，示例会拒绝缺少目标应用信息的其他事件格式；接通讯录变更、客户联系等独立事件时，先按对应文档明确来源和字段，再增加独立处理分支。

数据库保存失败时返回 503，平台可能重试，重复请求由唯一键处理。如果先返回成功、再尝试保存，进程在两步之间退出就可能丢消息。

## 验证与排障

先运行 `mvn test`，本地即可验证签名、AES 解密、错误企业、错误填充、错误长度、应用不匹配、重复投递和数据库写入失败等情况，不需要真实回调密钥。

真实联调时，在应用后台保存接收配置，确认 GET 验证通过；再让测试成员给应用发送一条消息，确认收件箱新增一条 `pending` 记录。文件数据库和原始消息应放在仅运行账号可访问的目录，并设置符合业务要求的保留周期。

| 现象 | 检查点 |
| --- | --- |
| URL 验证失败 | HTTPS 与网络可达性、同一套 Token/AESKey、GET 是否返回准确明文 |
| 持续签名失败 | 是否取对密文、是否重复 URL 解码、是否误用了应用 Secret |
| 解密后仍被拒绝 | 企业尾部标识、正文企业和目标 AgentID 是否一致 |
| 同一条消息到达多次 | 是否在时限内确认；去重是否由持久化唯一键保证 |
| 记录已保存但业务没执行 | 检查消费任务与 `pending` 积压，区分接收完成与业务完成 |

本地测试不等于平台端到端联调。公网路由、后台配置、实际事件格式和整条响应耗时，都需要用自己的测试应用确认。
