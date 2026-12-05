# 唯一 ID 系列交付记录

本系列于 2026-12-04 编写，共五篇，分类为“系统设计”，系列为“唯一 ID 的生成与选择”，顺序为 1–5。用户要求示例不使用 Java，主示例统一采用 Python 3.12 标准库；数据库部分使用 SQLite，接口保真部分另有 JavaScript。

| 顺序 | 文章 | 可下载的完整示例 |
| --- | --- | --- |
| 1 | [UUID：从随机生成到时间有序](../../src/content/posts/id-generation/uuid.md) | [uuid_demo.py](../../public/examples/id-generation/uuid_demo.py) |
| 2 | [雪花算法：生成 ID，以及处理时钟回拨](../../src/content/posts/id-generation/snowflake.md) | [snowflake_demo.py](../../public/examples/id-generation/snowflake_demo.py) |
| 3 | [号段模式：一次申请一批 ID](../../src/content/posts/id-generation/segments.md) | [segments_demo.py](../../public/examples/id-generation/segments_demo.py) |
| 4 | [ULID 与 KSUID：让字符串 ID 按时间排序](../../src/content/posts/id-generation/sortable.md) | [sortable_demo.py](../../public/examples/id-generation/sortable_demo.py) |
| 5 | [订单、用户与公开链接：ID 该怎么选](../../src/content/posts/id-generation/choosing.md) | [orders_demo.py](../../public/examples/id-generation/orders_demo.py) |

## 事实与适用边界

- UUIDv4 的随机位和 UUIDv7 的字段以 [RFC 9562](https://www.rfc-editor.org/rfc/rfc9562.html)为依据。教学 UUIDv7 使用随机后缀，不实现单调工厂；固定后缀只用于重现输出。
- Python 3.14 标准库的 `uuid.uuid7()` 与 42 位计数器依据 [Python 文档](https://docs.python.org/3.14/library/uuid.html#uuid.uuid7)。本地运行时为 Python 3.12.14，该可选片段仅核对文档，未在 3.14 运行；五个主示例均在 3.12 实跑。
- 雪花的历史布局核对 [Twitter 历史实现](https://github.com/twitter-archive/snowflake/blob/snowflake-2010/src/main/scala/com/twitter/service/snowflake/IdWorker.scala)。本文明确另选纪元、合并节点位，采用拒绝回拨和拒绝耗尽策略，不保证跨重启唯一。
- 号段示例依赖 [SQLite 写事务](https://www.sqlite.org/lang_transaction.html)，使用 `BEGIN IMMEDIATE`。双缓冲作为 [Leaf 案例](https://tech.meituan.com/2019/03/07/open-source-project-leaf.html)说明，未在教学代码中实现。
- ULID 依据[规范](https://github.com/ulid/spec)，KSUID 依据[参考实现及向量](https://github.com/segmentio/ksuid)。代码明确只接受规范大写 ULID，区分 KSUID 大小写，并拒绝解码溢出。
- JavaScript 安全整数依据 [ECMAScript 规范](https://tc39.es/ecma262/multipage/numbers-and-dates.html#sec-number.max_safe_integer)；示例已用 Node.js 验证。

## 示例验证

运行 `python -B scripts/validate-id-examples.py --report outputs/id-series/examples-validation.json`。该脚本使用标准库，无需另装测试框架，覆盖：

- 五个下载源码与正文完整代码块逐字一致，实际输出与正文输出一致；另外执行六个 Python、SQL、JavaScript 片段。
- RFC UUIDv7 独立向量，时间戳和随机位上下界。
- 雪花同毫秒 4096 个值、耗尽后恢复、回拨拒绝、最大 63 位值、4000 次并发调用，并确认重复节点／全新对象的已知限制。
- 4 个进程领取 40 个互不重叠号段，重启跳号，数据库被锁时消耗缓存，缓存耗尽后超时以及恢复，溢出事务回滚。
- ULID 极值、KSUID 官方独立向量、非法字符／长度／溢出拒绝与跨时间桶排序。
- 16 次并发重复请求只创建一笔订单；同一请求键换参数被拒绝；公开 ID 冲突保留为错误。

该验证不是生产吞吐测试，不覆盖多机部署、生产数据库主从切换或随机源的统计证明。

## 封面

五张独立封面保存于 `src/content/posts/id-generation/images/`，均为 1536 × 1024 WebP，采用内置 `image_gen`。每次生成和修图均带入[画风规范](../cover-art/README.md)中的两张参考图。

初始提示词完整记录在 [cover-prompts.json](cover-prompts.json)，最终文件、哈希及定向修图提示词记录在 [covers.json](covers.json)。UUID 封面的第一次修手版本仍有多余手指，已弃用，最终改为单指指向纸面；雪花封面移除了异常握杯手与杯子；号段封面重画了握票手。已按原始尺寸检查整图、手指与手臂连接，并将五图缩至 300 像素宽，与横版参考图做并排检查。

缩略图对照位于 `outputs/id-series/covers-contact-sheet.png`，顺序是参考图、UUID、雪花、号段、ULID/KSUID、选型。

## 站点验证

| 检查 | 结果 |
| --- | --- |
| `pnpm check` | 265 个文件，0 错误、0 警告、0 提示；日志 `outputs/id-series/astro-check.log` |
| `pnpm type-check` | 通过；日志 `outputs/id-series/type-check.log` |
| `pnpm build` | 完整通过，206 个页面，Pagefind 索引 169 页；日志 `outputs/id-series/build.log` |
| 示例与正文 | 五个完整示例、六个补充片段及故障边界验证通过；报告 `outputs/id-series/examples-validation.json` |
| 桌面与手机 | 1440px 和 390px 下的五篇文章共 10 个场景通过；另检查两个宽度下的系列列表和号段流程图；报告 `outputs/id-series/browser-validation.json` |
| 站内链接 | 48 个正文链接请求成功，五个 Python 下载与本地源码逐字一致，系列列表顺序 1–5 正确 |
| 页面运行错误 | 0；整页无横向溢出，封面均加载成功 |
| 生成资产 | 五张最终封面哈希与清单一致，LQIP 仅新增五条，既有 289 条值全部保留；报告 `outputs/id-series/assets-validation.json`；`git diff --check` 通过 |

截图保存在 `outputs/id-series/screenshots/`，包括五篇文章在两个宽度下的十张截图，以及系列列表和流程图的四张补充截图。已复看桌面文章与手机流程图。

当前终端缺少 `npx`，本次构建在进程 PATH 中临时加入 `outputs/id-series/bin/npx.cmd`，转发给 `pnpm exec`。首轮构建在 Pagefind 写索引时遭沙箱拒绝，允许本项目构建进程写入后完整重跑通过；浏览器与预览进程也在允许本机访问的权限下完成验收。项目构建脚本与依赖未变。

本地预览：[UUID](http://127.0.0.1:4338/lueurs-sous-la-pluie/posts/id-generation/uuid/)、[系列目录](http://127.0.0.1:4338/lueurs-sous-la-pluie/series/)。此地址需要本地预览服务保持运行。正文、源码、封面与本记录一同纳入版本控制，提交及推送状态以 Git 历史为准。
