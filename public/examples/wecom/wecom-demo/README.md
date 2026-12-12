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

`check` 只查询应用详情。其他动作会向 `WECOM_TO_USER` 指定的真实成员发送消息；运行前将应用可见范围和接收人设为测试成员。多个 userid 用 `|` 分隔，示例拒绝 `@all`。卡片示例中的 example.com 需替换为真实业务页面；该链接不自动完成登录。

`samples` 内是有效的 Excel、PDF 和 PNG 演示文件，均无私人数据。可以将 `--demo.file` 改成业务生成文件的路径。路径含空格时，将整个参数加双引号。

## 示例边界

- 命令行程序，无 HTTP 推送入口；当前进程执行完即退出。
- access_token 缓存在单进程内，并依据 expires_in 提前刷新。每次启动是一个新进程，因此会重新获取；集成到常驻业务服务时才会跨调用复用。
- 只对明确的 40014 / 42001 刷新凭证并重试一次。超时、HTTP 失败和其他错误不自动重发。
- 图片本地阈值 2,000,000 字节，普通文件 20,000,000 字节，均需大于 5 字节。图片阈值是本示例的保守选择，非平台永久上限；部署前核对官方当前限制。
- 图片上传仅检查扩展名与大小，实际格式和内容仍需由上传接口确认。文件上传与消息发送是两个独立请求，不构成事务。
- `errcode=0` 后仍检查 invaliduser、invalidparty、invalidtag、unlicenseduser。命令遇到这些字段非空会以失败结束，但已被接受的接收人可能已经收到消息。
- 平台接收请求不代表成员已读。生产任务需要业务唯一键、持久化状态和人工可核对的失败记录。

对应教程：`wecom/application`、`wecom/message-push`。
