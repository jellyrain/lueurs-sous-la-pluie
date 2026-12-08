import type { ModuleGuideTopic } from "@/types/module-guide";

export function topic(
	id: string,
	question: string,
	...keywords: string[]
): ModuleGuideTopic {
	return { id, question, keywords };
}
