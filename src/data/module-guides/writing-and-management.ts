import type { ModuleGuideDefinition } from "@/types/module-guide";
import { topic } from "./topic";

export const markdownGuide: ModuleGuideDefinition = {
	slug: "markdown",
	name: "Markdown",
	category: "Markdown",
	introduction:
		"从标题、列表和代码块，到链接、图片、表格与脚注。用一篇完整教程查阅常用文档语法。",
	topics: [
		topic(
			"markdown/syntax",
			"怎样写标题、代码、链接、图片、表格与脚注？",
			"标题与列表",
			"代码块",
			"链接与图片",
			"表格与脚注",
		),
	],
};

export const regexGuide: ModuleGuideDefinition = {
	slug: "regex",
	name: "正则表达式",
	category: "正则表达式",
	introduction:
		"用实际匹配结果理解字符与次数，再查阅分组提取、反向引用和前后断言。示例以 JavaScript 为主。",
	topics: [
		topic(
			"regex/basics",
			"字符类、量词、锚点和标志分别控制哪些匹配行为？",
			"字符类",
			"量词",
			"锚点",
			"i / g / m / s",
		),
		topic(
			"regex/groups",
			"怎样提取捕获组，区分贪婪、惰性与反向引用？",
			"捕获组",
			"贪婪",
			"惰性",
			"反向引用",
		),
		topic(
			"regex/lookarounds",
			"怎样检查相邻内容，同时校验多个条件？",
			"前瞻",
			"后顾",
			"零宽断言",
			"完整校验",
		),
	],
};

export const xpathGuide: ModuleGuideDefinition = {
	slug: "xpath",
	name: "XPath",
	category: "XPath",
	introduction:
		"从文档树、上下文与路径，到节点轴和 Python 提取。按定位问题查阅，示例使用 XPath 1.0 与 lxml。",
	topics: [
		topic(
			"xpath/paths",
			"怎样沿路径找节点，区分 //、.// 与位置筛选？",
			"上下文",
			"路径",
			"谓词",
			"位置序号",
		),
		topic(
			"xpath/axes",
			"怎样从当前节点查找父节点、同级和前后节点？",
			"axis",
			"ancestor",
			"sibling",
			"following",
		),
		topic(
			"xpath/extraction",
			"怎样用 Python 提取网页中的链接、文本和属性？",
			"lxml",
			"局部查找",
			"text()",
			"属性提取",
		),
	],
};

export const managementGuide: ModuleGuideDefinition = {
	slug: "management",
	name: "项目交付与经营管理",
	category: "项目交付与经营管理",
	introduction:
		"围绕项目交付中的阶段、证据、责任与客户协同，查阅完整案例、决策方法和可执行的跟踪步骤。",
	topics: [
		topic(
			"management/value-loop",
			"怎样把投入、交付证据和客户价值连接成经营闭环？",
			"资源投入",
			"交付能力",
			"客户协同",
			"价值回流",
		),
		topic(
			"management/delivery-tradeoffs",
			"质量、速度、柔性与成本发生冲突时，怎样评估取舍？",
			"质量",
			"周期",
			"柔性",
			"总投入",
		),
		topic(
			"management/project-lifecycle",
			"怎样用阶段、门禁和交付物推动项目验收？",
			"项目阶段",
			"门禁",
			"交付物",
			"完成证据",
		),
		topic(
			"management/indicator-loops",
			"指标口径怎样确认，V1 与 V2 分别锁定什么？",
			"口径",
			"映射",
			"双闭环",
			"版本锁定",
		),
		topic(
			"management/rca-fishbone",
			"验收出现差异时，怎样提出并验证根因假设？",
			"RCA",
			"鱼骨图",
			"候选原因",
			"证据验证",
		),
		topic(
			"management/risk-register",
			"怎样把验收隐患写成可跟踪、可关闭的风险行动？",
			"风险登记册",
			"触发条件",
			"负责人",
			"关闭证据",
		),
		topic(
			"management/customer-power-map",
			"怎样识别客户决策链，核实谁有批准和影响权限？",
			"KCM",
			"决策角色",
			"权限",
			"关系图",
		),
		topic(
			"management/customer-relationship-grid",
			"怎样用关系九宫格制定有证据的客户协同行动？",
			"关系九宫格",
			"连接深度",
			"支持程度",
			"行动跟踪",
		),
		topic(
			"management/raci-decisions",
			"关键决策应该由谁执行、负责、参与咨询和接收通知？",
			"RACI",
			"结果责任",
			"决策",
			"交付物",
		),
		topic(
			"management/project-health-metrics",
			"怎样用健康指标触发改进，避免周报只展示数字？",
			"项目健康",
			"分子分母",
			"触发动作",
			"周度复核",
		),
	],
};
