---
title: 企业微信：通过网页授权登录业务系统
image: ./images/oauth-login-cover.webp
published: 2026-12-13
description: 从企业微信打开业务页面，通过一次性 code 换取成员身份，校验 state、关联本地账号并建立服务端会话。
tags: [企业微信, Java, Spring Boot, OAuth, 身份认证]
category: 企业微信
slug: wecom/oauth-login
series: 企业微信应用与消息推送
seriesOrder: 3
showLicense: false
---

同事收到日报卡片，点击后打开了业务页面，但页面还不知道访问者是谁。把成员账号放进 URL 并不能解决登录问题：任何人都可以修改这个参数。

网页授权的作用，是让企业微信给业务服务端一份短期、一次性的授权码，再由服务端向平台确认访问者身份。业务系统收到成员 ID 后，还需要关联自己的账号和权限。

这篇使用 **Java 17+、Spring Boot 3.5.16**，实现企业微信客户端内的网页授权。示例从 `snsapi_base` 获取基础成员身份，不读取手机、邮箱等敏感资料。适用流程可对照[网页授权接入说明](https://openwecom.com/skills/enterprise/wecom-auth.html)，身份响应也可核对[公开接口文档副本](https://github.com/wxkingstar/doc-hub-mcp/blob/main/wecom/001-%E4%BC%81%E4%B8%9A%E5%86%85%E9%83%A8%E5%BC%80%E5%8F%91/002-%E6%9C%8D%E5%8A%A1%E7%AB%AFAPI/005-%E8%BA%AB%E4%BB%BD%E9%AA%8C%E8%AF%81/002-%E4%BC%81%E4%B8%9A%E5%BE%AE%E4%BF%A1Web%E7%99%BB%E5%BD%95/003-%E8%8E%B7%E5%8F%96%E7%94%A8%E6%88%B7%E7%99%BB%E5%BD%95%E8%BA%AB%E4%BB%BD.md)。

## 跑通一次授权需要哪些条件

先按[应用接入教程](../application/)准备自建应用、应用凭证、可信 IP 和一位测试成员，再准备一个由企业持有、已经完成后台要求的域名验证的 HTTPS 站点。以下用 `https://reports.example.com` 表示它，实际操作时替换成自己的地址。

| 配置 | 本例取值与作用 |
| --- | --- |
| 应用可信域名 | 按后台要求登记业务域名并完成归属验证，使授权回跳地址与该应用匹配 |
| 应用主页或卡片入口 | `https://reports.example.com/login/start` |
| 授权回跳 | `https://reports.example.com/login/callback`，由服务端固定生成 |
| 本地演示账号 | 通过 `WECOM_LOGIN_USER` 明确指定一位已获业务访问权的测试成员 |
| HTTPS 入口 | 由反向代理提供；Java 默认只监听 `127.0.0.1:8080` |

这套示例验证企业微信内打开 H5 的场景。桌面浏览器扫码登录属于另一种入口，不能把扫码组件的配置与下面的授权 URL 混用。

## 浏览器和服务端怎样配合

```mermaid
sequenceDiagram
    participant Browser as 企业微信内网页
    participant App as 业务服务端
    participant WeCom as 企业微信
    Browser->>App: GET /login/start
    App-->>Browser: 保存随机 state，跳转授权地址
    Browser->>WeCom: 请求成员授权
    WeCom-->>Browser: 回跳 code 与 state
    Browser->>App: GET /login/callback
    App->>App: 消费并校验 state
    App->>WeCom: 用应用 access_token 和 code 换身份
    WeCom-->>App: 返回 userid 或非成员标识
    App->>App: 匹配本地账号，更新会话 ID
    App-->>Browser: 建立业务会话，跳转干净页面
```

`code` 只能使用一次，未使用时也有短期有效期；示例另外给自己生成的 `state` 设置五分钟期限。两者职责不同：前者由平台换取身份，后者把回调绑定到发起授权的浏览器会话。

## 启动完整 Web 示例

下载[完整项目](/lueurs-sous-la-pluie/examples/wecom/wecom-demo.zip)，解压后在 `wecom-demo` 中构建：

```bash
mvn clean verify
```

应用基础配置仍使用 `WECOM_CORP_ID`、`WECOM_AGENT_ID`、`WECOM_SECRET`。在 **PowerShell 7** 中，补充网页配置：

```powershell
$env:WECOM_PUBLIC_ORIGIN = "https://reports.example.com"
$env:WECOM_LOGIN_USER = "替换为本地演示账号对应的userid"
java -jar target/wecom-demo-1.0.0.jar --spring.profiles.active=web
```

完整的反向代理配置见项目的 `deploy/nginx.conf`，部署步骤见[上线与排障](../deployment/)。保持浏览器访问公开 HTTPS 地址，反向代理再将请求转给 Java 回环端口。

Web 配置如下：

<!-- example:start src/main/resources/application-web.yml -->

```yaml title="application-web.yml"
spring:
  main:
    web-application-type: servlet
server:
  address: 127.0.0.1
  port: 8080
  forward-headers-strategy: none
  servlet:
    session:
      timeout: 30m
      cookie:
        http-only: true
        secure: true
        same-site: lax
demo:
  web:
    public-origin: ${WECOM_PUBLIC_ORIGIN:}
    member-id: ${WECOM_LOGIN_USER:}
```

<!-- example:end -->

`Secure` 会话 Cookie 需要 HTTPS。`HttpOnly` 阻止页面脚本直接读取 Cookie，`SameSite=Lax` 配合本例顶层 GET 回跳。默认命令行模式仍可运行前两篇的动作；只有显式选择 `web` 才启动 HTTP 服务。

## 固定公开地址与账号映射

以下配置对象检查公开地址，避免把入站请求中的任意 Host 当成授权回跳地址。示例只允许一个来源，不把前端提交的 `returnUrl` 拼到登录成功后的跳转里。

<!-- example:start src/main/java/example/wecom/web/WebSettings.java -->

```java title="WebSettings.java"
package example.wecom.web;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("demo.web")
public record WebSettings(URI publicOrigin, String memberId) {
    public WebSettings {
        if (publicOrigin == null || !"https".equalsIgnoreCase(publicOrigin.getScheme())
                || publicOrigin.getHost() == null || publicOrigin.getUserInfo() != null
                || publicOrigin.getRawQuery() != null || publicOrigin.getRawFragment() != null
                || !(publicOrigin.getRawPath().isEmpty() || "/".equals(publicOrigin.getRawPath()))) {
            throw new IllegalArgumentException("WECOM_PUBLIC_ORIGIN 必须是无路径、查询和凭证的 HTTPS 来源");
        }
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("请设置作为本地演示账号的 WECOM_LOGIN_USER");
        }
    }

    public URI callback() { return publicOrigin.resolve("/login/callback"); }
}
```

<!-- example:end -->

`WECOM_LOGIN_USER` 是一个最小的本地账号映射。生产系统应使用“企业 ID + userid”关联本地用户表，并检查账号状态、角色与具体资源权限。平台返回企业成员身份，并不自动代表这个成员能查看所有日报。

## 生成、校验并消费 state

这是项目的完整登录服务：

<!-- example:start src/main/java/example/wecom/web/OAuthLogin.java -->

```java title="OAuthLogin.java"
package example.wecom.web;

import example.wecom.WeComClient;
import example.wecom.WeComProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

public final class OAuthLogin {
    public record MemberSession(String corpId, String userid) { }
    private record Pending(String state, Instant createdAt) { }
    private static final String PENDING = OAuthLogin.class.getName() + ".pending";
    private static final String MEMBER = OAuthLogin.class.getName() + ".member";
    private final WeComClient client;
    private final WeComProperties properties;
    private final WebSettings settings;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public OAuthLogin(WeComClient client, WeComProperties properties, WebSettings settings, Clock clock) {
        this.client = client;
        this.properties = properties;
        this.settings = settings;
        this.clock = clock;
    }

    public URI start(HttpSession session) {
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        String state = HexFormat.of().formatHex(bytes);
        session.setAttribute(PENDING, new Pending(state, clock.instant()));
        return UriComponentsBuilder.fromUriString("https://open.weixin.qq.com/connect/oauth2/authorize")
                .queryParam("appid", "{corpId}").queryParam("redirect_uri", "{callback}")
                .queryParam("response_type", "code").queryParam("scope", "snsapi_base")
                .queryParam("state", state).queryParam("agentid", properties.agentId())
                .fragment("wechat_redirect").encode().buildAndExpand(properties.corpId(), settings.callback()).toUri();
    }

    public MemberSession finish(HttpServletRequest request, String state, String code) {
        HttpSession session = request.getSession(false);
        if (session == null || state == null || code == null || code.isBlank() || code.length() > 512) {
            throw rejected();
        }
        Pending pending;
        synchronized (session) {
            pending = (Pending) session.getAttribute(PENDING);
            session.removeAttribute(PENDING); // 消费一次，即便后续换票失败也需重新授权。
        }
        if (pending == null || clock.instant().isAfter(pending.createdAt().plusSeconds(300))
                || clock.instant().isBefore(pending.createdAt())
                || !MessageDigest.isEqual(pending.state().getBytes(StandardCharsets.US_ASCII),
                                         state.getBytes(StandardCharsets.US_ASCII))) throw rejected();
        String userid = client.identity(code).path("userid").asText("");
        // 明确映射到一个本地演示账号；企业身份验证成功并不自动拥有业务权限。
        if (!settings.memberId().equalsIgnoreCase(userid)) throw rejected();
        var member = new MemberSession(properties.corpId(), userid);
        request.changeSessionId();
        session.setAttribute(MEMBER, member);
        return member;
    }

    public static MemberSession requireMember(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute(MEMBER) instanceof MemberSession member)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先从企业微信完成登录");
        }
        return member;
    }

    private static ResponseStatusException rejected() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "登录校验失败，请重新发起授权");
    }
}
```

<!-- example:end -->

关注三个边界：

1. `state` 由安全随机数生成，保存在服务端会话中；回调必须带着同一会话 Cookie。
2. 校验时先消费待处理状态，再验证期限和内容；同一状态无法重复用于换票。换票失败后，重新从登录入口发起授权。
3. 只有平台返回的 `userid` 匹配本地演示账号后，才轮换会话 ID 并写入登录状态，减少会话固定风险。

本例每个浏览器会话只保存一个待处理授权。连续打开两个登录页时，后一次会替换前一次状态，前一个回调需要重新开始。多实例部署时，需要共享会话与账号数据，单机内存会话不能跨节点验证。

## 用正确的接口读取身份

客户端发送的是：

```http
GET https://qyapi.weixin.qq.com/cgi-bin/auth/getuserinfo?access_token=ACCESS_TOKEN&code=CODE
```

当前接口用小写 `userid` 表示成员身份。旧 `/cgi-bin/user/getuserinfo` 示例经常使用大写 `UserId`；复制旧字段名会让成功响应被误判成空身份。响应应按实际调用的接口定义解析。

非企业成员可能返回 `openid` 等标识。本例只接受映射好的内部成员，缺少 `userid` 时终止登录；它不会把外部联系人的标识自动创建为内部业务账号。

HTTP 控制器只负责跳转和输出已登录身份：

<!-- example:start src/main/java/example/wecom/web/LoginController.java -->

```java title="LoginController.java"
package example.wecom.web;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("web")
public class LoginController {
    private final OAuthLogin login;
    public LoginController(OAuthLogin login) { this.login = login; }

    @GetMapping("/login/start")
    ResponseEntity<Void> start(HttpServletRequest request) {
        return ResponseEntity.status(302).location(login.start(request.getSession()))
                .cacheControl(CacheControl.noStore()).build();
    }

    @GetMapping("/login/callback")
    ResponseEntity<Void> callback(HttpServletRequest request, @RequestParam String state, @RequestParam String code) {
        login.finish(request, state, code);
        return ResponseEntity.status(303).location(URI.create("/sdk-demo.html"))
                .cacheControl(CacheControl.noStore()).build();
    }

    @GetMapping("/api/me")
    ResponseEntity<OAuthLogin.MemberSession> me(HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(OAuthLogin.requireMember(request));
    }

    @GetMapping("/healthz")
    String health() { return "ok"; }
}
```

<!-- example:end -->

登录成功后使用 303 跳转到 `/sdk-demo.html`，使后续页面地址不再携带 `code` 和 `state`。`/api/me` 返回业务会话里的企业与成员标识，不返回平台凭证。

## 怎样确认结果

在企业微信里打开 `https://reports.example.com/login/start`。完成回跳后，页面会显示当前 `userid`；访问 `/api/me` 可得到类似结果：

```json
{
  "corpId": "ww示例企业ID",
  "userid": "测试成员账号"
}
```

这些值以自己的企业和成员为准。未登录访问 `/api/me` 应返回 HTTP 401；重放已经消费的回调、使用错误 `state`，或使用未映射成员登录，都应被拒绝。

| 现象 | 排查顺序 |
| --- | --- |
| 授权页提示域名不匹配 | 检查该应用的可信域名、公开来源配置和回跳 URL 是否一致 |
| 回跳后提示登录校验失败 | 检查 Cookie 是否随回跳提交、是否使用 HTTPS、状态是否超时或已被另一个登录页替换 |
| 平台返回无效 code | 重新发起授权，不重复使用地址栏中的旧 code |
| 身份接口成功但本地拒绝 | 核对实际 `userid`、本地映射和账号权限；不要仅为了通过演示放开全部成员 |
| 本机正常，多节点失败 | 核对会话共享、同一会话的路由和各实例配置 |

下载项目的模拟测试覆盖状态期限、错误状态、重复回调、非成员、本地账号映射和会话 ID 轮换。它不替代真实企业域名与客户端的授权联调。
