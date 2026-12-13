---
title: 企业微信：推送业务消息与文件附件
image: ./images/message-push-cover.webp
published: 2026-12-12
description: 向企业成员推送文本、卡片、图片与文件，说明 Excel、PDF 附件的上传、发送、接收对象检查与失败处理。
tags: [企业微信, 消息推送, 文件上传, API]
category: 企业微信
slug: wecom/message-push
series: 企业微信应用与消息推送
seriesOrder: 2
showLicense: false
---

日报生成后，文本可以说明结果，卡片可以引导成员打开业务页面，Excel、PDF 则应作为文件附件发送。文件推送需要两次接口调用：先上传取得素材 ID，再发送引用该 ID 的消息。

调用前先完成[自建应用接入](../application/)，准备有效的 access_token、同一应用的 AgentId，以及应用可见范围内的成员 `userid`。

## 选择消息类型与接收对象

| 业务内容 | `msgtype` | 主要字段 |
| --- | --- | --- |
| 简短通知 | `text` | `text.content` |
| 带标题和入口的通知 | `textcard` | `title`、`description`、`url` |
| 直接显示图片 | `image` | `image.media_id` |
| Excel、PDF 等附件 | `file` | `file.media_id` |

这些类型使用同一个应用消息发送入口：

```http
POST https://qyapi.weixin.qq.com/cgi-bin/message/send?access_token=ACCESS_TOKEN
Content-Type: application/json
```

接收范围可以用 `touser`、`toparty`、`totag` 表达。多个成员账号用 `|` 分隔；需要全员发送时，应先明确业务授权和影响范围。不要把显示姓名或手机号直接填进 `touser`。

请求字段与响应定义可对照[发送应用消息文档副本](https://qiyeweixin.apifox.cn/api-10061348)。

## 推送文本

```json
{
  "touser": "USER_ID_1|USER_ID_2",
  "msgtype": "text",
  "agentid": 1000002,
  "text": {
    "content": "今日日报已生成，请查收附件。"
  },
  "enable_duplicate_check": 1,
  "duplicate_check_interval": 1800
}
```

将 `agentid` 和成员账号替换为实际配置。文本长度限制按 UTF-8 字节数计算，中文字符不能按字符串长度简单折算；发送前按当前接口规定检查体积，避免内容被截断。

重复消息检查用于减少一定时间内的相同消息。它依据请求内容工作，不能替代业务任务的唯一键，也不能证明成员已经读过通知。

## 用卡片提供业务入口

```json
{
  "touser": "USER_ID",
  "msgtype": "textcard",
  "agentid": 1000002,
  "textcard": {
    "title": "日报已生成",
    "description": "请进入业务系统查看报表与处理记录。",
    "url": "https://reports.example.com/reports/42",
    "btntxt": "查看日报"
  }
}
```

卡片链接只是页面入口。业务服务仍需要确认访问者身份，并检查他是否有权查看这份报表。企业微信内的登录流程见[网页授权](../oauth-login/)。

Secret、access_token 和可长期使用的业务凭证，都不应拼进卡片 URL。链接被转发后，页面权限也应继续生效。

## 上传 Excel 或 PDF

上传临时文件使用 multipart 表单：

```http
POST https://qyapi.weixin.qq.com/cgi-bin/media/upload?access_token=ACCESS_TOKEN&type=file
Content-Type: multipart/form-data; boundary=由HTTP客户端生成
```

文件部分的字段名为 **`media`**，内容必须是文件原始字节，不能把本地路径或 Base64 字符串当作文件内容。通过 curl 上传业务生成的报表时：

```bash
curl --fail-with-body \
  -F "media=@${REPORT_PATH}" \
  "https://qyapi.weixin.qq.com/cgi-bin/media/upload?access_token=${WECOM_ACCESS_TOKEN}&type=file"
```

`REPORT_PATH` 指向实际的 Excel 或 PDF 文件，`WECOM_ACCESS_TOKEN` 由服务端凭证缓存取得。HTTP 客户端会生成 multipart boundary，不要再手写一个缺少 boundary 的 Content-Type 覆盖它。

成功响应会包含 `media_id`。需要同时检查 HTTP 状态和 JSON 中的 `errcode`；两者都成功后，才把素材 ID 交给发送步骤。素材参数可核对[上传临时素材文档副本](https://s.apifox.cn/apidoc/docs-site/406014/api-10061360)。

```mermaid
sequenceDiagram
    participant App as 业务服务端
    participant Media as 素材接口
    participant Message as 消息接口
    participant User as 企业成员
    App->>Media: multipart 上传文件，type=file
    Media-->>App: media_id
    App->>Message: file 消息引用 media_id
    Message-->>App: 接受结果与接收对象状态
    Message->>User: 展示文件消息
```

## 发送文件消息

```json
{
  "touser": "USER_ID",
  "msgtype": "file",
  "agentid": 1000002,
  "file": {
    "media_id": "MEDIA_ID_FROM_UPLOAD"
  }
}
```

这里必须使用本次应用素材上传返回的 ID。Excel 和 PDF 都按 `type=file` 上传，再按 `msgtype=file` 发送；改变文件扩展名不会改变内容格式，也不能绕过平台校验。

临时素材通常只有三天有效期。业务如果缓存上传结果，应记录创建时间、素材类型和文件版本，过期后重新上传。文件大小与格式按当前[正式素材接口说明](https://developer.work.weixin.qq.com/document/path/90253)检查。

超出接口限制的大文件，可以改为带权限控制的业务下载链接；不要截断报表后继续作为完整附件发送。

## 图片消息与文件消息分开处理

希望图片在会话中直接显示时，上传参数用 `type=image`，再把返回 ID 放入图片消息：

```json
{
  "touser": "USER_ID",
  "msgtype": "image",
  "agentid": 1000002,
  "image": {
    "media_id": "IMAGE_MEDIA_ID"
  }
}
```

文件素材、图片素材与[群机器人素材](../group-bot/)分别按对应入口使用，不要因为字段都叫 `media_id` 就互相替代。

## 检查接收结果与重试边界

`errcode=0` 表示接口已接受请求，还需要查看响应中的 `invaliduser`、`invalidparty`、`invalidtag`、`unlicenseduser` 等字段。存在未被接受的对象时，应记录部分失败；其他对象可能已经收到消息。

| 失败位置 | 后续处理 |
| --- | --- |
| 上传明确失败 | 不继续发送；检查凭证、文件内容、体积与格式 |
| 明确返回凭证过期 | 协调刷新后有限重试 |
| 成员账号或可见范围错误 | 修正接收对象，保留已接受对象的状态 |
| 发送请求超时 | 结果可能不确定，先核对任务记录，避免直接全量重发 |
| 接口成功但成员未读 | 按业务需求另行设计确认流程 |

为每次业务通知保存任务唯一键、文件版本、目标范围、尝试时间、平台响应与失败原因。重新上传会改变 `media_id`，因此平台的相同请求检查也不一定能识别重新生成的文件消息。

通过这些记录，可以区分文件生成、上传、请求接受和成员阅读四个阶段。更多网络与权限问题见[部署与排障](../deployment/)。
