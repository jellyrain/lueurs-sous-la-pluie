import type { ModuleGuideDefinition } from "@/types/module-guide";
import { topic } from "./topic";

export const wecomGuide: ModuleGuideDefinition = {
	slug: "wecom",
	name: "企业微信",
	category: "企业微信",
	introduction:
		"从创建企业内部应用到发送通知、网页登录、接收回调与部署。沿八篇教程完成服务端接入，也可以直接查找通讯录、JS-SDK 和群消息的完整示例。",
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
		topic(
			"wecom/oauth-login",
			"怎样从企业微信网页登录业务系统？",
			"OAuth",
			"code",
			"state",
			"会话",
		),
		topic(
			"wecom/callbacks",
			"怎样验证回调、接收消息并处理重复投递？",
			"验签",
			"AES",
			"回调",
			"持久化",
		),
		topic(
			"wecom/directory-sync",
			"怎样同步范围内的部门与跨部门成员？",
			"通讯录",
			"部门树",
			"userid",
			"快照",
		),
		topic(
			"wecom/js-sdk",
			"怎样为业务页面签名并调用扫码能力？",
			"JS-SDK",
			"ww.register",
			"ticket",
			"扫码",
		),
		topic(
			"wecom/group-bot",
			"怎样向群推送通知和 Excel、PDF 文件？",
			"群机器人",
			"Webhook",
			"群文件",
			"限频",
		),
		topic(
			"wecom/deployment",
			"怎样部署 HTTPS 服务并定位接口故障？",
			"Nginx",
			"systemd",
			"部署",
			"重试",
		),
	],
};
