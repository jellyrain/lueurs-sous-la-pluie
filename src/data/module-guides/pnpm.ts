import type { ModuleGuideDefinition } from "@/types/module-guide";
import { topic } from "./topic";

export const pnpmGuide: ModuleGuideDefinition = {
	slug: "pnpm",
	name: "pnpm",
	category: "pnpm",
	introduction:
		"从第一个 TypeScript 项目到 Workspace 与 CI。按问题查找依赖、锁文件和构建权限的用法，也可以沿八篇教程逐步实践。",
	note: "pnpm 12.23.0 · Node.js 24 · 完整文件与运行结果 · 单项目到多包协作",
	topics: [
		topic(
			"pnpm/getting-started",
			"怎样安装 pnpm，并从空目录启动项目？",
			"安装",
			"packageManager",
			"TypeScript",
		),
		topic(
			"pnpm/dependencies-and-scripts",
			"怎样增删依赖，run、exec 与 dlx 有什么区别？",
			"add",
			"remove",
			"run",
			"exec",
			"dlx",
		),
		topic(
			"pnpm/storage-and-resolution",
			"包文件存在哪里，为什么不能直接导入间接依赖？",
			"store",
			".pnpm",
			"链接",
			"模块解析",
		),
		topic(
			"pnpm/versions-and-lockfile",
			"怎样升级依赖，冻结安装为什么失败？",
			"版本范围",
			"锁文件",
			"peer dependencies",
			"frozen-lockfile",
		),
		topic(
			"pnpm/workspaces",
			"怎样共享本地包，按依赖关系构建多个项目？",
			"workspace:",
			"--filter",
			"拓扑顺序",
		),
		topic(
			"pnpm/dependency-fixes",
			"怎样统一版本，补全依赖声明并保存源码补丁？",
			"Catalogs",
			"Overrides",
			"Package Extensions",
			"Patch",
		),
		topic(
			"pnpm/build-permissions",
			"安装脚本为什么被拦截，怎样允许或拒绝依赖构建？",
			"approve-builds",
			"allowBuilds",
			"permissions",
			"rebuild",
		),
		topic(
			"pnpm/continuous-integration",
			"怎样在 GitHub Actions 中复现安装、检查和构建？",
			"CI",
			"缓存",
			"GitHub Actions",
			"import",
		),
	],
};
