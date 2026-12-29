import { nginxGuideTopics } from "@/data/nginx-guide";
import type { ModuleGuideDefinition } from "@/types/module-guide";
import {
	hadoopGuide,
	hdfsGuide,
	hiveGuide,
	mapReduceGuide,
	yarnGuide,
	zooKeeperGuide,
} from "./data-platforms";
import { gitGuide, javaGuide, mavenGuide } from "./development";
import { dockerGuide } from "./docker";
import { pnpmGuide } from "./pnpm";
import { linuxGuide, shellGuide, systemDesignGuide } from "./systems";
import { wecomGuide } from "./wecom";
import {
	managementGuide,
	markdownGuide,
	regexGuide,
	xpathGuide,
} from "./writing-and-management";
import { wslGuide } from "./wsl";

export const moduleGuides: readonly ModuleGuideDefinition[] = [
	gitGuide,
	markdownGuide,
	regexGuide,
	xpathGuide,
	linuxGuide,
	shellGuide,
	wslGuide,
	javaGuide,
	mavenGuide,
	pnpmGuide,
	dockerGuide,
	wecomGuide,
	{
		slug: "nginx",
		name: "Nginx",
		category: "Nginx",
		introduction:
			"从第一个站点到反向代理、缓存与故障排查。按眼前的问题直接进入，也可以沿着阅读目录逐步搭建。",
		note: "Linux · 开源 Nginx · 本机实验端口 8080 · 每篇附配置与验证步骤",
		topics: nginxGuideTopics,
	},
	hadoopGuide,
	hdfsGuide,
	mapReduceGuide,
	yarnGuide,
	hiveGuide,
	zooKeeperGuide,
	systemDesignGuide,
	managementGuide,
];

export function getModuleGuideForCategory(
	category: string | null | undefined,
): ModuleGuideDefinition | undefined {
	return moduleGuides.find((guide) => guide.category === category?.trim());
}

export function getModuleGuidePath(guide: ModuleGuideDefinition): string {
	return `/${guide.slug}/`;
}
