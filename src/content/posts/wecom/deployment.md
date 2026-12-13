---
title: 企业微信：部署上线与排查接口故障
image: ./images/deployment-cover.webp
published: 2026-12-13
description: 配置企业微信业务服务的 HTTPS 入口、运行凭证与持久化状态，按网络、身份、权限和处理结果定位故障。
tags: [企业微信, Nginx, 部署, 故障排查]
category: 企业微信
slug: wecom/deployment
series: 企业微信应用与消息推送
seriesOrder: 8
showLicense: false
---

开发环境能发消息，部署后却提示 IP 不可信；授权在一个节点成功，回跳另一个节点后失去会话；回调返回成功，但业务任务没有执行。这些问题发生在不同位置，需要沿请求链路逐层检查。

部署前先确认现有业务服务具备哪些能力，再分别配置网页入口、服务端出站、平台回调和消息处理状态。

## 分清入站与出站

```mermaid
flowchart TB
    A[企业微信客户端与平台回调] --> B[业务 HTTPS 域名与反向代理]
    B --> C[业务服务]
    C --> D[业务数据库与消息处理状态]
    C --> E[公网出口与 NAT]
    E --> F[qyapi.weixin.qq.com]
```

可信域名对应网页和授权入口；企业可信 IP 对应服务端调用平台时的真实公网出口。域名解析到的入站 IP，不一定是业务服务经过 NAT 后的出口。配置要求可核对[腾讯 iOA 的接入说明](https://ioa.cloud.tencent.com/support/199261691721359360/)。

| 路径 | 检查内容 |
| --- | --- |
| 客户端到业务网页 | 域名解析、HTTPS 证书、页面路由 |
| 平台到业务回调 | 公网可达性、代理转发、响应格式与耗时 |
| 业务服务到平台 API | DNS、TLS、出口地址与企业可信 IP |
| 业务服务到存储 | 连接权限、事务、容量与状态一致性 |

## 管理运行凭证与配置

应用 Secret、回调 Token、EncodingAESKey 和群推送 key 按用途分别保存，由部署环境或密钥管理系统注入。应用身份、公开来源、回跳地址、数据库连接也应纳入配置版本管理。

服务启动时检查必要配置是否齐全。日志可以记录应用身份与配置版本，但不要打印凭证值、完整 Webhook URL、授权 code 或原消息全文。

业务服务使用专用运行账号，只授予所需目录和存储权限。文件、持久化消息和日志分别设置保留周期；升级前记录构建版本、配置版本、数据库变更与回滚方式。

进程管理使用目标环境现有的服务管理机制。若由 systemd 管理，应核对运行账号、工作目录、环境配置、启动路径、退出行为与重启策略。进程处于运行状态，只能说明启动成功，不能证明接口权限和平台收件正常。

## 配置 HTTPS 反向代理

下面配置位于 Nginx 的 `http {}` 中。域名、证书路径、后端地址和业务回调路径应替换为实际部署配置：

```nginx
log_format wecom '$remote_addr $request_method $uri $status $request_time';

server {
    listen 443 ssl;
    server_name reports.example.com;
    ssl_certificate /etc/letsencrypt/live/reports.example.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/reports.example.com/privkey.pem;
    access_log /var/log/nginx/wecom-access.log wecom;

    client_max_body_size 1m;
    proxy_set_header Host $host;
    proxy_set_header X-Forwarded-Proto https;
    proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
    proxy_next_upstream off;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_connect_timeout 3s;
        proxy_read_timeout 35s;
    }

    location = /wecom/callback {
        proxy_pass http://127.0.0.1:8080;
        proxy_connect_timeout 1s;
        proxy_read_timeout 4s;
    }
}
```

修改后先检查语法，再重新加载：

```bash
sudo nginx -t
sudo systemctl reload nginx
```

访问日志使用 `$uri`，避免默认把 OAuth 的 code、state 等查询参数写入日志。还要检查错误日志、链路追踪和其他采集组件是否保存了完整请求信息。

后端若读取代理头判断公开来源，应只信任受控代理；固定授权回跳地址时，不应直接接受任意外部 Host。HTTPS 会话 Cookie 的设置需要与真实访问方式一致。

`proxy_read_timeout` 是两次读取之间的等待时间，**不是整条请求的总耗时限制**，含义见 [Nginx 文档](https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_read_timeout)。代理配置不能替代回调处理耗时测量，业务仍应快速可靠接收，把耗时操作放到后续任务。

## 按顺序验收能力

| 检查步骤 | 可以确认什么 | 还需要继续检查什么 |
| --- | --- | --- |
| 业务健康接口 | 路由与服务基本可达 | 企业微信凭证和权限 |
| 获取凭证并查询应用 | 出站网络、凭证和应用身份 | 成员范围及消息类型 |
| 向指定成员发送文本 | 应用消息链路 | 文件上传、网页与回调 |
| 上传并发送实际业务附件 | 素材与文件消息链路 | 客户端收件和业务确认 |
| 完成网页授权 | 平台身份与业务会话 | 资源权限及客户端能力 |
| 保存回调并触发消息 | 接收地址与对应消息处理 | 持久化、去重和后续消费 |

每一步只确认对应能力。先用明确的成员、群和业务任务验证，再按业务计划扩大范围。

## 故障落在哪一层

| 现象 | 优先排查 |
| --- | --- |
| DNS、连接或 TLS 失败 | 服务器解析、网络、防火墙、证书与代理 |
| 提示 IP 不可信 | 容器或主机真实公网出口、NAT、企业可信 IP |
| `40014`、`42001` | 凭证用途、缓存隔离、过期与并发刷新 |
| 应用查询正常，成员无权限 | userid、应用可见范围及接口权限 |
| 文件发送失败 | 上传类型、实际内容、体积、素材所属入口与有效期 |
| 授权回跳失败 | 可信域名、state、Cookie、一次性 code 与共享会话 |
| 回调持续重投 | 验签、解密、确认格式、响应耗时与保存结果 |
| 接收成功但业务未执行 | 消费任务、处理状态、失败重试与积压 |

记录企业、应用、业务任务 ID、请求阶段、耗时和错误码，便于把同一任务的上传、发送、接收与处理关联起来。诊断记录应按权限访问，并对敏感字段脱敏。

## 让重试有明确边界

凭证明确失效时，可以协调刷新后有限重试；参数错误、权限不足和接收对象错误应先修正配置。超时意味着结果可能不确定，不能当作“平台肯定没有接收”。

通知任务使用业务唯一键与持久化发送状态；回调接收使用持久化去重身份；后续消费者则保证业务操作幂等。三者分别覆盖发送、接收和处理阶段。

保存失败时不要先确认回调成功；保存成功后业务失败，则通过消费状态和重试机制恢复，避免迫使平台反复重投已接收的消息。

## 扩容前核对共享状态

| 状态 | 多实例部署时要解决的问题 |
| --- | --- |
| access_token 与 ticket | 缓存隔离、共享与刷新协调 |
| 登录会话与 state | 跨节点读取、状态期限与一次性消费 |
| 回调接收记录 | 并发去重、可靠保存与保留周期 |
| 通知与消费任务 | 抢占协调、重试上限与业务幂等 |
| 通讯录同步批次 | 范围、批次完整性与新旧结果提交顺序 |

按这张表安排共享存储与故障恢复，避免把单进程内存或节点本地文件当作集群共同状态。相关流程可从[企业微信目录](/lueurs-sous-la-pluie/wecom/)返回对应主题。
