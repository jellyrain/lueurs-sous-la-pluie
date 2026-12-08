# Nginx 教程交付与核对

编写日期：2026-12-07。新增 12 篇原创教程，分类为 `Nginx`，系列为 `Nginx 部署与查阅`，顺序为 1–12。本文记录内部资料与验收；读者入口是站点 `/nginx/`。

## 内容与入口

正文位于 `src/content/posts/nginx/`。阅读顺序为：安装 → 请求匹配 → 静态站点 → URL 改写 → 反向代理 → 负载均衡 → HTTPS → 实时连接 → 压缩与浏览器缓存 → 代理缓存 → 访问控制 → 日志排障。

导航由 `src/data/nginx-guide.ts` 定义问题与关键词，从内容集合读取实际文章标题、链接和顺序。现已接入全部模块共用的 `src/pages/[module].astro` 与 `src/components/pages/ModuleGuidePage.astro`，同时提供问题表和阅读目录，原有 `/nginx/` 地址保留。系列列表、每篇的 SeriesNav 和正文均有问题导航入口。导航不计入文章数，整体实现见[模块导航说明](../module-guides.md)。

站点交付范围为 12 篇正文和问题导航。示例配置、后端代码、启动命令直接放在正文中。此前误加的下载入口、压缩包与打包脚本已移除。`outputs/nginx-authoring` 下仅保留内部验证记录与夹具；它们不作为读者下载内容。

## 官方资料与技术边界

