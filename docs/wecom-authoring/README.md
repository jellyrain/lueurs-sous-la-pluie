# 企业微信文章交付记录

后续六篇及扩展项目的交付与验证见 [2026-12-13 补充记录](supplement.md)。以下保留最初两篇的验收记录。

日期：2026-12-12（Asia/Shanghai）。本批为两篇独立教程，主题为企业内部自建应用及消息推送（含文件附件）。

| 顺序 | 文章 | slug |
| --- | --- | --- |
| 1 | [创建应用并完成服务端接入](../../src/content/posts/wecom/application.md) | `wecom/application` |
| 2 | [推送业务消息与文件附件](../../src/content/posts/wecom/message-push.md) | `wecom/message-push` |

分类为企业微信；系列为企业微信应用与消息推送；新增 `/wecom/` 主题阅读入口，沿用现有模块页结构。

## 示例与范围

- [完整项目](../../public/examples/wecom/wecom-demo/README.md)、[ZIP](../../public/examples/wecom/wecom-demo.zip)：Java 17 release、Spring Boot 3.5.16，固定依赖版本，含两篇文章的完整源码与模拟接口测试。
- 示例以命令行形式运行，不提供外部 HTTP 推送入口。单次默认动作只查询应用；发送动作由读者明确执行。
- 示例的实际编译与测试环境为 JDK 24.0.2、Maven 3.10.2。未声称在原生 JDK 17 上实跑。
- 无真实企业微信账户、Secret 或接收人参与验证；未进行平台联调，未实际推送消息。
- `samples/report.xlsx` 是带中文工作表与数据的有效 OOXML ZIP，`report.pdf` 是一页有效 PDF，`chart.png` 是有效图片；均为自建演示数据。
- Maven 的生成目录已移到 `outputs/wecom-authoring/java-build`，不会作为静态网站文件发布。ZIP 只包含源码、配置、测试和三份样例。
- `scripts/prepare-wecom-assets.mjs` 保持正文完整代码块与下载源码一致，生成演示附件与源码 ZIP，并把两张已生成的独立封面转成 WebP。原始图保留在 `outputs/wecom-authoring/`。

## 资料核对

企业微信官方开发文档域名在本次浏览器工具中被站点安全策略拦截，web 读取也未能打开。没有通过代理、命令行抓取或其他浏览器规避该限制。下表明确区分可读取的官方产品文档、公开 API 文档副本及仅保留给读者的正式接口入口。

