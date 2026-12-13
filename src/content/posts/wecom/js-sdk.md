---
title: 企业微信：在业务页面调用 JS-SDK
image: ./images/js-sdk-cover.webp
published: 2026-12-13
description: 使用 ww.register 配置企业微信页面能力，说明 jsapi_ticket 缓存、页面 URL 签名、扫码调用与客户端授权的关系。
tags: [企业微信, JavaScript, JS-SDK, 网页开发]
category: 企业微信
slug: wecom/js-sdk
series: 企业微信应用与消息推送
seriesOrder: 6
showLicense: false
---

成员已经登录业务页面，希望点击按钮扫描报表上的二维码。业务系统知道用户是谁，还需要为当前页面取得调用扫码能力的客户端授权。

[网页授权](../oauth-login/)处理业务登录；JS-SDK 处理网页调用客户端能力。前端能显示 userid，不代表已经具备扫码或其他接口权限。

## 先配置页面与应用条件

在对应应用后台完成可信域名与域名归属验证，确认页面通过企业持有的 HTTPS 地址访问。再核对目标接口要求的应用权限、进入页面的方式与客户端支持。

| 项目 | 需要确认的内容 |
| --- | --- |
| 当前页面 | 实际访问的完整 URL，包含查询参数 |
| 业务登录 | 服务端能够确认用户与资源权限 |
| JS-SDK 接口 | 只声明当前页面需要使用的接口 |
| 签名服务 | 使用正确票据，为允许的页面生成签名 |
| 客户端 | 版本、操作系统与接口支持情况 |

SDK 的注册方式与接口定义见[官方 npm 包说明](https://www.npmjs.com/package/@wecom/jssdk?activeTab=code)。使用时固定经过验证的版本，按自己的发布流程更新。

## 分清四类凭证

| 内容 | 所在位置 | 用途 |
| --- | --- | --- |
| 业务会话 | 浏览器与业务服务端 | 识别当前登录用户 |
| access_token | 业务服务端 | 调用服务端接口、获取票据 |
| jsapi_ticket | 业务服务端 | 为页面生成企业身份签名 |
| 页面签名 | 业务服务端返回给当前页面 | 供客户端校验本次页面配置 |

浏览器只取得所需的公开标识与签名结果，不取得 Secret、access_token 或 jsapi_ticket。票据缓存与 HTTP 响应缓存也不同：服务端可以复用尚未过期的票据，包含用户或签名信息的响应应按业务要求控制缓存。

## 获取企业票据并缓存

```http
GET https://qyapi.weixin.qq.com/cgi-bin/get_jsapi_ticket?access_token=ACCESS_TOKEN
```

检查 `errcode` 后读取 `ticket` 与 `expires_in`，依据实际期限提前刷新。票据应按企业和凭证用途隔离，多实例服务还需要协调共享缓存与刷新。

企业票据与应用票据用途不同。要求应用身份的能力可能需要 `ticket/get?type=agent_config` 对应票据；不能把任意票据放入同一签名过程，便认为所有接口都已授权。

## 为当前 URL 生成签名

按固定字段顺序拼接：

```text
jsapi_ticket=TICKET&noncestr=NONCE&timestamp=TIMESTAMP&url=PAGE_URL
```

对这段字符串按 UTF-8 编码计算 SHA-1，得到小写十六进制签名。签名处理规则可核对[JS-SDK 签名说明](https://github.com/peixin/js-sdk-signature/blob/master/doc/wecom-js-sdk-signature.md)。

| 字段 | 处理要求 |
| --- | --- |
| `jsapi_ticket` | 使用当前身份和用途对应的有效票据 |
| `noncestr` | 服务端生成的随机字符串 |
| `timestamp` | 秒级时间戳，不能直接使用毫秒值 |
| `url` | 当前完整页面 URL，去掉 `#` 及后面的片段，保留查询参数 |

这里的拼接顺序与回调四个字符串排序不是同一规则。URL 不应被随意截断、重排查询参数或重复编码，否则客户端与服务端计算的内容可能不同。

签名服务接收页面 URL 时，应检查来源、端口、路径及调用者权限。不要把服务变成可以为任意域名或任意页面签名的公开入口。

返回给 SDK 的签名对象包含：

```json
{
  "timestamp": 1797120000,
  "nonceStr": "NONCE",
  "signature": "SIGNATURE"
}
```

时间戳与随机串应使用本次计算的值，与签名成套返回。

## 注册所需接口

页面可以通过包管理器引入 SDK，也可以使用固定版本的全局入口：

```html
<script src="https://unpkg.com/@wecom/jssdk@2.4.4"></script>
```

全局入口提供 `ww`。注册时，`corpId` 来自应用配置，`getPageSignature` 由业务代码连接服务端签名接口：

```javascript
ww.register({
  corpId,
  jsApiList: ["scanQRCode"],
  getConfigSignature: getPageSignature,
});
```

`getPageSignature(url)` 应使用 SDK 提供的当前 URL，请求业务服务端生成签名，并返回含 `timestamp`、`nonceStr`、`signature` 的对象或 Promise。服务端继续检查用户会话及允许签名的 URL。

需要应用身份签名时，再按 SDK 与目标接口文档补充相应配置。自建应用的普通扫码能力、通讯录选择和客户联系工具栏，不能共用一套未经核对的权限假设。

## 用户点击后调用扫码

在按钮点击处理函数中调用：

```javascript
const result = await ww.scanQRCode({
  needResult: 1,
  scanType: ["qrCode", "barCode"],
});
```

`needResult: 1` 表示把识别结果返回给网页，结果从 `result.resultStr` 读取。页面需要处理成功、取消、客户端不支持和授权失败等情况，避免用户连续点击引发多个操作。

扫码内容属于外部输入。展示字符串时使用文本方式；如果扫码结果用于查询报表或执行业务，服务端仍要验证内容格式与资源权限。

## 按链路定位故障

| 现象 | 排查顺序 |
| --- | --- |
| 签名失败 | SDK 提交的 URL、查询参数、片段处理、票据用途与时间戳单位 |
| 签名服务拒绝请求 | 业务登录、Cookie、允许的来源和路径 |
| 配置通过但接口无权限 | 对应 API 的应用权限、身份类型和入口条件 |
| 普通浏览器无法扫码 | 是否处于支持该能力的企业微信客户端 |
| 页面跳转后调用失败 | 新旧页面 URL、重新配置时机与客户端规定 |

接口配置完成、扫码成功与业务操作成功是三个结果。联调时分别检查，才能知道问题发生在页面签名、客户端能力还是业务服务。
