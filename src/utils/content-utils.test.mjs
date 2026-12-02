import assert from "node:assert/strict";
import { readdir, readFile } from "node:fs/promises";
import { stripTypeScriptTypes } from "node:module";
import { test } from "node:test";
import { SourceTextModule, SyntheticModule } from "node:vm";

const configSource = await readFile(
	new URL("../config/seriesConfig.ts", import.meta.url),
	"utf8",
);
const configModule = new SourceTextModule(stripTypeScriptTypes(configSource));
await configModule.link(() =>
	assert.fail("Series config should only import types"),
);
await configModule.evaluate();

const gitDirectory = new URL("../content/posts/git/", import.meta.url);
const gitPosts = await Promise.all(
	(await readdir(gitDirectory))
		.filter((name) => name.endsWith(".md"))
		.map(async (name) => {
			const source = await readFile(new URL(name, gitDirectory), "utf8");
			const field = (key) =>
				source.match(new RegExp(`^${key}: (.+)$`, "m"))?.[1];
			return {
				id: `git/${name.slice(0, -3)}`,
				data: {
					title: field("title"),
					published: new Date(field("published")),
					series: field("series"),
					seriesOrder: Number(field("seriesOrder")),
				},
			};
		}),
);
const expectedGitIds = [...gitPosts]
	.sort((a, b) => a.data.seriesOrder - b.data.seriesOrder)
	.map((post) => post.id);

const javaSeries = ["Java 语言基础", "Java 标准库与并发", "Java 版本新特性"];
const javaPosts = (
	await Promise.all(
		["java-basics", "java-library", "java-features"].map(async (directory) => {
			const root = new URL(`../content/posts/${directory}/`, import.meta.url);
			return Promise.all(
				(await readdir(root))
					.filter((name) => name.endsWith(".md"))
					.map(async (name) => {
						const source = await readFile(new URL(name, root), "utf8");
						const field = (key) =>
							source.match(new RegExp(`^${key}: (.+)$`, "m"))?.[1];
						return {
							id: field("slug"),
							data: {
								title: field("title"),
								published: new Date(field("published")),
								category: field("category"),
								series: field("series"),
								seriesOrder: Number(field("seriesOrder")),
							},
						};
					}),
			);
		}),
	)
).flat();

test("same-day series keep their teaching sequence across series boundaries", async () => {
	const fixture = javaSeries.map((series) =>
		javaPosts.find(
			(post) => post.data.series === series && post.data.seriesOrder === 1,
		),
	);
	const utils = await loadContentUtils(fixture);
	assert.deepEqual(
		(await utils.getSortedPostsList()).map((post) => post.id),
		["java/getting-started", "java/collections", "java/java-8"],
	);
});

test("same-day Java articles start with foundations before libraries and release features", async () => {
	const expectedIds = javaSeries.flatMap((series) =>
		javaPosts
			.filter((post) => post.data.series === series)
			.sort((a, b) => a.data.seriesOrder - b.data.seriesOrder)
			.map((post) => post.id),
	);
	assert.equal(expectedIds.length, 50);
	assert.equal(expectedIds[0], "java/getting-started");
	assert.equal(expectedIds.at(-1), "java/java-24");
	const utils = await loadContentUtils(javaPosts);
	const list = await utils.getSortedPostsList();
	assert.deepEqual(
		list.map((post) => post.id),
		expectedIds,
	);
	const reversed = await loadContentUtils([...javaPosts].reverse());
	assert.deepEqual(
		(await reversed.getSortedPostsList()).map((post) => post.id),
		expectedIds,
	);
});

// Exercise the real content utility; only Astro's build-time collection API and
// unrelated presentation imports are replaced for the Node test runner.
async function loadContentUtils(posts) {
	const source = await readFile(
		new URL("./content-utils.ts", import.meta.url),
		"utf8",
	);
	const module = new SourceTextModule(stripTypeScriptTypes(source), {
		initializeImportMeta(meta) {
			meta.env = { PROD: true };
		},
	});
	const dependencies = {
		"@/config": { seriesConfig: configModule.namespace.seriesConfig },
		"astro:content": {
			getCollection: async (_collection, filter) =>
				structuredClone(posts).filter(filter),
		},
		"@i18n/i18nKey": { default: {} },
		"@i18n/translation": { i18n: (key) => key },
		"@utils/url-utils": {
			getCategoryUrl: (category) => `/categories/${category}/`,
		},
	};
	await module.link((specifier) => {
		const exports = dependencies[specifier];
		assert.ok(exports, `Unexpected dependency: ${specifier}`);
		return new SyntheticModule(Object.keys(exports), function () {
			for (const [name, value] of Object.entries(exports))
				this.setExport(name, value);
		});
	});
	await module.evaluate();
	return module.namespace;
}

test("same-day Git articles follow the series order in blog lists", async () => {
	const utils = await loadContentUtils(gitPosts);
	const posts = await utils.getSortedPosts();
	assert.deepEqual(
		posts.map((post) => post.id),
		expectedGitIds,
	);
	const list = await utils.getSortedPostsList();
	assert.deepEqual(
		list.map((post) => post.id),
		expectedGitIds,
	);
});

test("article arrows follow the series, including its first and last chapters", async () => {
	// Publication order and pinned posts must not change a tutorial's reading path.
	const fixture = gitPosts.map((post, index) => ({
		...post,
		data: {
			...post.data,
			published: new Date(2026, 10, index + 1),
			pinned: index === 2,
		},
	}));
	const utils = await loadContentUtils(fixture);
	const posts = await utils.getSortedPosts();
	for (let index = 0; index < expectedGitIds.length; index++) {
		const post = posts.find((entry) => entry.id === expectedGitIds[index]);
		// Existing page markup uses nextSlug on the left and prevSlug on the right.
		assert.equal(
			post.data.nextSlug,
			expectedGitIds[index - 1],
			`${post.id}: previous chapter`,
		);
		assert.equal(
			post.data.prevSlug,
			expectedGitIds[index + 1],
			`${post.id}: next chapter`,
		);
	}
});

test("pinned posts and newer publication dates retain priority", async () => {
	const ordinary = (id, published, pinned = false) => ({
		id,
		data: { title: id, published: new Date(published), pinned, series: "" },
	});
	const fixture = [
		...gitPosts,
		...javaPosts,
		ordinary("newer", "2026-12-03"),
		ordinary("pinned", "2026-01-01", true),
		ordinary("older", "2025-01-01"),
	];
	const utils = await loadContentUtils(fixture);
	const posts = await utils.getSortedPostsList();
	assert.equal(posts[0].id, "pinned");
	assert.equal(posts[1].id, "newer");
	assert.equal(posts.at(-1).id, "older");
});

test("same-date ordering stays deterministic when collections arrive in a different order", async () => {
	const otherPosts = ["one", "two"].map((id, index) => ({
		id,
		data: {
			title: id,
			published: gitPosts[0].data.published,
			series: index === 0 ? "" : "Another series",
			seriesOrder: 1,
		},
	}));
	const fixture = [...gitPosts, ...otherPosts];
	const first = await loadContentUtils(fixture);
	const second = await loadContentUtils([...fixture].reverse());
	const ids = (posts) => posts.map((post) => post.id);
	assert.deepEqual(
		ids(await first.getSortedPostsList()),
		ids(await second.getSortedPostsList()),
	);
});
