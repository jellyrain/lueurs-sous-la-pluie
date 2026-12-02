# 旧站笔记迁移交接

旧站只剩 Docusaurus 构建后的 HTML，来源是 [jellyrain/learn 的 gh-pages 分支](https://github.com/jellyrain/learn/tree/gh-pages)。此前已完成 Git 13 篇、Markdown 1 篇、正则表达式 3 篇、XPath 3 篇，以及 Hadoop 模块 47 篇，共 67 篇，逐篇有独立封面；Git 的 15 张原技术示意图已保留。Linux 17 篇、Shell 13 篇现已完成，30 张独立封面、来源和元数据、示例实跑与交付验收均通过，详见 [Linux 与 Shell 记录](linux-shell-migration.md)；Java 与 Maven 本轮 56 篇也已完成，详见 [Java 与 Maven 记录](java-migration.md)；计入现有管理专题 10 篇后，当前文章总数为 163 篇。接下一批时，先看两篇成品：[《Git：检查修改并创建提交》](../src/content/posts/git/recording-changes.md)展示命令、输出和表格怎么排，[《Git：把功能分支接到新的起点》](../src/content/posts/git/rebasing.md)展示连续多张图怎么配合讲解。

Git 系列于 2026-12-01 按现行写作规范改写，以 `notes`、`README.md` 和 `main` 串联基础示例，切换分支统一使用 `switch`。阅读顺序为：提交模型 → 配置 → 建仓库 → 记录修改 → 查询历史 → 撤销 → 远程同步 → 创建与合并分支 → 分支管理 → 远程分支与上游 → 变基 → 开发与发布流程 → 别名。所有原有文章 URL、独立封面和技术示意图保留，顺序以各篇 `seriesOrder` 为准。

## 已迁移栏目与拆篇关系

2026-11-30 的 Markdown、正则表达式、XPath 迁移使用同一快照 `254f4d7a7849bcfd8001771e8bb89d899a74f238`。已核对该快照的 `sitemap.xml`、栏目目录和页面侧栏：每栏各有“基础/高级”（Markdown 为“基本/进阶”）两页。六页正文中的图片与图片附件均为零，也没有空白页或嵌入附件。

| 旧站页面 | 新文章，按阅读顺序 |
| --- | --- |
| Markdown 基本语法、Markdown 进阶语法 | [把笔记写成清楚的文档](../src/content/posts/markdown/syntax.md)，进阶页较短，合并其中的脚注和引用式链接 |
| 正则表达式（基础） | [字符、次数与匹配范围](../src/content/posts/regex/basics.md)；断言内容移到系列第 3 篇 |
| 正则表达式（高级） | [分组与提取](../src/content/posts/regex/groups.md)；断言内容与基础页合并为[断言与条件检查](../src/content/posts/regex/lookarounds.md) |
| XPath（基础） | [沿着文档找到节点](../src/content/posts/xpath/paths.md)、[从当前节点寻找周围节点](../src/content/posts/xpath/axes.md) |
| XPath（高级） | [用 Python 提取网页数据](../src/content/posts/xpath/extraction.md)，位置筛选等共同概念也并入前两篇 |

合并或拆分时，`sourceLink` 保留主要来源；其他来源与对应关系记录在本表中。因此，不能只按 `sourceLink` 唯一值计数判断是否漏迁。`outputs/learn-migration-20261130/旧站笔记迁移清单.xlsx` 是本批开始前的清点快照，不代表当前迁移状态。

本批已纠正影响运行结果的旧说法：Markdown 替代文本不等于图注；正则 `+` 包含一次、字符类 `[Tt]` 不含竖线、`m` 不让点匹配换行；XPath 的上下文、奇偶位置、元素与任意节点、原子值与节点、`following/preceding` 的边界均已区分。Python 示例统一为 XPath 1.0 与 `lxml`，正则示例统一为 JavaScript，并给出运行结果。

## 确认迁移范围

1. 在同一份旧站快照中，用 `sitemap.xml` 和栏目下的 `index.html` 清点页面，用侧栏还原阅读顺序。正文在 `.theme-doc-markdown`。遇到只有标题的页面，先查附件和嵌入内容；确实为空就在清点结果中标明。
2. 将旧页面 URL 与现有文章的 `sourceLink` 对照。比较时解码 URL 路径并统一末尾斜杠。即便订正了标题错字，也保留原来的来源地址和已有文章 URL。迁移清单是生成当时的快照，续做时以当前文章为准。
3. 同时检查正文的 `img[src]` 和指向图片的 `a[href]`。旧站《分支开发工作流》的第二张图藏在附件链接里，单数图片标签会漏掉。把原图放入对应文章目录下的 `images/`，在讲到它的步骤旁引用，图注写清读者该看哪里。

## 把笔记排成能读、能查的文章

正文遵循[文章写作规范](../AGENTS.md#article-writing)。

- 开头交代读者遇到的问题。按操作顺序分小节，比较选项时用表格，命令和终端输出分开放。原笔记里的命令、条件、例子和示意图都要有落点。遇到影响操作结果的旧说法，核对官方文档后再改写。
- 留意格式本身携带的信息。例如 `git status -s` 靠前两列的位置表示状态。代码块保留真实空格，解释表用 `·M` 和 `M·` 标出空位，并说明记号含义。
- `category` 填具体主题，例如 `Git`。同一阅读序列用 `series` 和 `seriesOrder` 排序。迁移文章逐篇设 `showLicense: false` 隐藏文末 CC 卡片，保留 `sourceLink` 供后续核对。Git 这批的 `published` 使用迁移日，旧站原始发布日期未知。
- 一篇配一张独立的 3:2 原创二次元横图。先从正文提取一个能看见的动作，再按[封面指南](cover-art/README.md)使用两张参考图。例如《获取 Git 仓库》用燕子版画的原版和印件对应克隆。网站背景另有桌面 6 张横图、手机 6 张独立竖图，题材是原创人物和雨景；背景与文章封面各自维护。[背景配置](../src/config/backgroundWallpaper.ts)

## 交付前核对

对照旧站页面集合与新文章的 `sourceLink`，核实每篇有对应文章、独立封面，正文里的原图和图片附件都已还原。执行 `pnpm check`、`pnpm type-check`、`pnpm build`。打开本地构建预览，从分类和分页卡片进入文章，检查系列顺序、封面、正文图与文末显示。抽一篇在实际宽度下读过代码和表格，再交付可打开的预览或截图。

## Hadoop 模块（2026-12-01）

整个 Hadoop 栏目已覆盖：同一快照中的 74 个旧页整理为 47 篇，分为 Hadoop 4、HDFS 10、MapReduce 9、YARN 5、Hive 17、ZooKeeper 2。来源映射、合并与拆篇关系、图片和验证说明见 [Hadoop 模块迁移记录](hadoop-migration.md)；版本语义与原文问题的官方核对见 [资料核对](hadoop-fact-check.md)。全部 71 张去重技术图片已引用，47 篇各有独立封面；正文不包含迁移过程说明。

## Linux 与 Shell（2026-12-01）

同一快照中的 `Linux&Shell` 栏目共 16 个旧页，HTML 与 sitemap 集合一致。14 页整理为 Linux 17 篇、Shell 13 篇，共 30 篇，分为 Linux 日常操作（7）、Linux 账户与系统管理（5）、Linux 网络、服务与软件（5）、Bash 脚本与自动化（8）、命令行文本处理（5）五个系列。每篇保留主要 `sourceLink` 并设置 `showLicense: false`；全部合并来源见[来源清单](linux-shell-migration/source-map.json)。

用户已确认范围为日常命令与基础系统管理，不绑定 CentOS 7 或另一默认发行版。正文按 GNU、Bash、awk/gawk、systemd、包管理器及网络管理组件说明前提。Vim 原页只有外链，本次已补写完整入门；MySQL 5.7 和 Oracle 11g 旧安装页延后至数据库专题，不能计为已迁移。16 页正文中的原技术图片与图片附件均为零。

来源、系列顺序、元数据与正文规范、30 张封面、示例检查、构建及浏览器验收均已通过，最终结果见 [Linux 与 Shell 迁移记录](linux-shell-migration.md)。示例在 Windows/MSYS 的 Bash 与 GNU 工具环境实跑，未做 Linux 系统管理集成测试。技术勘误与适用边界见 [事实核对](linux-shell-fact-check.md)。

## Java 与 Maven（2026-12-02）

固定快照 Java 栏目 37 个旧页全部覆盖，合并与拆分形成 39 篇有旧来源的文章，另补 Java 9–24 共 16 篇与 Maven 4 候选版 1 篇，总计 56 篇。四系列为 Java 语言基础 18、Java 标准库与并发 15、Java 版本新特性 17、Maven 项目构建 6；分类为 Java 50、Maven 6。按用户要求，版本文章精确命名为《Java 8 新特性》至《Java 24 新特性》，每版独立成篇。所有来源、合并拆分关系、阅读顺序与新增状态见[来源映射](java-migration/source-map.json)及[迁移记录](java-migration.md)。

Maven 使用核对日最新稳定版 3.10.2，并另写 4.0.0-rc-7 候选版。Java 以 JDK 24 为边界，正式、预览、孵化与实验状态分清；53 份独立 Java 主例在 JDK 24.0.2 按相应 release 编译并运行，Maven 的构建、测试、多模块、依赖、Wrapper、Toolchains 与 Java 17 profile，以及候选版两种 POM 均实际验证。此结果不等于实测 Java 8–23 的每一个原生运行时。

11 张原技术图全部保留并引用，包括两张内嵌 PNG；原 iterator.bmp 保留并另转无损 PNG 展示。56 篇各有独立 3:2 封面，均用指南两张参考图生成。初次人物结构审核漏掉的五张手部问题已按用户反馈重画，旧通过结论撤回，最终成品完成原尺寸、局部与 300px 缩略图复核，详见[五张修复记录](java-migration/cover-repair-20261202.json)。[封面 prompt](java-migration/cover-prompts.json)与[逐张审核](java-migration/cover-review.json)已同步。

元数据、37 旧路由、11 原图、56 独立封面、系列顺序、49 下载链接、全站 slug、三项站点命令和构建后导航全通过。浏览器从分类和分页进入文章，桌面及手机共 10/10 场景通过，保留 58 张截图；记录与本地阅读入口见[最终交付](java-migration.md#最终交付与预览)。后续发布状态以仓库提交与 Pages 部署记录为准。

《Java：定位文件并整理目录》随后按用户反馈单独重画完整取书手臂，前三张中间稿均撤回，最终改为左手掌侧可见的指书动作。新成品与已完成的站点验证见[手臂后续返修记录](java-migration/cover-arm-repair-20261202.json)；此前五张修复记录保留为历史，其余四张未改。

2026-12-03 后续验收完成：三项站点命令、严格内容审计、6/6 排序回归及桌面／手机 8/8 浏览器场景通过；Java 50 篇分类已按语言基础 → 标准库与并发 → Java 8–24 排序，导航头像亮暗主题均为彩色，封面资源与构建一致。验证记录与截图见[后续浏览器记录](../outputs/java-followup-20261202/preview-audit.json)。生成日期仍为 2026-12-02，发布结果以 Git 历史和 Pages 部署记录为准。
