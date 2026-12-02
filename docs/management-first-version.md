# 项目交付与经营管理首版记录

本文件用于内部来源追溯和交付检查，不属于文章正文。2026-12-01，用户确认将材料整理成整批10篇首版，设置专门分类「项目交付与经营管理」，并为各篇配置标签、完整示例与独立封面。两项扩展选题暂不计入本批。

验证日志、提示词和截图保存在当前工作副本的`outputs/`目录，属于本地过程产物。本文保留其路径供本地复核；文章、封面和技术图通过下文的仓库链接查看。

## 来源

| 编号 | 原始材料 | 本地位置 | 本批用途 |
| --- | --- | --- | --- |
| OP1 | 验收不利因素分析 · RCA鱼骨图.pdf | `D:/download/OP1 · 验收不利因素分析 · RCA鱼骨图.pdf` | 鱼骨图、PDCA视角、验收风险及应对行动 |
| OP2 | 关键客户关系管理 KCM RACI.pdf | `D:/download/OP2 · 关键客户关系管理 KCM RACI.pdf` | 客户决策角色、关系九宫格、责任矩阵 |
| OP1-HTML | OP1验收不利因素鱼骨图.html | `D:/download/OP1验收不利因素鱼骨图.html` | 2026-12-02核对动态风险清单、取数条件、五维查漏与改动回归 |
| OP2-HTML | OP2关键客户关系KCR-RACI决策链分析.html | `D:/download/OP2关键客户关系KCR-RACI决策链分析.html` | 2026-12-02核对三层协同、九宫格行动、联系维护与事项责任的对接 |
| SOP | 项目生命管理.docx | `D:/download/SOP · 项目生命管理.docx` | 阶段、门禁、24道工序、核心文档、两轮指标闭环和健康监测 |
| 长图 | 用户提供的经营与项目执行框架长图 | `C:/Users/rain/AppData/Local/Temp/codex-clipboard-c767a9f4-72ec-4a19-84b3-57d7d49b3861.png` | 经营协同、质量/速度/柔性/成本、健康监测与知识回流 |

上述文件是私有本地来源，不向站点访客暴露，也不填写为公开的`sourceLink`。长图的临时路径仅作本次会话的来源线索，不是可长期依赖的仓库资产。来源企业名称、个人姓名、内部指派与考试安排未单独形成文章。

## 文章与来源映射

全部文章位于`src/content/posts/management/`，`category`为「项目交付与经营管理」，`series`为「项目交付与经营实践」，`published`为2026-12-01，`draft: false`，`showLicense: false`。阅读顺序由`seriesOrder`确定。

| 顺序 | 文章 | 主要来源 | 标签 |
| --- | --- | --- | --- |
| 1 | [从交付能力到客户价值：建立经营协同闭环](../src/content/posts/management/value-loop.md) | 长图＋SOP | 经营管理、组织管理、客户关系 |
| 2 | [交付管理：平衡质量、速度、柔性与成本](../src/content/posts/management/delivery-tradeoffs.md) | 长图 | 运营管理、质量管理、流程优化 |
| 3 | [项目生命周期：用阶段、门禁和交付物推进验收](../src/content/posts/management/project-lifecycle.md) | SOP | 项目管理、项目交付、SOP |
| 4 | [指标交付的双闭环：从口径设计到两次锁定](../src/content/posts/management/indicator-loops.md) | SOP | 数据治理、数据质量、PDCA |
| 5 | [RCA：用鱼骨图分析验收差异的可能原因](../src/content/posts/management/rca-fishbone.md) | OP1 | 项目管理、风险管理、RCA |
| 6 | [风险登记册：把验收隐患变成可验证的行动](../src/content/posts/management/risk-register.md) | OP1＋SOP | 项目管理、风险管理、验收管理 |
| 7 | [KCM：画出客户决策链，找到需要参与的人](../src/content/posts/management/customer-power-map.md) | OP2 | 客户关系、干系人管理、KCM |
| 8 | [KCM：用关系九宫格制定可验证的协同行动](../src/content/posts/management/customer-relationship-grid.md) | OP2 | 客户关系、KCM |
| 9 | [RACI：把关键决策分给明确的责任人](../src/content/posts/management/raci-decisions.md) | OP2 | 项目管理、干系人管理、RACI |
| 10 | [项目健康指标：用10项监测触发改进](../src/content/posts/management/project-health-metrics.md) | SOP＋长图 | 项目管理、指标体系、持续改进 |

同一来源可对应多篇，长图与附件重叠部分按主题合并，不重复计篇。文章标题、描述、正文、图注均以读者问题和操作结果组织，不介绍本次材料整理过程。

## HTML对照补充（2026-12-02）

