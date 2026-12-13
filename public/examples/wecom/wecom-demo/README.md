# 企业微信服务端接入与消息推送

Java 17+、Maven 3.6.3+、Spring Boot 3.5.16。命令在本目录运行。

## 离线验证与打包

首次构建需要联网下载 Maven 依赖；测试使用 MockRestServiceServer，不访问企业微信，不需要真实密钥，也不会推送消息。

```sh
mvn clean verify
```

测试覆盖凭证缓存、到期刷新、提前失效、重试上限、真实 multipart 字节与中文文件名、文件/图片消息、部分接收人失败、UTF-8 字节限制，以及网络故障不重发。

## 配置

PowerShell 当前终端设置环境变量（将示意值换成管理员提供的真实值）：

```powershell
$env:WECOM_CORP_ID = "企业 ID"
$env:WECOM_SECRET = "该自建应用的 Secret"
$env:WECOM_AGENT_ID = "该自建应用的 AgentId"
$env:WECOM_TO_USER = "测试成员的 userid"
```

不要把真实 Secret 写进配置文件、代码、命令参数或提交记录；不要开启记录完整请求 URL 的 HTTP 调试日志。

## 查询应用与推送

```sh
java -jar target/wecom-demo-1.0.0.jar --demo.action=check
java -jar target/wecom-demo-1.0.0.jar --demo.action=text
java -jar target/wecom-demo-1.0.0.jar --demo.action=card --demo.url=https://example.com/reports/42
java -jar target/wecom-demo-1.0.0.jar --demo.action=file --demo.file=./samples/report.xlsx
java -jar target/wecom-demo-1.0.0.jar --demo.action=file --demo.file=./samples/report.pdf
java -jar target/wecom-demo-1.0.0.jar --demo.action=image --demo.image=./samples/chart.png
```

`check` 只查询应用详情。`text`、`card`、`file`、`image` 会向 `WECOM_TO_USER` 指定的真实成员发送消息；运行前将应用可见范围和接收人设为测试成员。多个 userid 用 `|` 分隔，示例拒绝 `@all`。卡片示例中的 example.com 需替换为真实业务页面；该链接不自动完成登录。

`samples` 内是有效的 Excel、PDF 和 PNG 演示文件，均无私人数据。可以将 `--demo.file` 改成业务生成文件的路径。路径含空格时，将整个参数加双引号。

## 示例边界

- 默认以命令行运行，执行完即退出；显式选择 `web` 后提供登录、签名与健康检查，`web,callback` 另启用验签回调。没有公开的任意消息发送 HTTP 入口。
- access_token 缓存在单进程内，并依据 expires_in 提前刷新。每次启动是一个新进程，因此会重新获取；集成到常驻业务服务时才会跨调用复用。
- 只对明确的 40014 / 42001 刷新凭证并重试一次。超时、HTTP 失败和其他错误不自动重发。
- 图片本地阈值 2,000,000 字节，普通文件 20,000,000 字节，均需大于 5 字节。图片阈值是本示例的保守选择，非平台永久上限；部署前核对官方当前限制。
- 图片上传仅检查扩展名与大小，实际格式和内容仍需由上传接口确认。文件上传与消息发送是两个独立请求，不构成事务。
- `errcode=0` 后仍检查 invaliduser、invalidparty、invalidtag、unlicenseduser。命令遇到这些字段非空会以失败结束，但已被接受的接收人可能已经收到消息。
- 平台接收请求不代表成员已读。生产任务需要业务唯一键、持久化状态和人工可核对的失败记录。

## 网页登录与 JS-SDK

在基础应用环境变量外配置：

```powershell
$env:WECOM_PUBLIC_ORIGIN = "https://reports.example.com"
$env:WECOM_LOGIN_USER = "本地演示账号对应的测试成员userid"
java -jar target/wecom-demo-1.0.0.jar --spring.profiles.active=web
```

公开来源必须是企业持有、已按后台要求验证的 HTTPS 来源。Java 只监听回环地址，代理配置见 `deploy/nginx.conf`。从企业微信进入 `/login/start`，授权成功后进入 `/sdk-demo.html`。未登录不能使用 `/api/me`、`/api/jssdk/config` 和签名接口；签名只接受指定来源的 `/sdk-demo.html`。

## 回调接收

```powershell
$env:WECOM_CALLBACK_TOKEN = Read-Host "回调 Token" -MaskInput
$env:WECOM_CALLBACK_AES_KEY = Read-Host "43 位 EncodingAESKey" -MaskInput
$env:WECOM_INBOX_JDBC = "jdbc:h2:file:./data/callback-inbox"
java -jar target/wecom-demo-1.0.0.jar --spring.profiles.active=web,callback
```

先部署，再在对应应用后台保存 `/wecom/callback`。GET 验签解密后返回原始 echostr；POST 校验企业与 AgentID，持久化收件箱后返回 success。数据库失败返回 503，重复消息由持久化主键识别。无 MsgId 事件使用完整明文摘要，只识别内容相同的重投。演示只完成接收，不自动消费 pending 任务；H2 文件库用于单实例实验。

## 通讯录快照

```sh
java -jar target/wecom-demo-1.0.0.jar --demo.action=directory --demo.department-id=2 --demo.snapshot=./data/directory.json
```

将 2 换成可见测试部门 ID。整批读取成功才替换旧快照，合并跨部门 userid，不删除企业或本地账号。

## 群消息模式

只需要测试群的 Webhook key，不需要自建应用凭证。不要同时启用 web 模式。

```powershell
$env:WECOM_BOT_KEY = Read-Host "测试群 Webhook key" -MaskInput
java -jar target/wecom-demo-1.0.0.jar --spring.profiles.active=bot --demo.action=bot-text
java -jar target/wecom-demo-1.0.0.jar --spring.profiles.active=bot --demo.action=bot-file --demo.file=./samples/report.xlsx
```

这些命令会实际向该群发送消息。文件使用该 Webhook 的素材接口，与应用临时素材不混用。示例不自动重试，平台返回成功也不代表已读。

## 验证与部署

Java 测试覆盖应用消息、OAuth 状态与账号映射、SDK 签名、通讯录完整性、AES 固定向量、持久化与重复回调、Webhook 消息。前端可另用 Node.js 运行 `node --test src/test/js/sdk-demo.test.mjs`。

`deploy/` 提供 Nginx、systemd 与占位环境文件，需按目标机器配置域名、证书、Java 路径和账号。默认缓存与会话位于单进程，扩容需共享会话、票据与持久化收件箱，并补全业务消费者和任务幂等。

教程阅读顺序：`application`、`message-push`、`oauth-login`、`callbacks`、`directory-sync`、`js-sdk`、`group-bot`、`deployment`（均位于 `wecom/`）。
