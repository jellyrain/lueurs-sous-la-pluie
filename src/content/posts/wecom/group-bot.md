---
title: 企业微信：用群机器人推送通知与文件
image: ./images/group-bot-cover.webp
published: 2026-12-13
description: 为企业微信群配置消息推送，使用独立 Webhook 发送文本、Markdown 和文件，说明素材范围、频率控制与结果检查。
tags: [企业微信, Webhook, 群机器人, 消息推送]
category: 企业微信
slug: wecom/group-bot
series: 企业微信应用与消息推送
seriesOrder: 7
showLicense: false
---

日报需要通知整个项目群，构建失败也需要在值班群里提醒。接收对象是一个群时，可以配置群消息推送，通过该入口对应的 Webhook 发送通知。

客户端可能把入口称为“消息推送”，业务中也常称“群机器人”。具体可用范围与名称以当前群设置为准。协议可核对[消息推送配置文档副本](https://github.com/KevinShiCN/WxWorkAPI/blob/main/docs/%E6%9C%8D%E5%8A%A1%E7%AB%AFAPI/%E6%B6%88%E6%81%AF%E6%8E%A5%E6%94%B6%E4%B8%8E%E5%8F%91%E9%80%81/%E6%B6%88%E6%81%AF%E6%8E%A8%E9%80%81%EF%BC%88%E5%8E%9F%E2%80%9C%E7%BE%A4%E6%9C%BA%E5%99%A8%E4%BA%BA%E2%80%9D%EF%BC%89/%E6%B6%88%E6%81%AF%E6%8E%A8%E9%80%81%E9%85%8D%E7%BD%AE%E8%AF%B4%E6%98%8E.md)。

## 创建群推送入口

在目标企业微信群设置中找到消息推送或添加机器人的入口，创建通知用途的推送项，复制对应 Webhook。能否添加与群类型、管理权限等条件有关。

入口地址形如：

```text
https://qyapi.weixin.qq.com/cgi-bin/webhook/send?key=WEBHOOK_KEY
```

这个 key 就是群推送凭证。将它保存在业务服务端的部署环境或密钥管理系统，不要写入网页、公开仓库或完整请求日志。泄露后应按该群入口的管理方式重新配置。

## 群推送与应用消息的区别

| 项目 | 群推送 | 自建应用消息 |
| --- | --- | --- |
| 凭证 | Webhook key | 应用 access_token |
| 发送入口 | `webhook/send` | `message/send` |
| 接收范围 | 该入口所属群 | 指定成员、部门或标签 |
| 应用身份字段 | 不填写 AgentId | 使用对应 AgentId |
| 文件素材 | `webhook/upload_media` | `media/upload` |

两种方式的素材与凭证不能混用。发送给成员的接口见[应用消息与附件](../message-push/)。

## 发送文本通知

```http
POST https://qyapi.weixin.qq.com/cgi-bin/webhook/send?key=WEBHOOK_KEY
Content-Type: application/json
```

请求体：

```json
{
  "msgtype": "text",
  "text": {
    "content": "生产环境：今日日报已生成，请负责人核对。"
  }
}
```

文本内容按 UTF-8 编码计算长度，上限按当前协议检查；文档规定文本不超过 2048 字节。需要提醒特定成员时，按文本消息的提醒字段构造请求，并确认实际成员账号。

群内可见的内容应能说明环境、业务对象和需要采取的动作。只有“任务失败”而没有任务身份与处理入口，通常不足以让值班人员判断影响。

## 用 Markdown 组织状态

```json
{
  "msgtype": "markdown",
  "markdown": {
    "content": "## 日报处理失败\n> 环境：生产\n> 阶段：报表生成\n请负责人查看业务系统中的任务记录。"
  }
}
```

Markdown 内容长度同样按 UTF-8 字节数计算，文档规定不超过 4096 字节。支持的是接口规定的 Markdown 子集，不能假定普通网页 Markdown 的所有标签都能显示。

不要把完整异常堆栈、密钥或成员敏感资料直接塞进群通知。群消息提供处理线索，详细诊断保留在有访问权限的业务系统中。

## 文件先上传，再发送

群文件使用与发送入口对应的上传接口：

```http
POST https://qyapi.weixin.qq.com/cgi-bin/webhook/upload_media?key=WEBHOOK_KEY&type=file
Content-Type: multipart/form-data; boundary=由HTTP客户端生成
```

文件部分名为 `media`。上传业务报表时：

```bash
curl --fail-with-body \
  -F "media=@${REPORT_PATH}" \
  "https://qyapi.weixin.qq.com/cgi-bin/webhook/upload_media?key=${WECOM_BOT_KEY}&type=file"
```

`REPORT_PATH` 指向实际文件，`WECOM_BOT_KEY` 对应该群推送入口。检查上传响应的 `errcode`，成功后取得 `media_id`，再发送文件消息：

```json
{
  "msgtype": "file",
  "file": {
    "media_id": "MEDIA_ID_FROM_WEBHOOK_UPLOAD"
  }
}
```

上传得到的素材只能供对应推送入口使用，不能替换成应用素材接口取得的 ID。临时素材有效期为三天，文件体积限制按当前文档检查，文档规定不超过 20 MB。

Excel、PDF 等业务附件按文件上传，不需要转成文本或把整份内容 Base64 后塞入 JSON。文件名、原始字节和内容格式都应正确。

## 控制频率与重复通知

每个群推送入口的发送频率受限，文档规定每分钟最多 20 条。高峰期间应由业务队列协调发送，而不是让所有任务独立抢占发送机会。

- 同一故障持续发生时，合并次数与最近状态，避免重复刷屏。
- 保存业务任务唯一键、目标群入口和发送状态，区分首次通知与再次提醒。
- 文件重新上传后会得到新的素材 ID，不能仅靠请求内容相同判断重复。
- 不要把应用消息接口的重复检查字段直接搬进 Webhook 请求。

HTTP 请求超时后，平台是否已接受可能不确定。重发前先检查任务记录和业务幂等规则。

## 检查发送结果

| 现象 | 检查点 |
| --- | --- |
| 提示 key 无效 | 是否复制了正确群入口、入口是否被移除或重建 |
| 上传成功但文件发送失败 | 素材所属入口、有效期、消息类型与 ID |
| 提示频率超限 | 队列节流、告警合并与重复任务 |
| 接口成功但通知无人处理 | 群用途、负责人及业务确认流程 |

成功响应表示接口接受请求，并不代表群成员已读或业务已处理。对需要闭环的通知，应在业务系统中保留负责人、确认时间和处理结果。