两份HTML已核对静态正文及内联脚本中的数据。OP1的`DIMS`、`MATRIX`和OP2的`NG`、`RCOLS`、`RROWS`、`PLAN`通过语法树读取静态字面量，未执行源页面脚本。两份文件均无外链图片或图片附件；OP1鱼骨图由内联SVG与脚本绘制，其中信息已按方法和检查项融入现有文章。

本次在原10篇中的6篇加入以下小节，共增加2,217个汉字。六篇标注`updated: 2026-12-02`；原发布日期、文章URL、分类、标签、系列顺序和封面保留。

| 文章 | 新增小节 | 来源与落点 |
| --- | --- | --- |
| [经营协同](../src/content/posts/management/value-loop.md) | 把协同范围分成个人、群体与组织 | OP2的三层关系；按授权确认、使用群体反馈、共同记录和交接组织，不把个人联系等同于组织协同 |
| [项目生命周期](../src/content/posts/management/project-lifecycle.md) | 用试提取验证实施条件 | OP1的性能、数据资源、独立复核与资源冲突；补齐取数路线、代表性批次、窗口、负载、字段字典与核查安排的证据 |
| [指标双闭环](../src/content/posts/management/indicator-loops.md) | 修复共享规则后，回归相关指标 | OP1的调改无回归；用同一归档接口供给M01与M02，演示依赖范围、去重与时间边界、前后结果、未测范围和复核记录 |
| [风险登记册](../src/content/posts/management/risk-register.md) | 用五个维度检查是否漏项 | OP1的五维因素；将角色分离、生产规模、跨系统关联、共享改动与人员抽调改为可回答的问题及证据清单，仍按具体影响评级 |
| [关系九宫格](../src/content/posts/management/customer-relationship-grid.md) | 用四个阶段建立可持续的协作 | OP2的协作发展线索；改写为回应问题、小范围合作、关键节点验证、共享与交接，并以实际行为核对 |
| [RACI](../src/content/posts/management/raci-decisions.md) | 把事项责任与联系分工放在同一条记录里 | OP2的联系主责与专业协同；沿用信息负责人A、数据工程师R，将送达、待补、待审批、已批准分别记录，备份不继承批准权限 |

HTML提供检查方向，试提取的1万/100万条、2.5小时与2小时窗口，以及M02演算和DA-03/AP-03均为教程新增的虚构示例。M02定义为M01有效出院集合内存在有效归档事件的流水数；补传前后从4条变5条，M01从3/5变4/5，超过72小时的X03只计入M02，撤销X05排除，重复补传X04不增加流水数。已从正文表格独立复算，见`outputs/management-html-supplement/example-check.json`。

以下问题仅保留为内部校勘，没有写成读者规则：

- OP1页面概览写29项，实际`DIMS`为5组各6条，共30项；鱼骨图只绘制每组前4条，共20项摘要。`hot:true`有5项，而`MATRIX`的10项分为P0 3、P1 3、P2 4，页面概览的P1为4。数量和等级不统一，不能整体复制成固定风险集。
- OP1的“所有口径偏差都从人开始”“没有自动化就达不到100%”等表述不作为方法依据；候选原因仍需证据核查，核查范围、资源和完成条件按方案约定。
- OP2的职务示例、九宫格坐标和后面的行动表并非一套一致案例；保留现有虚构示例，未按职级固定A/R、限制C人数或要求所有关系按固定频率向右上移动。
- OP2文件名使用KCR，正文和模型使用KCM；现有文章术语不因此更名。联系维护、专业意见与正式批准仍分开记录。

其余4篇已有相应核心内容，本次没有重复扩写；仍为10篇。对照提取、修改前快照及验证产物在`outputs/management-html-supplement/`。

## 示例与口径处理

这些文章是自包含的教程。原材料中的概念和流程结合新写的虚构案例解释，文中数量、金额、时间、阈值和结果不作为真实项目业绩，也不作为医疗评审的通用或法定要求。

