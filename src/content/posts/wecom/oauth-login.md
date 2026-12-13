---
title: 企业微信：通过网页授权登录业务系统
image: ./images/oauth-login-cover.webp
published: 2026-12-13
description: 从企业微信打开业务页面，通过一次性 code 换取成员身份，校验 state、关联本地账号并建立服务端会话。
tags: [企业微信, OAuth, 身份认证, 会话]
category: 企业微信
slug: wecom/oauth-login
series: 企业微信应用与消息推送
seriesOrder: 3
showLicense: false
---

成员点击日报卡片后，业务系统需要知道访问者是谁。直接在链接里放 `userid` 不能完成身份验证，因为这个参数可以被修改。

网页授权让企业微信先发出短期、一次性的 code，再由业务服务端向平台换取身份。取得成员标识后，还需要关联业务账号和权限，才能建立业务系统自己的登录会话。

## 配置授权入口与回跳地址

先准备[自建应用](../application/)及应用凭证，再按后台要求配置可信域名并完成归属验证。授权回跳地址必须属于应用允许的业务域名。

| 项目 | 配置要点 |
| --- | --- |
| 应用主页或卡片入口 | 指向业务服务端发起授权的地址 |
| 授权回跳 | 由服务端固定配置，使用公开 HTTPS 地址 |
| 应用身份 | 使用对应企业的 CorpID，按入口要求提供 AgentId |
| 业务账号 | 明确成员与本地账号的映射及访问权限 |
| 会话 | 使用服务端认可的会话机制，配置安全 Cookie |

这里讨论企业微信客户端内打开 H5 的授权。桌面浏览器的扫码登录是另一种入口，需要按对应流程单独接入。接入条件可核对[网页授权说明](https://openwecom.com/skills/enterprise/wecom-auth.html)。

## 授权过程怎样流转

```mermaid
sequenceDiagram
    participant Browser as 企业微信内网页
    participant App as 业务服务端
    participant WeCom as 企业微信
    Browser->>App: 请求登录
    App-->>Browser: 保存随机 state，跳转授权地址
    Browser->>WeCom: 请求授权
    WeCom-->>Browser: 回跳 code 与 state
    Browser->>App: 提交回跳参数
    App->>App: 校验并消费 state
    App->>WeCom: access_token 与 code 换身份
    WeCom-->>App: 成员或非成员身份
    App->>App: 关联账号与权限，更新会话 ID
    App-->>Browser: 建立业务会话，跳转业务页面
```

`code` 用来向平台换取身份，`state` 用来确认回跳属于当前浏览器发起的授权请求。两者不能互相代替。

## 构造授权地址

```text
https://open.weixin.qq.com/connect/oauth2/authorize?appid=CORP_ID&redirect_uri=ENCODED_CALLBACK_URL&response_type=code&scope=snsapi_base&state=RANDOM_STATE&agentid=AGENT_ID#wechat_redirect
```

| 参数 | 含义 |
| --- | --- |
| `appid` | 企业 CorpID |
| `redirect_uri` | 完整回跳 URL，作为参数值做 URL 编码 |
| `response_type` | 固定为 `code` |
| `scope` | 基础身份使用 `snsapi_base`，其他范围按资料需求与权限选择 |
| `state` | 服务端生成、绑定当前浏览器会话的随机值 |
| `agentid` | 对应自建应用的 AgentId，按授权入口要求填写 |

回跳地址由服务端配置确定，不要直接信任请求里的 Host 或任意 `returnUrl`。业务若支持登录后返回指定页面，应限制允许的来源和路径。

生成 state 后，在服务端记录它所属的会话、创建时间和消费状态。回跳时先检查状态匹配与期限，再进行换票；已使用的 state 不能再次使用。

## 用 code 换取成员身份

当前身份接口为：

```http
GET https://qyapi.weixin.qq.com/cgi-bin/auth/getuserinfo?access_token=ACCESS_TOKEN&code=CODE
```

内部成员身份使用小写 `userid` 字段。响应字段可核对[身份接口文档副本](https://github.com/wxkingstar/doc-hub-mcp/blob/main/wecom/001-%E4%BC%81%E4%B8%9A%E5%86%85%E9%83%A8%E5%BC%80%E5%8F%91/002-%E6%9C%8D%E5%8A%A1%E7%AB%AFAPI/005-%E8%BA%AB%E4%BB%BD%E9%AA%8C%E8%AF%81/002-%E4%BC%81%E4%B8%9A%E5%BE%AE%E4%BF%A1Web%E7%99%BB%E5%BD%95/003-%E8%8E%B7%E5%8F%96%E7%94%A8%E6%88%B7%E7%99%BB%E5%BD%95%E8%BA%AB%E4%BB%BD.md)。

```json
{
  "errcode": 0,
  "errmsg": "ok",
  "userid": "USER_ID"
}
```

旧 `/cgi-bin/user/getuserinfo` 的字段写法不同，不要沿用大写 `UserId` 去解析当前接口。也不要仅凭 HTTP 200 就认定换取身份成功，应检查 `errcode` 和实际身份字段。

授权 code 只能使用一次，并有短期有效期。换票失败后，不应长期保存 code 反复使用；需要时重新发起授权。

## 把平台身份关联到业务账号

平台确认了成员身份，业务系统仍需完成自己的判断：

1. 按企业与成员标识查找业务账号。
2. 检查账号状态和当前业务的访问权限。
3. 对非成员身份、未绑定账号或无权限账号，返回明确结果。
4. 通过验证后创建或更新会话，并更换登录前的会话 ID。
5. 跳转到不含 code、state 的业务页面。

如果平台返回的是非成员身份或 OpenId，不应自动授予内部员工权限。多企业服务也不能只按 `userid` 全局匹配账号，必须包含企业维度。

会话 Cookie 应按部署场景配置 `Secure`、`HttpOnly` 和适当的 `SameSite`。授权完成后，业务接口每次仍要检查会话及资源权限；前端展示一个成员账号，并不能替代服务端鉴权。

## 按失败阶段排查

| 现象 | 检查点 |
| --- | --- |
| 授权页提示域名不匹配 | 应用可信域名、回跳域名与归属验证 |
| 回跳后 state 错误 | Cookie、浏览器会话、状态期限与重复消费 |
| 换身份失败 | 应用凭证、code 是否已使用或过期、实际接口路径 |
| 换身份成功却没有 userid | 身份类型、字段大小写及成员是否属于企业 |
| 登录成功却无业务权限 | 本地账号映射、状态和资源授权 |
| 多节点间歇性登录失败 | 共享会话、回跳落点与状态消费协调 |

网页授权解决业务登录。[JS-SDK](../js-sdk/)则处理页面调用扫码等客户端能力时的授权，两条链路需要分别配置和检查。
