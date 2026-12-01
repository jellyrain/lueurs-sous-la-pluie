# Linux 与 Shell 迁移记录

迁移日期：2026-12-01。来源固定为 jellyrain/learn 的 `254f4d7a7849bcfd8001771e8bb89d899a74f238` 快照，与前批相同。`Linux&Shell` 栏目的 HTML 文件集合与 sitemap 一致，共 16 页；14 页整理为 30 篇，另 2 页数据库安装笔记按确认方案延后。范围包括日常命令与基础系统管理，保留 Linux、Shell 两个分类，不以某个发行版贯穿教程。

30 篇正文已写入：Linux 17 篇、Shell 13 篇，通过 `series` / `seriesOrder` 组成五个连续阅读序列。`published` 使用迁移日期，`showLicense` 均为 `false`，`sourceLink` 保留主要来源；其他合并来源记录在下表及[来源清单](linux-shell-migration/source-map.json)，不能只按 `sourceLink` 唯一值计数。旧站原始发布日期未知。

## 系列与阅读入口

| 分类 | 系列 | 篇数 | 第一篇 |
| --- | --- | ---: | --- |
| Linux | Linux 日常操作 | 7 | [Linux：认识终端、命令与工作环境](../src/content/posts/linux/intro.md) |
| Linux | Linux 账户与系统管理 | 5 | [Linux：管理用户、组与 sudo 权限](../src/content/posts/linux/users.md) |
| Linux | Linux 网络、服务与软件 | 5 | [Linux：排查地址、路由、解析与端口](../src/content/posts/linux/network.md) |
| Shell | Bash 脚本与自动化 | 8 | [Bash：选择解释器并运行脚本](../src/content/posts/shell/executing.md) |
| Shell | 命令行文本处理 | 5 | [文本处理：提取字段、排序与去重](../src/content/posts/shell/columns.md) |

## 旧页与新文章的对应关系

旧页路径相对于旧站 `/learn/Linux&Shell/`。《Linux 命令》按文件操作、账户权限、进程、磁盘、定时和网络等任务拆开；《文本处理》拆成五篇。Vim 原页只有学习网站外链，本次补写完整的编辑练习。

