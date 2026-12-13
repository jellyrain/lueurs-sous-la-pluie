---
title: 企业微信：部署上线与排查接口故障
image: ./images/deployment-cover.webp
published: 2026-12-13
description: 把企业微信示例部署到 HTTPS 入口，配置运行环境与持久化目录，按网络、凭证、权限、消息和回调分层定位故障。
tags: [企业微信, Spring Boot, Nginx, 部署, 故障排查]
category: 企业微信
slug: wecom/deployment
series: 企业微信应用与消息推送
seriesOrder: 8
showLicense: false
---

开发电脑可以发送消息，部署后却提示 IP 不可信；授权在一个节点成功，回跳到另一个节点就失去会话；回调接口返回 200，但业务任务没有执行。这些问题常被统称为“企业微信接不通”，实际发生在不同位置。

这篇沿用系列的 **Java 17+、Spring Boot 3.5.16** 项目，给出单实例 Linux 部署样例，再按一次请求经过的路径定位故障。应用模式、[消息推送](../message-push/)、[网页登录](../oauth-login/)、[回调](../callbacks/)、[通讯录](../directory-sync/)、[JS-SDK](../js-sdk/)和[群消息](../group-bot/)分别保留自己的验证结果。

## 先画清入站和出站路径

```mermaid
flowchart TB
    A[企业微信客户端与回调服务器] --> B[业务 HTTPS 域名与 Nginx]
    B --> C[Java 127.0.0.1:8080]
    C --> D[持久化收件箱与业务数据]
    C --> E[公网出口与 NAT]
    E --> F[qyapi.weixin.qq.com]
```

