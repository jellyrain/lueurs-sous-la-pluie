---
title: 企业微信：在业务页面调用 JS-SDK
image: ./images/js-sdk-cover.webp
published: 2026-12-13
description: 用新版 ww.register 接入企业微信扫码能力，在服务端缓存 jsapi_ticket、校验页面 URL 并生成签名，区分业务登录与客户端授权。
tags: [企业微信, JavaScript, Java, Spring Boot, JS-SDK]
category: 企业微信
slug: wecom/js-sdk
series: 企业微信应用与消息推送
seriesOrder: 6
showLicense: false
---

同事已经登录日报页面，希望点击按钮扫描纸质报表上的二维码。网页里的按钮可以写出来，但扫码能力属于企业微信客户端，需要先声明调用的接口，再由可信页面取得客户端授权。

业务登录和 JS-SDK 授权处理的是不同问题。前者让服务端知道用户是谁，后者让当前页面具备某些客户端能力。把 `userid` 放进页面、调用一次 `ww.register()`，都不能代替业务接口的权限校验。

这篇使用 **Java 17+、Spring Boot 3.5.16，以及固定版本 `@wecom/jssdk` 2.4.4**。新版 SDK 的注册方式、签名回调和 Promise 接口可核对[官方发布的 npm 包说明](https://www.npmjs.com/package/@wecom/jssdk?activeTab=code)。

## 从一个明确的页面和动作开始

下载[完整项目](/lueurs-sous-la-pluie/examples/wecom/wecom-demo.zip)，按[网页授权登录](../oauth-login/)配置企业应用、可信域名与 HTTPS 入口。示例页面固定为：

```text
https://reports.example.com/sdk-demo.html
```

页面只演示一个主动动作：用户点击“扫描报表上的二维码”，客户端扫码后把结果显示在页面上。它不会把扫码内容直接当作可信的业务 ID 去执行操作；接入真实报表时，服务端还要验证内容格式和资源访问权限。

配置好 `WECOM_PUBLIC_ORIGIN`、`WECOM_LOGIN_USER` 和应用基础凭证后运行：

```bash
mvn clean verify
java -jar target/wecom-demo-1.0.0.jar --spring.profiles.active=web
```

从企业微信里打开 `/login/start` 完成登录，成功后会进入扫码示例页。Java 监听回环地址，浏览器通过自己的 HTTPS 域名访问。

## 四类凭证分别放在哪里

| 数据 | 作用 | 示例放置位置 |
| --- | --- | --- |
| 应用 Secret | 换取 access_token | 服务端运行环境 |
| access_token | 调用企业微信服务端 API | 服务端缓存 |
| jsapi_ticket | 生成客户端授权签名 | 服务端缓存 |
| timestamp、nonceStr、signature | 交给 SDK 验证当前页面 | 签名接口响应与前端 |

企业 ID 可以作为注册配置给前端，Secret、access_token 和 ticket 则不需要离开服务端。不要为了省去签名接口，把 ticket 写进 JavaScript，再在浏览器里计算签名。

## 先取得票据，再签名当前 URL

本例使用企业身份的扫码能力，由应用 access_token 取得企业 `jsapi_ticket`：

```http
GET https://qyapi.weixin.qq.com/cgi-bin/get_jsapi_ticket?access_token=ACCESS_TOKEN
```

按照返回的 `expires_in` 缓存，不要每次页面调用都重新取票据。签名正文按固定顺序拼接：

```text
jsapi_ticket=TICKET&noncestr=NONCE&timestamp=SECONDS&url=PAGE_URL
```

对它计算 SHA-1，输出小写十六进制。相关流程可对照[票据与签名说明](https://github.com/peixin/js-sdk-signature/blob/master/doc/wecom-js-sdk-signature.md)。时间戳用秒，参与签名的随机串与返回给 SDK 的 `nonceStr` 必须一致。

| 页面地址的一部分 | 是否参与签名 |
| --- | --- |
| 协议、主机、端口、路径 | 参与，必须与客户端当前页面一致 |
| `?report=42` 等查询参数 | 参与，并保留实际编码形式 |
| `#details` 等片段 | 不参与 |

参数通过 HTTP 传给服务端时需要 URL 编码，但服务端拼接签名原文时，不应再对整条页面 URL 额外编码一次。

## 服务端限制签名范围

示例只为配置的 HTTPS 来源和 `/sdk-demo.html` 签名，不接受任意外部地址。它还要求调用签名接口的浏览器已经完成业务登录。

<!-- example:start src/main/java/example/wecom/web/JsSdkSignatures.java -->

```java title="JsSdkSignatures.java"
package example.wecom.web;

import example.wecom.WeComClient;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

public final class JsSdkSignatures {
    public record Signature(long timestamp, String nonceStr, String signature) { }
    private final WeComClient client;
    private final WebSettings settings;
    private final Clock clock;
    private String ticket;
    private Instant refreshAt = Instant.MIN;

    public JsSdkSignatures(WeComClient client, WebSettings settings, Clock clock) {
        this.client = client;
        this.settings = settings;
        this.clock = clock;
    }

    public Signature sign(String submittedUrl) {
        if (submittedUrl == null || submittedUrl.length() > 4096) throw new IllegalArgumentException("页面 URL 无效");
        String url = submittedUrl.split("#", 2)[0];
        URI target = URI.create(url);
        URI origin = settings.publicOrigin();
        if (!"https".equalsIgnoreCase(target.getScheme()) || target.getHost() == null
                || !target.getHost().equalsIgnoreCase(origin.getHost()) || port(target) != port(origin)
                || target.getUserInfo() != null || !"/sdk-demo.html".equals(target.getRawPath())) {
            throw new IllegalArgumentException("只为本站 /sdk-demo.html 签名");
        }
        String nonce = UUID.randomUUID().toString().replace("-", "");
        return calculate(getTicket(), nonce, clock.instant().getEpochSecond(), url);
    }

    private synchronized String getTicket() {
        Instant started = clock.instant();
        if (ticket != null && started.isBefore(refreshAt)) return ticket;
        var body = client.corpTicket();
        String fresh = body.path("ticket").asText("");
        long ttl = body.path("expires_in").asLong(0);
        if (fresh.isBlank() || ttl <= 0) throw new IllegalStateException("jsapi_ticket 响应无效");
        ticket = fresh;
        refreshAt = started.plusSeconds(ttl - Math.min(60, ttl / 10));
        return ticket;
    }

    public static Signature calculate(String ticket, String nonce, long timestamp, String url) {
        String canonical = "jsapi_ticket=" + ticket + "&noncestr=" + nonce
                + "&timestamp=" + timestamp + "&url=" + url;
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1").digest(canonical.getBytes(StandardCharsets.UTF_8));
            return new Signature(timestamp, nonce, HexFormat.of().formatHex(hash));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("运行环境缺少 SHA-1");
        }
    }

    private static int port(URI uri) { return uri.getPort() == -1 ? 443 : uri.getPort(); }
}
```

<!-- example:end -->

服务端保留查询参数、去掉片段后计算签名，同时检查来源、端口、凭证信息和路径。切换为多页面应用时，应显式维护允许的页面范围，而不是直接放开所有来源。

当前 ticket 缓存在单个服务实例里；多个实例应按企业、应用及票据用途共享缓存并协调刷新。企业票据和用于应用身份的票据也应分开维护，不能因为都叫 ticket 就混用。

签名接口和公开注册配置如下：

<!-- example:start src/main/java/example/wecom/web/JsSdkController.java -->

```java title="JsSdkController.java"
package example.wecom.web;

import example.wecom.WeComProperties;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("web")
public class JsSdkController {
    private final JsSdkSignatures signatures;
    private final WeComProperties properties;
    public JsSdkController(JsSdkSignatures signatures, WeComProperties properties) {
        this.signatures = signatures;
        this.properties = properties;
    }

    @GetMapping("/api/jssdk/config")
    ResponseEntity<Map<String, Object>> config(HttpServletRequest request) {
        OAuthLogin.requireMember(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("corpId", properties.corpId(), "agentId", properties.agentId()));
    }

    @GetMapping("/api/jssdk/signature")
    ResponseEntity<JsSdkSignatures.Signature> sign(HttpServletRequest request, @RequestParam String url) {
        OAuthLogin.requireMember(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(signatures.sign(url));
    }
}
```

<!-- example:end -->

`Cache-Control: no-store` 用来避免浏览器或中间缓存重复使用接口响应；服务端对平台 ticket 的缓存仍然存在，两层缓存的职责不同。

## 完整前端：用户点击后才扫码

页面固定引用一个 SDK 版本，便于复现。生产也可以把经过审查的固定版本随前端资源一起托管，并按自己的发布流程更新。

<!-- example:start src/main/resources/static/sdk-demo.html -->

```html title="sdk-demo.html"
<!doctype html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>日报工具：企业微信扫码示例</title>
  <script defer src="https://unpkg.com/@wecom/jssdk@2.4.4"></script>
  <script defer src="/sdk-demo.js"></script>
</head>
<body>
  <main>
    <h1>日报工具</h1>
    <p><a href="/login/start">从企业微信登录</a></p>
    <p id="status" role="status">正在检查登录和客户端配置……</p>
    <button id="scan" type="button" disabled>扫描报表上的二维码</button>
    <pre id="result"></pre>
  </main>
</body>
</html>
```

<!-- example:end -->

对应脚本：

<!-- example:start src/main/resources/static/sdk-demo.js -->

```javascript title="sdk-demo.js"
async function json(url) {
	const response = await fetch(url, {
		credentials: "same-origin",
		cache: "no-store",
	});
	if (!response.ok)
		throw new Error(
			`请求失败（HTTP ${response.status}），请重新登录或检查配置。`,
		);
	return response.json();
}

async function start() {
	const status = document.querySelector("#status");
	const scan = document.querySelector("#scan");
	try {
		const member = await json("/api/me");
		const config = await json("/api/jssdk/config");
		const ww = globalThis.ww;
		if (!ww) throw new Error("未能载入企业微信 SDK，请检查网络。");
		ww.register({
			corpId: config.corpId,
			jsApiList: ["scanQRCode"],
			async getConfigSignature(url) {
				return json(
					`/api/jssdk/signature?url=${encodeURIComponent(url.split("#")[0])}`,
				);
			},
			onConfigFail() {
				status.textContent = "客户端授权失败，请核对可信域名和当前页面 URL。";
			},
		});
		status.textContent = `已登录：${member.userid}。请在企业微信中点击扫码。`;
		scan.disabled = false;
		scan.addEventListener("click", async () => {
			scan.disabled = true;
			try {
				const result = await ww.scanQRCode({
					needResult: 1,
					scanType: ["qrCode", "barCode"],
				});
				document.querySelector("#result").textContent =
					result.resultStr ?? "未返回扫码结果";
			} catch {
				status.textContent =
					"扫码未完成，请检查客户端支持、授权状态或是否取消操作。";
			} finally {
				scan.disabled = false;
			}
		});
	} catch (error) {
		status.textContent = error.message;
	}
}
start();
```

<!-- example:end -->

`ww.register()` 声明接口和签名回调，SDK 会在需要时完成配置流程。按钮点击才发起扫码调用；扫码结果通过 `textContent` 展示，避免把结果字符串直接当作 HTML 插入页面。

`getConfigSignature(url)` 接收 SDK 提供的页面 URL，本例据此向服务端要签名。不要只拿服务器配置中的首页地址去签所有子页面，否则页面跳转或查询参数变化后容易出现签名不一致。

## 哪些情况还需要应用身份

本例演示自建应用里的标准扫码能力，只提供企业签名回调。接入通讯录选择、客户联系或特定聊天入口等能力时，还要核对目标 API 的应用权限、入口条件和客户端支持，按 SDK 与接口文档配置应用身份签名。

| 场景 | 需要另外确认的条件 |
| --- | --- |
| 当前扫码示例 | 企业可信页面、企业票据签名、客户端支持与用户操作 |
| 要求应用身份的 API | 对应应用票据、AgentId、签名回调及该接口权限 |
| 客户联系或聊天工具栏 | 应用授权、成员权限和实际进入页面的上下文 |
| 第三方应用 | 服务商授权与该 SDK 版本规定的注册流程 |

应用票据通常来自 `ticket/get?type=agent_config`，企业票据来自 `get_jsapi_ticket`。签名算法相近，但票据用途不同。一个扫码示例成功，不能证明其他所有接口也已获得权限。

## 看结果，而不只看注册代码执行了

真实联调时，在企业微信内完成登录，点击扫码按钮，对准一个测试二维码。成功后页面应显示 `resultStr`。取消扫码、客户端不支持或授权失败时，页面应保持可理解的失败提示。

| 现象 | 排查顺序 |
| --- | --- |
| 签名失败 | 比较 SDK 提交的 URL、片段处理、查询参数、nonce、秒级时间戳与票据用途 |
| 签名接口返回 401 | 先完成业务登录；检查 HTTPS、Cookie 和代理配置 |
| 服务端拒绝页面 URL | 检查公开来源、端口和允许路径，确认没有误用其他页面地址 |
| 客户端提示无权限 | 核对具体 API 的权限、身份类型与入口，而不是反复刷新 access_token |
| 普通浏览器无法扫码 | 确认在目标企业微信客户端内测试，并检查 API 支持情况 |

项目包含固定签名向量、URL 范围、ticket 缓存和未登录访问的 Java 测试；`node --test src/test/js/sdk-demo.test.mjs` 还验证前端请求顺序、片段处理和点击后才调用扫码。模拟测试没有打开真实摄像头，也不代表已通过真实客户端授权联调。
