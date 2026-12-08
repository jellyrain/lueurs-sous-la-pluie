import { readFile, readdir, writeFile } from "node:fs/promises";
import { createRequire } from "node:module";
import path from "node:path";
import assert from "node:assert/strict";
import sharp from "sharp";

const require = createRequire(import.meta.url);
const yamlDir = (await readdir("node_modules/.pnpm")).find(name => name.startsWith("yaml@2."));
const YAML = require(path.resolve("node_modules/.pnpm", yamlDir, "node_modules/yaml"));
const files = (await readdir("src/content/posts/pnpm")).filter(file => file.endsWith(".md"));
assert.equal(files.length, 8);
const allSlugs = new Set(files.map(file => `pnpm/${file.slice(0, -3)}`));
const orders = [];
const covers = new Set();
const report = [];
for (const filename of files) {
  const content = await readFile(`src/content/posts/pnpm/${filename}`, "utf8");
  const [, frontmatter, body] = content.match(/^---\r?\n([\s\S]*?)\r?\n---\r?\n([\s\S]*)$/);
  const metadata = YAML.parse(frontmatter);
  assert.equal(metadata.category, "pnpm");
  assert.equal(metadata.series, "pnpm 项目依赖管理");
  assert.equal(metadata.showLicense, false);
  assert.equal(metadata.slug, `pnpm/${filename.slice(0, -3)}`);
  orders.push(metadata.seriesOrder);
  assert.ok(!covers.has(metadata.image));
  covers.add(metadata.image);
  const image = await sharp(path.join("src/content/posts/pnpm", metadata.image)).metadata();
  assert.deepEqual([image.width, image.height], [1536, 1024]);
  let fenced = false;
  for (const line of body.split(/\r?\n/)) {
    if (line.startsWith("```")) { fenced = !fenced; continue; }
    if (!fenced) assert.equal((line.match(/`/g) ?? []).length % 2, 0, `${filename}: ${line}`);
  }
  assert.equal(fenced, false, `${filename}: unclosed code fence`);
  const localLinks = [];
  for (const [, href] of body.matchAll(/\]\(([^)]+)\)/g)) {
    if (/^https?:/.test(href)) continue;
    const resolved = new URL(href, `https://test.invalid/lueurs-sous-la-pluie/posts/${metadata.slug}/`);
    assert.ok(resolved.pathname.startsWith("/lueurs-sous-la-pluie/"), href);
    const relative = resolved.pathname.slice("/lueurs-sous-la-pluie/".length);
    assert.ok(relative === "pnpm/" || allSlugs.has(relative.replace(/^posts\//, "").replace(/\/$/, "")), href);
    localLinks.push(resolved.pathname);
  }
  if (metadata.seriesOrder === 8) {
    const workflow = body.match(/```yaml title="\.github\/workflows\/ci.yml"\r?\n([\s\S]*?)```/)[1];
    const parsed = YAML.parse(workflow);
    assert.equal(parsed.jobs.verify.steps[1].with.install, false);
    assert.equal(parsed.jobs.verify.steps[1].with.runtime, "node@24");
    assert.ok(parsed.jobs.verify.steps.some(step => step.run === "pnpm install --frozen-lockfile"));
  }
  report.push({ slug: metadata.slug, order: metadata.seriesOrder, title: metadata.title, lines: content.split("\n").length, localLinks, image: metadata.image });
}
assert.deepEqual(orders.sort((a,b) => a-b), [1,2,3,4,5,6,7,8]);
const allFiles = (await readdir("src/content/posts", { recursive: true })).filter(file => /\.mdx?$/.test(file));
let published = 0;
for (const filename of allFiles) {
  const text = await readFile(path.join("src/content/posts", filename), "utf8");
  const meta = text.match(/^---\r?\n([\s\S]*?)\r?\n---/);
  if (meta && !YAML.parse(meta[1]).draft) published++;
}
await writeFile("docs/pnpm/validation/content-audit.json", JSON.stringify({ articles: report.sort((a,b) => a.order-b.order), publishedSiteArticles: published, checks: ["eight articles", "series order", "unique 3:2 covers", "balanced code", "base-aware links", "CI YAML structure"] }, null, 2));
console.log(`8 articles passed; site has ${published} public posts`);