可信域名对应网页和授权入口；企业可信 IP 对应服务端调用平台时的真实出口。域名解析到的入站 IP，不一定是容器、云主机通过 NAT 发请求时的出口 IP。相关配置可对照[腾讯 iOA 的企业微信接入说明](https://ioa.cloud.tencent.com/support/199261691721359360/)。

## 用固定构建产物部署

下载[完整示例项目](/lueurs-sous-la-pluie/examples/wecom/wecom-demo.zip)，在项目目录构建：

```bash
mvn clean verify
```

把 `target/wecom-demo-1.0.0.jar` 作为本次发布产物，记录源码版本、JDK、配置版本和构建结果。实际运行环境需要与该 Java release 兼容，不能把编译机的 `target` 中间文件逐个复制到服务端凑成运行目录。

项目默认执行命令行检查后退出。需要登录和 JS-SDK 时启用 `web`；还要接收应用回调时，启用 `web,callback`。群机器人使用独立的 `bot` 命令模式，另由调度或业务任务触发。

## 分开配置运行环境与数据目录

假设使用 Linux、systemd、已经准备好的 Java 17+，并已为业务域名准备有效证书。创建专用运行账号和目录，例如：

```bash
sudo useradd --system --home-dir /var/lib/wecom-demo --shell /usr/sbin/nologin wecom
sudo install -d -o root -g root -m 755 /opt/wecom-demo
sudo install -d -o wecom -g wecom -m 700 /var/lib/wecom-demo/data
sudo install -o root -g root -m 644 target/wecom-demo-1.0.0.jar /opt/wecom-demo/
sudo install -o root -g root -m 600 deploy/environment.example /etc/wecom-demo.env
```

在 `/etc/wecom-demo.env` 中由部署环境填入真实值。文件中的占位值不能直接运行：

<!-- example:start deploy/environment.example -->

```ini title="environment.example"
# 仅示例名称。由部署环境写入真实值；不要把真实密钥提交到仓库。
WECOM_CORP_ID=replace-with-corp-id
WECOM_AGENT_ID=replace-with-agent-id
WECOM_SECRET=replace-with-app-secret
WECOM_PUBLIC_ORIGIN=https://reports.example.com
WECOM_LOGIN_USER=replace-with-test-userid
WECOM_CALLBACK_TOKEN=replace-with-callback-token
WECOM_CALLBACK_AES_KEY=replace-with-43-character-key
WECOM_INBOX_JDBC=jdbc:h2:file:/var/lib/wecom-demo/data/callback-inbox
```

<!-- example:end -->

环境文件由 systemd 读取后传给专用运行账号，示例设为仅 root 可读。H2 收件箱则位于运行账号可写的数据目录。生产若改用共享数据库或队列，需要分别安排账号权限、备份和保留周期。

不要把真实应用 Secret、回调密钥或 Webhook key 写进仓库、网页源码与排障截图。应用升级时保留独立的数据目录，避免替换 JAR 的同时覆盖回调收件箱。

## 由 systemd 维护进程

项目附带的服务文件：

<!-- example:start deploy/wecom-demo.service -->

```ini title="wecom-demo.service"
[Unit]
Description=WeCom tutorial demo
After=network-online.target
Wants=network-online.target

[Service]
User=wecom
Group=wecom
WorkingDirectory=/var/lib/wecom-demo
EnvironmentFile=/etc/wecom-demo.env
ExecStart=/usr/bin/java -jar /opt/wecom-demo/wecom-demo-1.0.0.jar --spring.profiles.active=web,callback
Restart=on-failure
RestartSec=5
UMask=0077
NoNewPrivileges=true

[Install]
WantedBy=multi-user.target
```

<!-- example:end -->

安装并启动：

```bash
sudo install -m 644 deploy/wecom-demo.service /etc/systemd/system/wecom-demo.service
sudo systemctl daemon-reload
sudo systemctl enable --now wecom-demo
sudo systemctl status wecom-demo
curl -i http://127.0.0.1:8080/healthz
```

健康检查应返回 HTTP 200 与 `ok`。它只表示本地进程和 Web 入口已启动，不能证明应用凭证、企业权限、数据库消费或平台消息收件都正常。

`/usr/bin/java` 和 `nologin` 的位置可能随系统安装变化，按目标服务器核对实际路径。不要为迁就样例把已有运行账号或目录覆盖掉。

## Nginx 提供 HTTPS 入口

下面的配置放在 Nginx 的 `http {}` 中，或由其中的 include 加载。替换域名和证书路径：

<!-- example:start deploy/nginx.conf -->

```nginx title="nginx.conf"
# 放在 nginx.conf 的 http {} 内，或由其中的 include 加载。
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

<!-- example:end -->

确认配置后再加载：

```bash
sudo nginx -t
sudo systemctl reload nginx
curl -i https://reports.example.com/healthz
```

Nginx 的代理读取超时是相邻读取之间的等待限制，不是整条请求的总耗时；定义见[官方代理模块说明](https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_read_timeout)。因此，回调位置的四秒设置不能替代入口到确认响应的实际耗时测量。

示例让回调尽快保存并确认，其他网页接口使用较宽的读取时间。日志格式使用 `$uri`，避免把 OAuth 的 code、state 等查询参数直接写进访问日志。排查时仍要注意代理错误日志及其他采集组件是否记录完整请求信息。

Java 通过固定的 `WECOM_PUBLIC_ORIGIN` 构造授权回跳，不从任意入站 Host 或转发头推导它。HTTPS Cookie 和公开来源需要一起核对。

## 按顺序验收，每一步只证明对应能力

| 验证动作 | 证明什么 | 仍需另外确认什么 |
| --- | --- | --- |
| 本机与公开 `/healthz` 均成功 | 进程、监听和代理路由可达 | 平台权限与业务逻辑 |
| 执行 `--demo.action=check` 查询应用 | 出站网络、凭证与指定应用身份可配合 | 测试成员的消息接收范围 |
| 向单个测试成员发文本和文件 | 消息接口及实际收件基本可用 | 生产接收范围、告警频率和已读确认 |
| 从企业微信完成网页登录 | 域名配置、状态校验、账号映射和会话可配合 | 所有业务页面的资源权限 |
| 保存回调配置，再发送应用消息 | 地址验证、事件投递、验签和入库可配合 | 后续消费者和业务重试 |
| 在客户端点击扫码 | 当前页面签名与该客户端能力可配合 | 其他接口、入口和应用权限 |

平台联调应使用测试应用、测试成员和测试群，记录实际步骤与时间。把“接口接受请求”和“成员已经阅读”分开；需要确认处理的通知，应在业务页面保存确认状态。

## 遇到故障先判断落在哪一层

| 层次 | 典型现象 | 先看什么 |
| --- | --- | --- |
| 网络与代理 | 超时、502、域名不可达 | DNS、证书、监听端口、代理路由、出口路径 |
| 平台凭证 | 凭证无效或过期 | 同一应用的配置、缓存有效期与失效后的刷新上限 |
| 应用权限 | 查询或发送被拒绝 | 应用是否启用、可信 IP、目标成员与可见范围 |
| 网页会话 | 回跳失败、签名接口 401 | HTTPS Cookie、state 期限、会话路由与本地账号映射 |
| 文件素材 | 上传或发送文件失败 | 上传类型、大小、素材有效期及素材所属应用或推送入口 |
| 回调接收 | URL 校验失败、重复投递 | GET 明文返回、密钥配套、响应耗时、持久化唯一键 |
| 业务消费 | 收件箱有记录但没有结果 | pending 数量、消费任务、业务事务与幂等记录 |

把平台错误码、发生时间、脱敏后的业务任务 ID 和调用阶段一起保存。不要只保留一句“请求失败”，也不要把完整凭证或原始成员资料作为日志补充进去。

## 让重试可以解释、可以停止

明确的凭证失效可以按客户端实现刷新后重试一次；限频应排队退避；网络超时则可能处于“对方已执行、自己没拿到响应”的状态。它们不能都套一个无限重试循环。

生产通知任务可以保存以下信息：

```text
业务事件键、接收范围、消息类型、文件版本
任务状态、尝试次数、下次重试时间、平台消息 ID
最近错误码、最近错误发生阶段、人工确认记录
```

回调消费者也需要自己的幂等键。收件箱去重避免重复收下同一投递，不能自动保证“发奖励”“创建工单”等外部业务只执行一次。

## 扩容前核对共享状态

单实例示例包含内存 token/ticket 缓存、内存会话和本地 H2 文件库。扩成多实例时，至少需要安排共享凭证缓存与刷新协调、共享会话、共享收件箱或消息队列，以及分布式任务互斥和业务幂等。

仅把流量轮询到多个进程，会让授权发起与回跳落到不同会话，也可能把回调去重和同步任务分散到多份互不一致的数据里。先把状态归属讲清楚，再调整实例数。

项目的代码与模拟测试可以在本地复现；这里的 Linux systemd、真实证书、企业微信后台权限及生产网络，需要在目标环境逐项验收。保留上一版 JAR 和配置版本，出现问题时回退程序版本，并继续保护已接收的业务数据。