| 主题 | 核对资料 | 本次明确的边界 |
| --- | --- | --- |
| 安装与进程 | [安装](https://nginx.org/en/linux_packages.html)、[入门](https://nginx.org/en/docs/beginners_guide.html) | 独立前缀实例与 systemd 默认服务分开操作 |
| 站点、路径与文件 | [请求处理](https://nginx.org/en/docs/http/request_processing.html)、[core 模块](https://nginx.org/en/docs/http/ngx_http_core_module.html) | 平级 location 匹配、root 拼 URI、alias 替换前缀；区分 include 与运行前缀 |
| 跳转与改写 | [rewrite](https://nginx.org/en/docs/http/ngx_http_rewrite_module.html)、[map](https://nginx.org/en/docs/http/ngx_http_map_module.html)、[RFC 9110](https://www.rfc-editor.org/rfc/rfc9110.html) | return 与 rewrite 参数处理不同；区分 last/break、外部跳转与内部处理 |
| 代理 | [proxy 模块](https://nginx.org/en/docs/http/ngx_http_proxy_module.html)、[realip](https://nginx.org/en/docs/http/ngx_http_realip_module.html) | 实测三种 proxy_pass 路径；单层入口覆盖伪造链，多层入口需定义信任边界 |
| 调度 | [负载均衡](https://nginx.org/en/docs/http/load_balancing.html)、[upstream](https://nginx.org/en/docs/http/ngx_http_upstream_module.html) | 被动故障判断、连接复用与重试不等于主动探活或业务幂等 |
| TLS | [HTTPS](https://nginx.org/en/docs/http/configuring_https_servers.html)、[HTTP/2](https://nginx.org/en/docs/http/ngx_http_v2_module.html)、[Certbot](https://eff-certbot.readthedocs.io/en/stable/using.html#renewing-certificates) | 自签实验与公网签发分开；SNI、完整链、续期后重载与 HTTP/2 版本条件 |
| 实时响应 | [WebSocket](https://nginx.org/en/docs/http/websocket.html)、[代理缓冲](https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_buffering) | SSE 不升级协议；区分响应缓冲、请求缓冲与上游读空闲超时 |
| 压缩与缓存 | [gzip](https://nginx.org/en/docs/http/ngx_http_gzip_module.html)、[headers](https://nginx.org/en/docs/http/ngx_http_headers_module.html)、[RFC 9111](https://www.rfc-editor.org/rfc/rfc9111.html) | 使用 GET 验证压缩；版本资源长缓存；解释 no-cache/no-store 与 add_header 默认继承 |
| 共享缓存 | [proxy cache](https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_cache) | 同时禁止读取和写入私有请求；尊重上游响应头，不强行缓存 Set-Cookie |
| 访问与限流 | [access](https://nginx.org/en/docs/http/ngx_http_access_module.html)、[auth_basic](https://nginx.org/en/docs/http/ngx_http_auth_basic_module.html)、[limit_req](https://nginx.org/en/docs/http/ngx_http_limit_req_module.html)、[limit_conn](https://nginx.org/en/docs/http/ngx_http_limit_conn_module.html) | 不用 return 伪造经过访问阶段的测试；按可信来源计数 |
| 日志 | [log 模块](https://nginx.org/en/docs/http/ngx_http_log_module.html) | JSON 转义、上游多值字段、敏感查询、长连接结束后记录与日志轮转 |

## 配置实跑

验证程序为本地脚本 `outputs/nginx-authoring/verify-examples.mjs`。结果：[example-validation.json](validation/example-validation.json)。

使用从 nginx.org 下载的官方 Nginx 1.30.8 Windows 构建，先检查配置，再运行本机请求。仅为测试替换绝对路径，配置语义保持一致。17 项行为检查通过，覆盖两类站点与路径映射、重载、跳转参数、三种代理路径、两个后端与故障切换、本地证书信任验证、WebSocket 握手、逐条 SSE、gzip/304、MISS/HIT/BYPASS、IP 规则、基础认证、限速及 502/504 JSON 日志。

当前环境没有可用的 WSL Linux。Linux 的包安装、systemd、文件所有权与强制访问策略、公网 ACME 签发、生产负载和完整聊天业务均未做集成实测，正文按官方资料说明前提，不能把上述本机验证称为生产 Linux 全环境验收。

## 封面审核

12 张独立 1536 × 1024 封面均使用内置 image_gen，并同时传入仓库规定的两张参考图。原始提示词见 [cover-prompts.json](cover-prompts.json)，修复提示词见 [cover-repair-prompts.json](cover-repair-prompts.json)，最终选择、哈希和逐张审核见 [cover-review.json](cover-review.json)。成品在 `src/content/posts/nginx/images/`，转为 WebP；原 PNG 保留在生成目录。

### HTTPS 封面手部

用户指出原图画面左侧扶玻璃罩的手指异常，原稿撤回。修复稿完整调整双手：一只手握住顶钮，另一只掌心向下平放桌面，玻璃罩侧壁的旧手指已移除。最终稿按原尺寸、手部局部和约 300px 缩略图复核。

### 代理缓存封面手部

用户指出原图触碰兔耳的手指异常，原稿撤回。修复稿将该手完整重画为平放桌面，另一只手扶模具，兔耳附近旧指形已移除。最终稿按原尺寸、手部局部和约 300px 缩略图复核。

### 入门篇封面双臂

用户随后指出入门篇双手疑似从同一袖口分叉，最初通过结论撤回。第一轮重画分开了双臂，但按开关的手指仍被用户指出异常，该中间稿也撤回。第二轮保持两条手臂独立连接，把靠台灯的手改为自然平放桌面，台灯保持亮起。最终稿按整图、双臂局部、双手局部和与参考图并排的 300px 缩略图复核。来源、撤回原因和两轮完整提示词见 [入门篇修复记录](getting-started-cover-repair.json)。

## 站点验收

构建环境没有 `npx` 命令，使用仅作用于本次命令 PATH 的 `outputs/nginx-authoring/bin/npx.cmd` 将项目已有的 `npx tsx` 调用转到 `pnpm exec tsx`，没有修改 package.json 或系统 PATH。

`pnpm check`、`pnpm type-check`、`pnpm build` 与 `pnpm test:content` 均运行。首次构建成功但沙箱限制字体服务访问，随后为字体效果进行允许网络访问的构建。结果和桌面／手机截图在 `outputs/nginx-authoring/`；浏览器检查涵盖问题表、阅读顺序、文章跳转、系列返回、下载入口移除、封面、明暗主题与页面宽度。

首次验收中三项站点命令、内容顺序回归 6/6、配置行为检查 17/17、桌面与手机浏览器场景 2/2 通过。按用户反馈移除下载内容并修复入门篇封面后，重新运行相关验收；后续结果以 [内容审计](validation/content-audit.json)、[浏览器审计](validation/browser-audit.json)与 [构建日志](validation/build.log)为准。构建中保留项目既有的空内容集合、字体不支持 600 字重等提示，未更改这些无关配置。

本地预览：[问题导航](http://127.0.0.1:4348/lueurs-sous-la-pluie/nginx/)。桌面 [问题表截图](validation/screenshots/desktop-question-index.png)，手机 [问题表截图](validation/screenshots/mobile-question-index.png)。

## 本次调整后的复验

移除下载内容、补全正文示例和替换入门篇封面后，`pnpm check`、`pnpm type-check`、`pnpm build` 均通过；新增的 5 个正文独立后端示例实跑通过，17 项 Nginx 行为检查再次通过。内容审计为 12 篇、12 张独立封面、13 个相关内部路由。桌面与手机浏览器检查均通过，已确认下载地址返回 404、页面没有下载入口，并且实际加载的修复封面与本次构建文件哈希一致，未加载已撤回的旧封面。

独立示例结果见 [inline-validation.json](validation/inline-validation.json)。修复封面的桌面 [截图](validation/screenshots/desktop-getting-started-repaired.png)与手机 [截图](validation/screenshots/mobile-getting-started-repaired.png)已保存。

## 隐藏文末版权协议卡片

按用户要求，12 篇 Nginx 文章均设置 `showLicense: false`，文末不再显示标题、文章地址、作者、发布日期与 CC 协议组成的卡片。使用已有文章级开关实现。`pnpm check`、`pnpm type-check`、`pnpm build` 通过；构建产物 12/12 均无 `license-container`，HTTPS 文章桌面与手机预览也已确认隐藏。结果见 [license-card-audit.json](validation/license-card-audit.json)，截图为 [桌面](validation/screenshots/desktop-https-no-license-card.png)与[手机](validation/screenshots/mobile-https-no-license-card.png)。
