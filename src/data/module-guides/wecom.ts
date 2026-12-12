import type { ModuleGuideDefinition } from "@/types/module-guide";
import { topic } from "./topic";

export const wecomGuide: ModuleGuideDefinition = {
	slug: "wecom",
	name: "企业微信",
	category: "企业微信",
	introduction:
		"从创建企业内部应用到发送业务通知。按两篇教程配置服务端凭证，并完成文本、卡片、图片和文件附件推送。",
	note: "Java 17+ · Spring Boot · 完整示例与模拟接口测试 · Excel / PDF 附件",
	topics: [
		topic(
			"wecom/application",
			"怎样创建自建应用，配置可信 IP 并管理接口凭证？",
			"CorpID",
			"AgentId",
			"Secret",
			"access_token",
			"可见范围",
		),
		topic(
			"wecom/message-push",
			"怎样发送业务消息，并将 Excel、PDF 文件推送给成员？",
			"消息推送",
			"附件",
			"media_id",
			"multipart",
			"失败处理",
		),
	],
};
