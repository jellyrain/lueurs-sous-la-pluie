import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import { stripTypeScriptTypes } from "node:module";
import { test } from "node:test";
import { SourceTextModule } from "node:vm";

const source = await readFile(
	new URL("./module-guide-utils.ts", import.meta.url),
	"utf8",
);
const module = new SourceTextModule(stripTypeScriptTypes(source));
await module.link(() => assert.fail("Guide assembly should only import types"));
await module.evaluate();
const { buildModuleGuide } = module.namespace;

const post = (id, series, seriesOrder, extra = {}) => ({
	id,
	data: { category: "Java", draft: false, series, seriesOrder, ...extra },
});
const definition = (ids) => ({
	slug: "java",
	name: "Java",
	category: "Java",
	seriesReadingOrder: ["语言基础", "标准库", "版本特性"],
	topics: ids.map((id) => ({ id, question: id, keywords: ["查阅"] })),
});

test("reading order groups series before comparing chapter numbers", () => {
	const posts = [
		post("java/version-8", "版本特性", 1),
		post("java/library", "标准库", 1),
		post("java/basics-2", "语言基础", 2),
		post("java/basics-1", "语言基础", 1),
	];
	const guide = buildModuleGuide(
		definition(posts.map((item) => item.id)),
		posts,
	);
	assert.deepEqual(
		guide.posts.map((item) => item.id),
		["java/basics-1", "java/basics-2", "java/library", "java/version-8"],
	);
	assert.deepEqual(
		guide.groups.map((item) => item.name),
		["语言基础", "标准库", "版本特性"],
	);
	assert.deepEqual(
		guide.entries.map((entry) => entry.post.id),
		guide.posts.map((item) => item.id),
	);
});

test("guides exclude drafts and unrelated categories without changing their input", () => {
	const posts = [
		post("java/live", "语言基础", 1),
		post("java/draft", "语言基础", 2, { draft: true }),
		post("git/intro", "Git", 1, { category: "Git" }),
	];
	const before = structuredClone(posts);
	const guide = buildModuleGuide(definition(["java/live"]), posts);
	assert.deepEqual(
		guide.posts.map((item) => item.id),
		["java/live"],
	);
	assert.deepEqual(posts, before);
});

test("a topic cannot point to a missing article or a draft", () => {
	assert.throws(
		() => buildModuleGuide(definition(["java/missing"]), []),
		/article missing or unavailable/,
	);
	assert.throws(
		() =>
			buildModuleGuide(definition(["java/draft"]), [
				post("java/draft", "语言基础", 1, { draft: true }),
			]),
		/article missing or unavailable/,
	);
});

test("published articles need an index entry and duplicate topic IDs are rejected", () => {
	assert.throws(
		() => buildModuleGuide(definition([]), [post("java/live", "语言基础", 1)]),
		/topic missing/,
	);
	assert.throws(
		() =>
			buildModuleGuide(definition(["java/live", "java/live"]), [
				post("java/live", "语言基础", 1),
			]),
		/duplicate article IDs/,
	);
});

test("articles without sequence numbers follow numbered chapters deterministically", () => {
	const posts = [
		post("java/z", "语言基础", undefined),
		post("java/a", "语言基础", undefined),
		post("java/numbered", "语言基础", 1),
	];
	const guide = buildModuleGuide(
		definition(posts.map((item) => item.id)),
		posts,
	);
	assert.deepEqual(
		guide.posts.map((item) => item.id),
		["java/numbered", "java/a", "java/z"],
	);
});