- 经营框架、生命周期和健康监测使用4个科室、40项指标的教学背景；KCM和RACI使用3个科室、12项指标的试点背景。它们是分别说明方法的案例，不表示同一项目范围发生了未记录的变更。运营取舍篇的3个科室、12项指标同样是该篇独立演算。
- 经营篇分别记录合同金额、回款进度和预计交付差额，不把合同金额或收款直接当作利润。运营篇将质量、速度、柔性和成本分别定义；人日投入包含新增准备工作，不能省略新增成本后宣称节省。
- 生命周期将约一周调研与24周实施分开列示，保留5道门禁、24道工序与10份核心文档。门禁通过依据证据和授权；部分口径确认仅在范围与门禁条件获批准调整后才能算对应范围通过。
- 指标双闭环用合成流水X01—X06说明去重、撤销、时间边界、旧修订与接口漏传。尚存未解释缺项时只保存中间结果；修复并核查后才申请V1。V2增加科室场景与证据链确认，不要求数值一定变化。
- 鱼骨图按人、机、料、法、环展开候选原因，图中因素不等于已证实根因；通过快照、记录集合、日志和对照复算排查。Q-07的10,000条记录及600/480条缺项均为虚构数据。正文技术图为本批绘制的[SVG鱼骨图](../src/content/posts/management/images/rca-fishbone-analysis.svg)。
- 风险登记区分尚未发生的风险、已经发生的问题与应对行动。概率、影响、风险优先级分别记录；P0/P1/P2在风险册和问题时效中分别定义，不能跨表直接替换。本文没有照搬缺乏一致依据的固定风险数量或分级。
- KCM的A/D/S/E/I为本文客户角色分析口径，A为Approver、I为Influencer；RACI中A为Accountable、I为Informed。角色随具体事项和授权变化，不能直接把客户地图字母复制到责任矩阵。
- 九宫格以工作连接深度和对具体事项的支持程度定位，以行为和交付物复核；未知状态单列。评分为示例约定，不按私交推断支持，也不以分值给客户排名。RACI采用每行一个A、至少一个R的项目约定，并保留实际授权与审批步骤。
- 健康指标限定分子分母属于同一任务集合，提前完成的未来任务不计入本期到期完成率；零分母和未知数据分别处理。问题时效以到期批次统计，逾期补关不改写为按期。漂移率与百分点分别计算，三大库完整率以批准的预期条目清单为分母，核心文档齐备度另行记录。

正文中按具体主张链接了ASQ、APM、AHRQ、Lean Enterprise Institute及英国政府数据质量框架等资料；这些公开资料用于解释方法边界，不代表为示例中的参数或项目方案背书。

## 封面与过程产物

每篇封面使用`images/<文章文件名>-cover.webp`，按[封面指南](cover-art/README.md)采用原创3:2日系日常剧情插画，生成时使用指南中的两张参考图。10张封面均由内置ImageGen生成，尺寸1536×1024；初次结构检查漏掉的三处问题已于2026-12-02按用户反馈定向修复，并重新检查原尺寸与局部放大图，见下文「封面定向修复」。文章封面与正文中的SVG技术示意图用途不同。

最终封面保存在[文章图片目录](../src/content/posts/management/images/)，完整提示词、两张参考图、生成来源与成品路径见`outputs/management-first-version/covers.json`。过程清单在`outputs/management-first-version/`，其中`outputs/management-first-version/posts.json`为首版完成时的元数据快照，`covers-partial.json`仅保留早期部分生成记录。首版正文共20,972个汉字；2026-12-02补充后为23,189个汉字，仍使用20个不同的主题标签，最新清单见`outputs/management-html-supplement/posts.json`。

## 暂缓的扩展主题

| 主题 | 已有线索 | 尚需补充 |
| --- | --- | --- |
| 用三大基础库沉淀和复用项目经验 | 接口标准库、业务知识库、指标口径库与维护职责 | 字段结构、版本演化、检索与适用性复核、完整复用案例 |
| 把“4管、8理、1闭环”变成管理动作 | 管理维度清单与闭环框架 | 各项对应的工作、责任、检查方式及贯穿案例 |

这两项没有计入首批10篇，也没有以只有框架的短文提前交付。

## 首版验证（2026-12-01）

全部验证已完成：

| 检查 | 结果与证据 |
| --- | --- |
| 正文交叉审读 | 计算、阶段门禁、到期集合、V1/V2锁定与跨篇口径通过；修正九宫格评分的一处措辞 |
| `pnpm check` | 通过，263个文件的诊断为0错误、0警告、0提示；`outputs/management-first-version/check.log` |
| `pnpm type-check` | 通过；`outputs/management-first-version/type-check.log` |
| `pnpm build` | 通过，生成10张新封面的LQIP并完成静态构建、字体处理和Pagefind；`outputs/management-first-version/build.log` |
| 构建产物核对 | 10篇元数据、10张不同封面、100条系列导航、10组上下篇、15条正文跨文链接、60个正文锚点及隐藏许可卡片均通过；分类含10篇，20类标签的文章集合与源文一致，10篇均可从首页分页到达；`outputs/management-first-version/render-audit.json` |
| 浏览器验收 | Chrome中逐篇检查1440×1000桌面和390×844手机视口，共20次文章访问；无页面横向溢出、封面加载失败、页面脚本错误或本站HTTP错误；分类筛选显示10篇，RACI标签筛选显示1篇；`outputs/management-first-version/browser-audit.json` |
| 实际阅读与交互 | 查看分类、系列展开、文章封面及正文鱼骨图；手机RACI宽表可在容器内滚到最后一列，正文宽度保持正常；`outputs/management-first-version/screenshots/` |