| 新文章 | 系列顺序 | 对应旧页 |
| --- | --- | --- |
| [Linux：认识终端、命令与工作环境](../src/content/posts/linux/intro.md) | Linux 日常操作 · 1 | `Linux/Linux概述`<br>`Linux/Linux命令` |
| [Linux：沿着路径找到文件](../src/content/posts/linux/paths.md) | Linux 日常操作 · 2 | `Linux/Linux文件与目录结构`<br>`Linux/Linux命令` |
| [Linux：创建、复制与整理文件](../src/content/posts/linux/files.md) | Linux 日常操作 · 3 | `Linux/Linux命令` |
| [Linux：查看文本并追踪日志](../src/content/posts/linux/reading.md) | Linux 日常操作 · 4 | `Linux/Linux命令` |
| [Linux：按名称、内容与属性查找文件](../src/content/posts/linux/finding.md) | Linux 日常操作 · 5 | `Linux/Linux命令` |
| [Linux：打包、压缩与还原文件](../src/content/posts/linux/archives.md) | Linux 日常操作 · 6 | `Linux/Linux命令` |
| [Vim：编辑并保存文本文件](../src/content/posts/linux/vim.md) | Linux 日常操作 · 7 | `Linux/vim` |
| [Linux：管理用户、组与 sudo 权限](../src/content/posts/linux/users.md) | Linux 账户与系统管理 · 1 | `Linux/Linux命令` |
| [Linux：读懂文件与目录权限](../src/content/posts/linux/permissions.md) | Linux 账户与系统管理 · 2 | `Linux/Linux命令` |
| [Linux：查看进程并发送信号](../src/content/posts/linux/processes.md) | Linux 账户与系统管理 · 3 | `Linux/Linux命令` |
| [Linux：检查磁盘空间与挂载关系](../src/content/posts/linux/storage.md) | Linux 账户与系统管理 · 4 | `Linux/Linux命令` |
| [Linux：安排定时任务并核对运行环境](../src/content/posts/linux/scheduled.md) | Linux 账户与系统管理 · 5 | `Linux/Linux命令` |
| [Linux：排查地址、路由、解析与端口](../src/content/posts/linux/network.md) | Linux 网络、服务与软件 · 1 | `Linux/Linux网络配置和系统配置`<br>`Linux/Linux命令` |
| [Linux：用 systemd 管理服务与日志](../src/content/posts/linux/services.md) | Linux 网络、服务与软件 · 2 | `Linux/Linux网络配置和系统配置` |
| [Linux：理解软件包、仓库与依赖](../src/content/posts/linux/packages.md) | Linux 网络、服务与软件 · 3 | `Linux/Linux包管理器` |
| [Linux：配置网络连接与主机名](../src/content/posts/linux/configuration.md) | Linux 网络、服务与软件 · 4 | `Linux/Linux网络配置和系统配置` |
| [Linux：区分监听端口、防火墙与访问控制](../src/content/posts/linux/firewall.md) | Linux 网络、服务与软件 · 5 | `Linux/Linux网络配置和系统配置`<br>`Linux/Linux命令` |
| [Bash：选择解释器并运行脚本](../src/content/posts/shell/executing.md) | Bash 脚本与自动化 · 1 | `Shell/Shell概述`<br>`Shell/基础` |
| [Bash：用变量、引号与环境传递数据](../src/content/posts/shell/variables.md) | Bash 脚本与自动化 · 2 | `Shell/变量` |
| [Bash：读取参数与交互输入](../src/content/posts/shell/parameters.md) | Bash 脚本与自动化 · 3 | `Shell/变量`<br>`Shell/获取控制台输入` |
| [Bash：展开字符串、数组与整数表达式](../src/content/posts/shell/expansions.md) | Bash 脚本与自动化 · 4 | `Shell/变量`<br>`Shell/运算符` |
| [Bash：用判断与循环处理一组文件](../src/content/posts/shell/control.md) | Bash 脚本与自动化 · 5 | `Shell/流程控制`<br>`Shell/运算符` |
| [Bash：用函数组织步骤并返回结果](../src/content/posts/shell/functions.md) | Bash 脚本与自动化 · 6 | `Shell/函数` |
| [Bash：连接输入输出、重定向与管道](../src/content/posts/shell/streams.md) | Bash 脚本与自动化 · 7 | `Linux/Linux命令`<br>`Shell/变量` |
| [Bash：检查失败并清理临时文件](../src/content/posts/shell/automation.md) | Bash 脚本与自动化 · 8 | `Shell/基础`<br>`Shell/流程控制`<br>`Shell/函数` |
| [文本处理：提取字段、排序与去重](../src/content/posts/shell/columns.md) | 命令行文本处理 · 1 | `Shell/文本处理`<br>`Linux/Linux命令` |
| [grep：按模式筛选文本行](../src/content/posts/shell/grep.md) | 命令行文本处理 · 2 | `Shell/文本处理`<br>`Linux/Linux命令` |
| [sed：选取行并替换文本](../src/content/posts/shell/sed.md) | 命令行文本处理 · 3 | `Shell/文本处理` |
| [awk：按记录与字段统计文本](../src/content/posts/shell/awk.md) | 命令行文本处理 · 4 | `Shell/文本处理` |
| [awk：用数组、函数与脚本处理数据](../src/content/posts/shell/awk-programs.md) | 命令行文本处理 · 5 | `Shell/文本处理` |

## 延后与环境相关内容

| 旧页或旧做法 | 本次处理 |
| --- | --- |
| `Linux/CentOS 7 安装软件/mysql 5.7` | 留到数据库专题，重新核对版本、安装源与认证配置；本批没有宣称该页已迁移。 |
| `Linux/CentOS 7 安装软件/oralce 11g` | 保留旧地址原拼写，留到数据库专题，不复用旧静默安装脚本。 |
| CentOS 7 下载、固定 `ifcfg-ens33` 与旧 YUM 镜像覆盖步骤 | 不作为通用实验环境；正文先识别工具与管理组件，再讲 APT/DNF、NetworkManager/systemd-networkd 的各自前提。 |
| 修改系统时间、分区、卸载用户与关闭防护 | 保留概念与操作边界；日期读取与定时任务、只读分区查询、练习用户管理和针对性规则分别讲解，不将旧机器配置当作通用起手步骤。 |

