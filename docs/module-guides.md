# 模块问题导航

全部 20 个现有分类使用共用模板生成独立导航页，覆盖 212 篇公开文章。总入口为 `/guides/`；Nginx 原有的 `/nginx/` 地址保留。

| 模块 | 地址 | 文章数 | 阅读分组 |
| --- | --- | --- | --- |
| Git | `/git/` | 13 | Git 入门与分支 |
| Markdown | `/markdown/` | 1 | Markdown 写作入门 |
| 正则表达式 | `/regex/` | 3 | 正则表达式入门与提取 |
| XPath | `/xpath/` | 3 | XPath 定位与提取 |
| Linux | `/linux/` | 17 | 日常操作 → 账户与系统管理 → 网络、服务与软件 |
| Shell | `/shell/` | 13 | Bash 脚本与自动化 → 命令行文本处理 |
| Java | `/java/` | 50 | 语言基础 → 标准库与并发 → Java 8–24 新特性 |
| Maven | `/maven/` | 6 | Maven 项目构建 |
| pnpm | `/pnpm/` | 8 | pnpm 项目依赖管理 |
| Docker | `/docker/` | 16 | Docker 从入门到部署 |
| 企业微信 | `/wecom/` | 8 | 企业微信应用与消息推送 |
| Nginx | `/nginx/` | 12 | Nginx 部署与查阅 |
| Hadoop | `/hadoop/` | 4 | Hadoop 入门与集群搭建 |
| HDFS | `/hdfs/` | 10 | 原理与文件操作 → 生产运维与优化 |
| MapReduce | `/mapreduce/` | 9 | 编程与执行 → 数据处理 |
| YARN | `/yarn/` | 5 | 资源管理与调度 |
| Hive | `/hive/` | 17 | 入门与数据管理 → 查询与分析 → 函数与窗口 → 优化与存储 |
| ZooKeeper | `/zookeeper/` | 2 | 原理与部署 |
| 系统设计 | `/system-design/` | 5 | 唯一 ID 的生成与选择 |
| 项目交付与经营管理 | `/management/` | 10 | 项目交付与经营实践 |

## 实现

- `src/pages/[module].astro` 构建时读取公开文章，为注册模块生成页面。
- `src/components/pages/ModuleGuidePage.astro` 渲染共用的问题表、系列跳转和阅读目录，支持明暗主题与手机宽度。
- `src/data/module-guides/` 保存模块定义以及逐篇编写的问题、关键词。Nginx 复用已有的 `src/data/nginx-guide.ts` 问题数据。
- `src/utils/module-guide-utils.ts` 将问题与实际文章 ID 对应，先按系列阅读顺序、再按 `seriesOrder` 排列。标题、描述和文章地址取自内容集合，不在问题数据中重复维护。
- `src/pages/guides/index.astro` 提供模块总入口。文章菜单、分类页、系列页和每篇文章的 SeriesNav 都提供入口。

Java 的内容文件位于多个源码目录，但实际文章 ID 使用 `java/...`；问题映射使用 Astro 内容集合中的实际 ID。不能直接用磁盘相对路径生成文章地址。

## 后续维护

修改已有文章标题或简介时，导航随内容集合自动更新。新增文章时，为对应模块添加一个 `topic(id, question, ...keywords)`，并设置正确的文章分类、系列与 `seriesOrder`。新增模块还需在 `src/data/module-guides/index.ts` 注册。

缺失文章、指向草稿的映射、重复 ID、已发布但没有问题索引的文章都会在构建时报告错误。多个系列的阅读先后通过模块定义中的 `seriesReadingOrder` 明确约定。导航页不是文章，不计入文章篇数。

## 首次验证（17 个模块）

2026-12-13 企业微信模块补充网页登录、回调、通讯录、JS-SDK、群机器人及部署六篇后，当前共 20 个模块、212 篇文章，详见[补充交付记录](wecom-authoring/supplement.md)。此前 2026-12-12 的两篇教程记录见[首次交付](wecom-authoring/README.md)；2026-12-08 的 pnpm 模块新增 8 篇，完整构建、16 个桌面／手机文章场景及导航往返均通过，见 [pnpm 验证记录](pnpm/README.md)。以下保留最初 17 个模块的验收记录。

`pnpm check`、`pnpm type-check`、`pnpm build` 通过。构建生成 237 页，原有内容和图片继续使用。

`pnpm test:content` 包含新增组装逻辑的 5 项 Node 测试和原有内容排序的 6 项回归测试，11 项均通过。数据盘点覆盖 17 个模块、180 篇文章，构建产物核对了 180 条问题链接、180 条阅读链接以及 180 个文章返回入口。

桌面与手机共 34 组模块检查通过，包含问题表数量、分组跳转、阅读顺序、文章往返、总导航返回以及页面宽度。分类页和系列页入口一并验证，明暗主题保留截图。结果与截图在 `outputs/module-guides/`：

- [数据核对](module-guides/validation/data-audit.json)
- [构建内容核对](module-guides/validation/content-audit.json)
- [浏览器检查](module-guides/validation/browser-audit.json)
- [桌面与手机菜单入口检查](module-guides/validation/menu-audit.json)
- [构建日志](module-guides/validation/build.log)
- [桌面总导航](module-guides/validation/screenshots/desktop-all-modules.png)
- [手机总导航](module-guides/validation/screenshots/mobile-all-modules.png)

本地预览：[全部模块导航](http://127.0.0.1:4348/lueurs-sous-la-pluie/guides/)。

“文章 → 问题导航”菜单在桌面与手机上均已验证。手机菜单会根据当前页面自动展开所属分组，检查脚本按实际 `aria-expanded` 状态决定是否展开，避免重复点击将分组收起。