| 核对项 | 实际读取的来源 | 用于正文的处理 |
| --- | --- | --- |
| 自建应用创建与配置 | [腾讯 HiFlow](https://hiflow.tencent.com/docs/applications/wwx-app/)；[腾讯 iOA](https://ioa.cloud.tencent.com/support/199261691721359360/)；[腾讯 OneID](https://identity.tencent.com/docs/admin/?nodeId=228818893850947584) | 区分 CorpID、AgentId、Secret；按后台安全要求完成可信域名验证与可信 IP 配置；IP 使用真实出口 |
| 凭证与有效期 | [gettoken 文档副本](https://s.apifox.cn/apidoc/docs-site/406014/api-10061194)；[腾讯云开发者社区的凭证说明](https://cloud.tencent.com/developer/article/1994156) | 按 expires_in 缓存，处理提前失效；按应用区分；凭证只留在后台 |
| 应用身份查询 | [agent/get 文档副本](https://qiyeweixin.apifox.cn/api-10061339) | 用同一应用凭证与 AgentId 查询应用详情 |
| 消息字段、长度、收件人 | [消息类型文档副本](https://qiyeweixin.apifox.cn/doc-1776833) | 按 UTF-8 字节数校验文本/卡片，明确 userid、touser、agentid、msgtype 的职责 |
| 部分接收对象失败与去重 | [发送应用消息文档副本](https://qiyeweixin.apifox.cn/api-10061348) | errcode=0 后继续检查四个接收对象错误字段；去重窗口不等同业务幂等或已读 |
| 临时素材与附件 | [media/upload 文档副本](https://s.apifox.cn/apidoc/docs-site/406014/api-10061360)；[media/upload_attachment 文档副本](https://s.apifox.cn/apidoc/docs-site/406014/api-10061612) | 员工文件消息使用 media/upload 的 file 素材；media_id 三天有效；不混用客户联系附件 API |
| 图片上传大小的公开副本差异 | 上传临时素材页读到 2 MB，素材概述及其他近期副本出现 10 MB | 不宣称平台永久上限为 2 MB；代码主动采用 2,000,000 字节保守阈值，正文明确为示例本地限制，正式上限交给读者部署时复核 |
| Spring Boot 与 RestClient | [Boot 3.5 系统要求](https://docs.spring.io/spring-boot/3.5/system-requirements.html)；[RestClient multipart](https://docs.spring.io/spring-framework/reference/integration/rest-clients.html)；[Maven Central 固定版本](https://central.sonatype.com/artifact/org.springframework.boot/spring-boot-starter-parent/3.5.16) | 固定 3.5.16，不宣称最新版本；Java release 17；文件部分用 Resource 与 HttpEntity，实际已编译验证 |

正式接口入口保留在文章中：[获取凭证](https://developer.work.weixin.qq.com/document/path/91039)、[上传临时素材](https://developer.work.weixin.qq.com/document/path/90253)。没有将未能直接读取的页面当成本轮已读证据。

## 封面

使用内置 image_gen，逐张传入封面指南要求的两张参考图。最终提示词与保存路径见 [cover-prompts.json](cover-prompts.json)。应用篇是放置成员通行卡，消息篇是把报表装入信封；均为独立 1536×1024 横图。

原图、手部局部与 300px 缩略图均逐张检查：每个人物只有两条手臂、两只手，肩膀至手腕连续，握持与物体遮挡合理；通行卡、文件与信封在缩略图可辨。无标题、水印与多余肢体。成品路径位于各文章 `images/`，两张审核缩略图保存在 `validation/`；原图和局部图保留在本机 `outputs/wecom-authoring/`。

## 验证记录

随提交保存的验证日志与截图放在 `validation/`，本机完整工作记录放在 `outputs/wecom-authoring/`。

| 验证 | 结果 |
| --- | --- |
| Maven verify | 15 项模拟接口测试通过，JAR 打包成功 |
| 示例 ZIP / XLSX | .NET ZIP 读取成功，XLSX 内全部 XML 可解析；ZIP 无 target 与真实凭证 |
| pnpm check | 0 errors / 0 warnings / 0 hints |
| pnpm type-check | 通过 |
| pnpm test:content | 11 / 11 通过 |
| Biome 定向检查 | 新增脚本和模块配置通过；仓库原有 schema 2.6.3 与 CLI 2.6.8 提示保留 |
| pnpm build | 通过；269 个页面，Pagefind 索引 207 页。受限环境首次写索引被拒，切换到获准的本机执行环境后完整命令成功 |
| 正文与下载代码一致性 | 6 个完整文件代码块逐字比对通过；两个 slug 唯一；两张封面均为 1536×1024 |
| 构建后链接与 ZIP | 两篇页面分别核对 393 / 394 个站内链接；构建输出 ZIP 与最终源 ZIP 字节一致 |
| 打包程序启动 | 使用虚构配置启动 JAR，Spring 依赖注入完成，在任何 API 调用之前正确拒绝无效动作 |
| 本地浏览器验收 | 桌面与手机通过，保留 8 张截图；模块目录进入两篇文章、互相跳转、封面、正文表格、代码与附件流程图均检查，无整页横向溢出 |

本轮 `pnpm build` 使用仓库已有的 `outputs/nginx-authoring/bin/npx.cmd` 加入本进程 PATH。该文件将 `npx` 转到 `pnpm exec`，解决当前执行环境没有 npx 的问题，未改 package.json 或系统设置。

## 阅读与截图

本地预览：<http://127.0.0.1:4342/lueurs-sous-la-pluie/wecom/>。

- [桌面阅读入口](validation/screenshots/desktop-wecom-overview.jpg)
- [应用篇与封面（手机）](validation/screenshots/mobile-application.jpg)
- [应用类型表（桌面）](validation/screenshots/desktop-application-table.jpg)
- [附件上传与发送流程（桌面）](validation/screenshots/desktop-attachment-flow.jpg)
- [附件上传与发送流程（手机）](validation/screenshots/mobile-attachment-flow.jpg)

源码核对和截图尺寸清单见 [content-audit.json](validation/content-audit.json)，站内链接与静态包核对见 [build-audit.json](validation/build-audit.json)。本地预览仅绑定本机回环地址，服务运行时可通过上面的入口阅读。
