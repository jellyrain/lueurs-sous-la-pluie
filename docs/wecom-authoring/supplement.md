# 企业微信系列补充记录

2026-12-13（Asia/Shanghai）。按最初目录补充六个主题，与 2026-12-12 的应用、消息推送两篇组成八篇系列。分类、系列名称与前两篇 URL 保留，新增篇号为 3–8。

| 顺序 | 主题 | 文章 |
| --- | --- | --- |
| 3 | 网页授权与本地业务会话 | [oauth-login](../../src/content/posts/wecom/oauth-login.md) |
| 4 | 消息、事件回调与持久化去重 | [callbacks](../../src/content/posts/wecom/callbacks.md) |
| 5 | 部门、成员及范围快照 | [directory-sync](../../src/content/posts/wecom/directory-sync.md) |
| 6 | 新版 JS-SDK、服务端签名与扫码 | [js-sdk](../../src/content/posts/wecom/js-sdk.md) |
| 7 | 群消息与 Webhook 文件上传 | [group-bot](../../src/content/posts/wecom/group-bot.md) |
| 8 | 部署、分层排障与共享状态 | [deployment](../../src/content/posts/wecom/deployment.md) |

## 代码与边界

完整项目仍位于 `public/examples/wecom/wecom-demo/`，统一 ZIP 同步更新。默认 CLI 兼容原动作，增加 directory；web 模式启用 OAuth、SDK 签名和健康检查；web,callback 增加加密回调；bot 模式单独读取 Webhook key，不要求应用凭证。

回调用 H2 文件数据库承接接收阶段，不自动执行外部业务消费者。无 MsgId 的事件用完整明文摘要识别内容相同的重投，不宣称具有通用事件语义去重能力。状态、ticket 与会话仍为单实例演示；生产共享存储、业务权限、消费重试与幂等需按业务实现。

目录同步从明确根部门出发，读取直属成员并合并多部门关系；全部远端读取成功才原子替换本地文件，不删除本地或平台账号。群推送与应用素材使用不同接口和凭证。默认示例不自动重发超时消息。

源码打包跳过 target、data 和环境密钥文件，Maven 作者验证输出直接写入 `outputs/wecom-supplement/java-build`。测试数据、账号、回调密钥与密文全部为固定虚构样例；未使用真实企业账号发送消息。

## 资料与选择

官方开发文档域名在本会话此前受到站点安全策略限制；本轮没有通过代理、其他浏览器或命令行规避。使用可访问的 API 副本、SDK 官方 npm 说明和产品配置资料交叉核对。

