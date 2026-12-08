# Docker 系列交付记录

16 篇文章位于 `src/content/posts/docker/`，发布日期为 2026-12-08，分类为 Docker，系列为“Docker 从入门到部署”。`seriesOrder` 为 1–16，沿用现有文章的 `showLicense: false` 与独立封面方式。

## 阅读目录

| 顺序 | 文件 | 主题 |
| --- | --- | --- |
| 1 | `concepts.md` | 镜像、容器、仓库与隔离边界 |
| 2 | `installation.md` | Desktop、Ubuntu Engine 与安装验证 |
| 3 | `containers.md` | 运行、停止、进入和重建容器 |
| 4 | `images.md` | 标签、摘要与镜像归档 |
| 5 | `storage.md` | 命名卷、绑定挂载与权限 |
| 6 | `networking.md` | 服务名、端口与宿主访问 |
| 7 | `dockerfile.md` | 上下文、镜像构建与启动指令 |
| 8 | `build-optimization.md` | 多阶段、缓存与构建密钥 |
| 9 | `registry.md` | 镜像发布与本机仓库 |
| 10 | `compose.md` | 多服务、项目与持久化 |
| 11 | `compose-configuration.md` | 插值、secret、健康检查与配置合并 |
| 12 | `java-web.md` | Java、Maven、JDBC 与 PostgreSQL 完整实例 |
| 13 | `troubleshooting.md` | 日志、状态、退出码与连接排查 |
| 14 | `backup-upgrade.md` | PostgreSQL 备份恢复与应用升级回退 |
| 15 | `resources.md` | 资源约束、日志轮转与空间清理 |
| 16 | `security.md` | 非 root、只读目录与最小权限 |

## 导航与资源

新增 [Docker 导航定义](../../src/data/module-guides/docker.ts)，在现有 [模块注册表](../../src/data/module-guides/index.ts)中注册。沿用 `[module].astro` 与 `ModuleGuidePage.astro`，自动提供 `/docker/` 的问题索引及阅读目录，并接入 `/guides/`、分类、系列页和文章内的系列导航。

每篇正文也提供“按问题查阅本系列”链接。正文使用相对链接，适配站点 `/lueurs-sous-la-pluie/` 子路径；不能改成跳过子路径的 `/docker/` 或 `/posts/...`。

Java 示例源文件位于 [public/examples/docker/java-web](../../public/examples/docker/java-web/README.md)，文章中完整展示必要文件。真实 `.env`、secret 与构建产物不在示例目录提交范围内。

16 张封面位于 `src/content/posts/docker/images/*-cover.webp`，均为 1536 × 1024，各自独立生成。使用内置 `image_gen.imagegen`，每次同时传入指南两张参考图；完整提示词见 [cover-prompts.json](cover-prompts.json)，原尺寸人物结构、手部接触与缩略图记录见 [cover-review.json](cover-review.json)。缩略图对照表见 [封面对照](validation/cover-contact-sheet.png)。

生成的 LQIP 只新增这 16 张封面的记录，未修改其他封面。

## 技术依据与验证边界

事实核对采用 Docker、Compose、Distribution、PostgreSQL 和 pgJDBC 的官方资料，具体链接置于各篇相关段落。示例固定教学版本，不将所选标签称为最新版本。PostgreSQL 17 的数据目录约定、初始化脚本只执行一次、应用回退与数据库恢复的区别均在正文说明。

当前宿主没有 Docker Engine 或可用 WSL 发行版，因此没有声称实际运行容器、数据库卷、仓库、备份恢复或容器安全约束。已完成的验证包括：

- `pnpm check`：0 errors、0 warnings、0 hints。
- `pnpm type-check`：通过。
- `pnpm build`：通过，Pagefind 索引 197 篇文章。
- `pnpm test:content`：现有 11 项测试通过。
- 元数据、16 篇顺序、正文链接、16 张独立 3:2 封面及 7 个 YAML 代码块检查通过；91 个 Bash 代码块经 `bash -n` 验证。
- 官方 Compose 2.39.4 的 8 项配置检查通过，覆盖完整示例、片段、变量转义及调试配置合并；客户端文件先与官方发布的 SHA-256 核对。这些检查不需要引擎，不等于容器运行验证。
- Maven 3.10.2 与 JDK 24.0.2 按 `release 21` 打包示例成功；本机 HTTP 的首页、健康、404、405、依赖不可用响应共 6 项通过。这不等于实测镜像内 Maven 3.9.11 或 Java 21 运行时。
- 11 个公共基础镜像标签已从 Docker Hub manifest 核对存在，并核对提供的 Linux 平台；摘要记录见 [image-tags.json](validation/image-tags.json)。
- 桌面 1440 × 1000 与手机 390 × 844 均通过导航和正文检查，各核对 16 篇页面响应，无页面脚本错误或整体横向溢出；截图位于 `validation/screenshots/`。
- 手机端另行确认表格可以横向滚动到第三列、Java 长代码块可以展开完整内容，共保存 18 张截图。

详细记录位于 [validation](validation/)，包括内容、Compose、本机 Java、浏览器结果及三项站点命令日志。临时验证工具、依赖与构建中间文件保留在本地 `outputs/docker-authoring/`，不随文章提交。

构建使用当前终端的 pnpm，并仅在该构建进程补入已经安装的 Node/npm 路径，让原有 `npx tsx` 脚本可执行；没有修改项目构建脚本、依赖或系统配置。构建中空 dynamic/projects、字体 600 字重等既有提示保留。

## 本地阅读

[Docker 问题导航](http://127.0.0.1:4349/lueurs-sous-la-pluie/docker/)

[第一篇](http://127.0.0.1:4349/lueurs-sous-la-pluie/posts/docker/concepts/)

[Java 部署实战](http://127.0.0.1:4349/lueurs-sous-la-pluie/posts/docker/java-web/)

预览进程随本次会话保留。以后可用 `pnpm preview --host 127.0.0.1 --port 4349` 重新启动。提交与发布状态以 Git 历史和 GitHub Pages 工作流记录为准。
