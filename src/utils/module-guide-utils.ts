import type {
	ModuleGuide,
	ModuleGuideDefinition,
	ModuleGuideEntry,
	ModuleGuideGroup,
} from "@/types/module-guide";
import type { PostForList } from "./content-utils";

export function buildModuleGuide(
	definition: ModuleGuideDefinition,
	allPosts: readonly PostForList[],
): ModuleGuide {
	const topics = new Map(definition.topics.map((topic) => [topic.id, topic]));
	if (topics.size !== definition.topics.length) {
		throw new Error(`${definition.name} guide contains duplicate article IDs`);
	}
	const posts = allPosts.filter(
		(post) =>
			!post.data.draft && post.data.category?.trim() === definition.category,
	);
	const ids = new Set(posts.map((post) => post.id));
	for (const topic of topics.values()) {
		if (!ids.has(topic.id))
			throw new Error(
				`${definition.name} guide article missing or unavailable: ${topic.id}`,
			);
	}
	for (const post of posts) {
		if (!topics.has(post.id))
			throw new Error(`${definition.name} guide topic missing: ${post.id}`);
	}
	const ranks = new Map(
		definition.seriesReadingOrder?.map((name, index) => [name, index]),
	);
	posts.sort((a, b) => {
		const seriesA = a.data.series.trim();
		const seriesB = b.data.series.trim();
		return (
			(ranks.get(seriesA) ?? Number.MAX_SAFE_INTEGER) -
				(ranks.get(seriesB) ?? Number.MAX_SAFE_INTEGER) ||
			seriesA.localeCompare(seriesB) ||
			(a.data.seriesOrder ?? Number.MAX_SAFE_INTEGER) -
				(b.data.seriesOrder ?? Number.MAX_SAFE_INTEGER) ||
			a.id.localeCompare(b.id)
		);
	});
	const groups: ModuleGuideGroup[] = [];
	const entries: ModuleGuideEntry[] = [];
	for (const post of posts) {
		const topic = topics.get(post.id);
		if (!topic) throw new Error(`Guide topic missing: ${post.id}`);
		const entry: ModuleGuideEntry = { ...topic, post };
		const name = post.data.series.trim() || "其他文章";
		let group = groups.find((item) => item.name === name);
		if (!group) {
			group = { name, entries: [] };
			groups.push(group);
		}
		group.entries.push(entry);
		entries.push(entry);
	}
	return { definition, posts, groups, entries };
}