| 核对项 | 已读取来源与处理 |
| --- | --- |
| OAuth 新旧路径及大小写 | [接口副本](https://github.com/wxkingstar/doc-hub-mcp/blob/main/wecom/001-%E4%BC%81%E4%B8%9A%E5%86%85%E9%83%A8%E5%BC%80%E5%8F%91/002-%E6%9C%8D%E5%8A%A1%E7%AB%AFAPI/005-%E8%BA%AB%E4%BB%BD%E9%AA%8C%E8%AF%81/002-%E4%BC%81%E4%B8%9A%E5%BE%AE%E4%BF%A1Web%E7%99%BB%E5%BD%95/003-%E8%8E%B7%E5%8F%96%E7%94%A8%E6%88%B7%E7%99%BB%E5%BD%95%E8%BA%AB%E4%BB%BD.md)、[版本差异说明](https://openwecom.com/skills/enterprise/wecom-auth.html)；使用 auth/getuserinfo 与小写 userid，非成员不自动绑定内部账号 |
| 回调密码与接收协议 | [加解密](https://wdk-docs.github.io/wework-docs/appendix/encryption-and-decryption/)、[接收概述](https://wdk-docs.github.io/wework-docs/server/basic/message-push/receive-messages-and-events/)；SHA-1 排序签名、AES-CBC、32 字节 PKCS#7、长度与 receiveid 校验；事件响应按对应协议，不照搬“失败也先确认”的建议 |
| 通讯录层级与接口调整 | [直属成员](https://s.apifox.cn/apidoc/docs-site/406014/api-10061204)、[部门列表](https://s.apifox.cn/apidoc/docs-site/406014/api-10061216)；不使用旧 fetch_child，明确自建应用与通讯录同步凭证的限制；大组织建议 ID 列表与单部门详情 |
| 新版 SDK | [官方 npm](https://www.npmjs.com/package/@wecom/jssdk?activeTab=code) 显示 2.4.4；自建应用的本例标准扫码只使用企业签名；[签名规范](https://github.com/peixin/js-sdk-signature/blob/master/doc/wecom-js-sdk-signature.md) 核对固定参数顺序与 URL 处理 |
| 群机器人与文件 | [配置副本](https://github.com/KevinShiCN/WxWorkAPI/blob/main/docs/%E6%9C%8D%E5%8A%A1%E7%AB%AFAPI/%E6%B6%88%E6%81%AF%E6%8E%A5%E6%94%B6%E4%B8%8E%E5%8F%91%E9%80%81/%E6%B6%88%E6%81%AF%E6%8E%A8%E9%80%81%EF%BC%88%E5%8E%9F%E2%80%9C%E7%BE%A4%E6%9C%BA%E5%99%A8%E4%BA%BA%E2%80%9D%EF%BC%89/%E6%B6%88%E6%81%AF%E6%8E%A8%E9%80%81%E9%85%8D%E7%BD%AE%E8%AF%B4%E6%98%8E.md)；独立 Webhook key、独立上传接口、对应入口素材与三天有效期 |
| 部署 | [腾讯 iOA](https://ioa.cloud.tencent.com/support/199261691721359360/)、[Nginx 代理读取超时](https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_read_timeout)；固定公开来源，回环监听，查询参数不写默认访问日志；超时配置不替代整条链路计时 |

## 封面

继续使用内置 image_gen，每张均传入指南中的两张参考图。完整组合提示词为 [supplement-cover-prompts.json](supplement-cover-prompts.json) 的 style 与对应 scene；生成文件映射和审核裁剪范围见 [supplement-cover-files.json](supplement-cover-files.json)。成品分别保存为 `src/content/posts/wecom/images/<slug>-cover.webp`，均为独立 3:2 原创插画。

全尺寸已逐张检查，另外生成手部局部和 300px 缩略图供复核。原图与局部保留在本地 outputs；提交保留缩略图、审核记录与浏览器截图。

## 验证

| 项目 | 结果 |
| --- | --- |
| Java 模拟接口与算法测试 | 40 项通过；JDK 24.0.2，release 17，Maven 3.10.2 |
| JS-SDK 前端测试 | 3 项通过；模拟 DOM 与 SDK，不打开摄像头 |
| SDK CDN | 固定版本 2.4.4 返回 200、JavaScript MIME，包的 unpkg 入口为全局版本，脚本导出 ww；未执行真实客户端授权 |
| 打包与运行模式 | Maven verify 成功；默认 CLI、仅 Webhook key 的 bot、web,callback 共 10 项打包运行检查通过；无真实平台调用 |
| 回调持久化 | 同一签名消息投递两次都返回 success，关闭服务后查询 H2 文件，pending 记录为 1 |
| Nginx 配置 | Nginx 1.30.8 语法检查通过；只把证书、日志路径替换为本地临时路径，未运行生产代理 |
| 正文、源码及包一致性 | 八篇 24 个完整源码块与项目逐字一致；ZIP 的 41 个文件逐个核对 SHA-256，构建输出 ZIP 与源包一致 |
| pnpm check / type-check / build | 通过；Astro 280 文件 0 错误、0 警告、0 提示；Pagefind 索引 213 页；内容测试 11 项通过 |
| 桌面与手机预览 | 六篇逐页检查、目录为 8 篇；封面加载、表格内部滚动、代码折叠展开与流程图正常；未发现整页横向溢出 |

真实企业网页授权、平台事件投递、群收件与摄像头操作均未实测；目标 Linux 的 systemd 安装与生产 HTTPS 证书未部署。本文档中的验证仅覆盖实际执行的项目，不将模拟结果等同于平台联调。

构建时沿用现有 `outputs/nginx-authoring/bin/npx.cmd`，仅加入当前进程 PATH，将 npx 转到 pnpm exec；未修改包管理配置或系统设置。

验证证据保存在 [supplement-validation](supplement-validation/)：

- [源码与篇号](supplement-validation/content-audit.json)、[构建链接与 ZIP](supplement-validation/build-audit.json)、[运行模式](supplement-validation/packaged-smoke.json)
- [封面审核](supplement-validation/cover-review.json)、[300px 对照图](supplement-validation/covers/contact-sheet.png)
- [浏览器记录](supplement-validation/browser-audit.json)、[手机回调流程图](supplement-validation/screenshots/mobile-callback-flow.jpg)、[手机代码展开](supplement-validation/screenshots/mobile-sdk-expanded.jpg)