当前终端没有`npx`入口，因此执行构建时临时在PATH前加入`outputs/management-first-version/bin/npx.cmd`，把构建脚本中的`npx tsx`交给`pnpm exec tsx`运行；未更改项目构建命令或依赖。构建保留空内容目录、Zen Maru Gothic缺少600字重和Pagefind跳过无外层HTML页面的提示，无构建错误。已审查生成的`src/constants/lqips.json`，仅增加本批10张封面的条目。

可打开[本地分类预览](http://127.0.0.1:4338/lueurs-sous-la-pluie/archive/?category=%E9%A1%B9%E7%9B%AE%E4%BA%A4%E4%BB%98%E4%B8%8E%E7%BB%8F%E8%90%A5%E7%AE%A1%E7%90%86)，逐篇检查正文。

## 补充后验证（2026-12-02）

| 检查 | 最终结果 |
| --- | --- |
| 交叉审读 | 六个新增小节的案例、授权、风险与问题划分、门禁及回归范围通过；两名审读者分别核对了M01/M02的计算与排除规则 |
| `pnpm check` | 通过，263个文件，0错误、0警告、0提示；`outputs/management-html-supplement/check.log` |
| `pnpm type-check` | 通过；`outputs/management-html-supplement/type-check.log` |
| `pnpm build` | 通过，完成139个HTML页面及Pagefind的108页索引；`outputs/management-html-supplement/build.log` |
| 构建产物 | 10篇、10张独立封面、20种标签、100条系列导航、15条跨文链接和66个正文锚点均通过；六篇更新日期与源元数据一致；`outputs/management-html-supplement/render-audit.json` |
| 时间字面量 | 页面检查发现冒号被Markdown指令扩展误解析；已将统计期、流水明细与正文中的时间标为行内代码，并逐个核对渲染文本保留准确的日期和冒号 |
| 桌面与手机 | 六篇各在1440×1000、390×844视口查看新增小节，共12次访问；表格容器可横向滚动，无页面溢出、脚本错误或本站HTTP错误；`outputs/management-html-supplement/browser-audit.json`、`outputs/management-html-supplement/screenshots/` |
| 变更边界 | 与修改前快照对照仅6篇正文及其更新日期变化；10张封面的哈希全部一致，文章URL、原发布日期、分类、标签和系列顺序一致 |

完整构建曾在Pagefind写入时遇到沙箱权限拒绝，改在普通本机权限下执行相同构建后通过；日志为最终成功结果。仍使用前节记录的本地`npx`适配入口，未改项目脚本与依赖。

## 封面定向修复（2026-12-02）

用户复查指出设计单浮空、KCM人物六指、RACI人物手臂连接异常。三张均使用内置ImageGen定向编辑，每次按顺序传入两张仓库参考图和原封面作为编辑目标，保留人物、主题、光色与1536×1024的3:2构图。

| 封面 | 已修正的问题 | 原尺寸复核依据 |
| --- | --- | --- |
| [交付管理](../src/content/posts/management/images/delivery-tradeoffs-cover.webp) | 两张单子改为一张包含两幅杯子草图的宽纸 | 持纸手夹住纸边，纸褶汇聚到夹持点，无独立浮空页 |
| [客户决策链](../src/content/posts/management/images/customer-power-map-cover.webp) | 右侧人物放在桌上的手从六指改为五指 | 放大图可辨一拇指和四根长指，手腕接回原袖口 |
| [RACI](../src/content/posts/management/images/raci-decisions-cover.webp) | 重画左侧人物的两条手臂 | 近侧肩经独立肘和前臂到指牌手；远侧肩经身体旁的肘和向上前臂到持卡手，两条袖子不再汇到同侧肘部 |

候选经生成者、主任务及独立审读者检查整图、问题局部和300像素缩图后，替换站内同名文件。完整提示词、生成源、原图备份、修复前后哈希及成品路径见`outputs/management-cover-repair-20261202/assets.json`；逐条肩臂与手指检查、放大裁片和参考图对照见`outputs/management-cover-repair-20261202/review/independent-review.json`。

三张旧LQIP条目已失效并重新生成，重算值与新图一致；其余7张封面和SVG哈希不变，其他LQIP条目不变。三个构建封面均使用新指纹URL，浏览器已确认加载修正版。

`pnpm check`（263文件，0错误、0警告、0提示）、`pnpm type-check`、`pnpm build`均通过。Chrome以桌面1440×1000、手机390×844访问三篇，共6次，封面加载、3:2比例与页面宽度正常，无脚本或本站HTTP错误；见`outputs/management-cover-repair-20261202/audit.json`及`outputs/management-cover-repair-20261202/screenshots/`。

本次提交范围为10篇正文、10张封面、SVG示意图、对应LQIP及本记录；提交历史以Git记录为准。
