import type { PostForList } from "@/utils/content-utils";

export type ModuleGuideTopic = {
	id: string;
	question: string;
	keywords: readonly string[];
};

export type ModuleGuideDefinition = {
	slug: string;
	name: string;
	category: string;
	introduction: string;
	note?: string;
	seriesReadingOrder?: readonly string[];
	topics: readonly ModuleGuideTopic[];
};

export type ModuleGuideEntry = ModuleGuideTopic & { post: PostForList };

export type ModuleGuideGroup = {
	name: string;
	entries: ModuleGuideEntry[];
};

export type ModuleGuide = {
	definition: ModuleGuideDefinition;
	posts: PostForList[];
	groups: ModuleGuideGroup[];
	entries: ModuleGuideEntry[];
};