`sh` 与 Bash、通用 awk 与 gawk、GNU 扩展与其他实现均在对应正文中区分。`systemctl enable` 不等于启动，cron 的日与星期组合不等于交集，Linux load 不等于 CPU 使用率，`export` 不等于提升为全局变量。详见[技术事实核对](linux-shell-fact-check.md)与[最初的可移植边界研究](linux-shell-portability-research.md)。

## 图片与示例

已对 16 个旧页的 `.theme-doc-markdown` 同时检查 `img[src]`、图片附件 `a[href]`：均为零，无需迁移原技术图片。可提交的来源清单记录逐页字符数及两类图像计数；原始提取正文和 sitemap/HTML 集合核查保存在本地 `outputs/linux-shell-review/inventory.json`、`verification.json`。

每篇已配独立的 3:2 原创封面，共 30 张，均为 1536 × 1024；全部已转换为 WebP 并放入对应文章的 images 目录。原聊天使用内置绘图工具生成，本轮沿用并逐张打开原尺寸 PNG，检查肩、肘、腕与可见手掌、握持及遮挡，未发现额外肢体。[提示词清单](linux-shell-migration/cover-prompts.json)记录场景和两张参考图，[逐张验收与文件摘要](linux-shell-migration/cover-review.json)记录结果；生产构建新增 30 条 LQIP，旧条目没有改动或删除。

可下载的 Bash 与 awk 程序及样例数据放在 [public/examples/linux-shell](../public/examples/linux-shell/README.md)，说明对应文章、运行方式及环境要求。[示例实跑记录](linux-shell-examples-validation.md)列明环境和范围：237 项检查通过，其中包括 162 个代码块的 Bash 语法检查、7 份正文与下载程序的一致性检查和 68 项实跑；另有 1 项 Windows 原生符号链接能力检查跳过。已修复文件名为 `-` 时被 sort 当作标准输入的问题，正文与下载脚本同步。Linux 账户、挂载、systemd、包管理、网络及防火墙等管理步骤按官方语义核对；本批没有进行真实 Linux 系统管理集成测试。

## 交付检查

来源与元数据核查已通过：16 个来源中 14 个有文章落点、2 个有延后说明；30 篇的标题、分类、slug、series、seriesOrder、主要 sourceLink、showLicense 与清单一致，五个系列顺序均从 1 连续递增，正文没有迁移过程说明。

2026-12-01 交付验收完成：

- `pnpm check`：263 个文件，0 error、0 warning、0 hint；`pnpm type-check` 通过。
- `pnpm build` 通过：生成 128 页，Pagefind 索引 98 页；30 篇与全部静态示例输出齐全。当前运行环境缺少 npx，构建使用本地已有的 npx → pnpm exec 适配加入本次命令 PATH，未更改项目脚本。
- 渲染 HTML 中的 185 个正文本地链接（包括标题锚点）、6 篇文章的 10 个下载链接均有效，30 张封面引用有效，30 篇均无文末许可卡片。5 个系列目录及前后导航顺序正确；Linux 17、Shell 13 的分类入口与首页全部 10 页分页可达全部新文章。
- 浏览器实际打开 Linux 分类与 Shell 分类，从分类进入文章，展开系列目录，查看正文表格、代码与封面，核对下载地址并通过首页下一页进入第 2 页。页面没有横向整页溢出，宽表在自己的容器内滚动。截图保存在本地 `outputs/linux-shell-migration/screenshots/`。

本地阅读入口：[Linux 日常操作](http://127.0.0.1:4336/lueurs-sous-la-pluie/posts/linux/intro/)、[Bash 脚本与自动化](http://127.0.0.1:4336/lueurs-sous-la-pluie/posts/shell/executing/)。预览服务需保持运行；构建日志与完整核查结果保存在本地 outputs 目录。本批内容与验收已完成。
