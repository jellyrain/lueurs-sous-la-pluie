# pnpm 教程交付与核对

编写日期：2026-12-08。新增 8 篇教程，分类为 `pnpm`，系列为 `pnpm 项目依赖管理`，顺序为 1–8。本地阅读：[问题导航与阅读目录](http://127.0.0.1:4358/lueurs-sous-la-pluie/pnpm/)。

## 正文与导航

| 顺序 | 文章 |
| --- | --- |
| 1 | [安装工具并启动第一个项目](../../src/content/posts/pnpm/getting-started.md) |
| 2 | [管理依赖与运行命令](../../src/content/posts/pnpm/dependencies-and-scripts.md) |
| 3 | [理解依赖存储与目录结构](../../src/content/posts/pnpm/storage-and-resolution.md) |
| 4 | [控制依赖版本与锁文件](../../src/content/posts/pnpm/versions-and-lockfile.md) |
| 5 | [用 Workspace 管理多个包](../../src/content/posts/pnpm/workspaces.md) |
| 6 | [统一版本并修补第三方依赖](../../src/content/posts/pnpm/dependency-fixes.md) |
| 7 | [管理安装脚本与构建权限](../../src/content/posts/pnpm/build-permissions.md) |
| 8 | [在 CI 中安装、检查与构建](../../src/content/posts/pnpm/continuous-integration.md) |

完整文件与操作步骤直接放在正文中，每篇提供独立准备步骤。`src/data/module-guides/pnpm.ts` 注册 8 个问题与关键词，接入共用模板、模块总导航、分类、系列和每篇 SeriesNav。站点现在有 19 个模块、204 篇公开文章。

## 版本与资料

示例使用官方 pnpm 12.23.0 Windows 原生程序、Node.js 24.22.3；TypeScript 固定 5.9.3。固定样例依赖用于复现，不声称是最新版本。文章区分应用的运行时条件与 pnpm 本身的安装条件。

| 主题 | 官方资料 | 核对要点 |
| --- | --- | --- |
| 安装与配置 | [安装](https://pnpm.io/installation)、[清单](https://pnpm.io/package_json)、[配置](https://pnpm.io/configuring) | 原生 pnpm 与应用运行时分开；项目安装设置放 YAML |
| 日常命令 | [add](https://pnpm.io/cli/add)、[run](https://pnpm.io/cli/run)、[exec](https://pnpm.io/cli/exec)、[pnx / dlx](https://pnpm.io/cli/pnx) | 增删依赖、脚本参数、本地工具与临时执行的区别 |
| 存储与解析 | [链接布局](https://pnpm.io/symlinked-node-modules-structure)、[linker 与文件导入](https://pnpm.io/settings/node-modules) | 导入不保证总是硬链接；隔离布局不是安全沙箱 |
| 版本与锁文件 | [install](https://pnpm.io/cli/install)、[update](https://pnpm.io/cli/update)、[peer 设置](https://pnpm.io/settings/peer-dependencies)、[SemVer 范围](https://github.com/npm/node-semver#ranges) | 精确直接版本不替代锁文件；冻结失败应修复开发分支文件 |
| 多包项目 | [Workspace](https://pnpm.io/workspaces)、[递归运行](https://pnpm.io/cli/recursive)、[筛选](https://pnpm.io/filtering) | 链接不等于编译；拓扑顺序；递归脚本默认不含根项目 |
| 依赖修补 | [Catalogs](https://pnpm.io/catalogs)、[解析配置](https://pnpm.io/settings/dependency-resolution)、[patch](https://pnpm.io/cli/patch)、[patch-commit](https://pnpm.io/cli/patch-commit) | 区分版本常量、解析替换、声明扩展、源码补丁 |
| 构建权限 | [构建设置](https://pnpm.io/settings/build)、[审批](https://pnpm.io/cli/approve-builds)、[重建](https://pnpm.io/cli/rebuild) | 本地压缩包允许规则使用完整来源标识；false 与未审批不同 |
| CI | [CI](https://pnpm.io/continuous-integration)、[pnpm/setup](https://github.com/pnpm/setup)、[import](https://pnpm.io/cli/import) | action 默认自动安装，示例显式关闭；缓存不替代安装；导入不是逐项等价转换 |

## 示例验证

验证程序：[verify-examples.mjs](../../outputs/pnpm-authoring/verify-examples.mjs)。结果：[60 条命令记录](validation/example-validation.json)。夹具从正文带文件名的代码块建立，放到网站目录之外的新临时目录运行，避免 Node 从网站的祖先目录找到未声明依赖。

覆盖单项目检查、编译、运行，脚本参数、exec 与 dlx，增删与更新依赖，未声明传递依赖解析失败，锁文件不一致时冻结安装失败，Workspace 拓扑构建和关系筛选，Catalogs、Overrides、Package Extensions，以及补丁在新副本中的冻结安装复现。

依赖构建覆盖未审批、批准、明确拒绝三条路径。CI 示例的检查、编译、两个测试和启动命令已本地执行，工作流 YAML 结构已核对；未向 GitHub 提交或触发远端工作流。全局安装命令未用于修改本机环境。

## 封面

8 张独立 1536 × 1024 WebP 位于 [images](../../src/content/posts/pnpm/images/)，使用内置 `image_gen.imagegen` 生成，每次都传入指南的两张参考图。已检查原尺寸的双臂、手腕、手指和道具接触，并与参考图在 300 像素缩略图下对照。

- [全部提示词](cover-prompts.json)
- [逐张复核](cover-review.json)
- [成品与生成源对应](validation/cover-files.json)
- [参考图与八张成品对照](validation/cover-contact-sheet.png)

用户指出第 4 篇握书扣的手部问题后，原图撤回；新图改为右手自然平放书页，手与书扣分离。[修复提示词、来源与复核](cover-repair.json)。站点仅引用最终成品，LQIP 的 8 条新增项已检查。

## 站点与浏览器验证

| 检查 | 结果 |
| --- | --- |
| `pnpm check` | 279 个文件，0 errors / warnings / hints；[日志](validation/check.log) |
| `pnpm type-check` | 通过；[日志](validation/type-check.log) |
| `pnpm build` | 完整通过，Pagefind 索引 205 页；[日志](validation/build.log) |
| `pnpm test:content` | 11 项通过；[日志](validation/content-tests.log) |
| 新增导航数据 Biome 检查 | 通过，无修复；[日志](validation/biome.log) |
| 元数据、顺序、封面、代码围栏、站内链接与 CI YAML | 8/8 通过；[记录](validation/content-audit.json) |
| 桌面 1440 × 1000 与手机 390 × 844 | 16/16 文章页面通过，封面、系列顺序、站内链接及页面宽度正常；[记录](validation/browser-audit.json) |
| 长表格横向滚动 | 两种宽度均能滚动查看说明列；[记录](validation/table-scroll-audit.json) |

整站命令使用环境现成的 pnpm 脚本入口；示例独立使用 pnpm 12.23.0。构建时补入现有 Node 安装目录的 PATH 以提供 npx；Pagefind 初次受文件权限阻断后，以允许写入的权限重跑完整构建成功。未修改站点依赖或全局工具配置。现有字体回退、空内容目录、bundle 体积与 npm 配置提示保留在日志中。

截图在 [screenshots](validation/screenshots/)（29 张），包括 [手机问题导航](validation/screenshots/mobile-questions.png)、[桌面代码](validation/screenshots/desktop-build-permissions-code.png)、[手机版本文章最终封面](validation/screenshots/mobile-versions-and-lockfile-cover.png) 与 [手机表格说明列](validation/screenshots/mobile-workspace-table-scrolled.png)。
