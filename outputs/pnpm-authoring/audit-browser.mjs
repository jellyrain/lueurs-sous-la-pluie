import assert from "node:assert/strict";
import { readFile, writeFile, mkdir } from "node:fs/promises";
import { chromium, expect } from "@playwright/test";

const origin = "http://127.0.0.1:4358";
const base = "/lueurs-sous-la-pluie/";
const guide = `${origin}${base}pnpm/`;
const { articles } = JSON.parse(await readFile("docs/pnpm/validation/content-audit.json", "utf8"));
const screenshots = "docs/pnpm/validation/screenshots";
await mkdir(screenshots, { recursive: true });
const browser = await chromium.launch({ headless: true, channel: "chrome" });
const cases = [];
const errors = [];
try {
  for (const device of [
    { name: "desktop", viewport: { width: 1440, height: 1000 } },
    { name: "mobile", viewport: { width: 390, height: 844 }, isMobile: true, hasTouch: true }
  ]) {
    const context = await browser.newContext(device);
    const page = await context.newPage();
    page.on("pageerror", error => errors.push({ device: device.name, error: String(error) }));
    await page.goto(`${origin}${base}guides/`, { waitUntil: "domcontentloaded" });
    const entry = page.getByRole("link", { name: "pnpm 问题导航", exact: true });
    await expect(entry).toBeVisible();
    await entry.click();
    await expect(page).toHaveURL(guide);
    await expect(page.locator("[data-guide-entry]")).toHaveCount(8);
    await expect(page.locator(".guide-reading-list li")).toHaveCount(8);
    const links = await page.locator(".guide-article").evaluateAll(nodes => nodes.map(node => node.getAttribute("href")));
    assert.deepEqual(links, articles.map(post => `${base}posts/${post.slug}/`));
    await page.locator('section[aria-labelledby="quick-reference"]').screenshot({ path: `${screenshots}/${device.name}-questions.png`, animations: "disabled" });
    for (const post of articles) {
      const response = await page.goto(`${origin}${base}posts/${post.slug}/`, { waitUntil: "domcontentloaded" });
      assert.equal(response.status(), 200);
      await expect(page.locator("h1").filter({ hasText: post.title }).first()).toBeVisible();
      const cover = page.locator("#post-cover img");
      await expect.poll(() => cover.evaluate(img => img.complete && img.naturalWidth > 0)).toBe(true);
      assert(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 2), `${device.name}: ${post.slug} overflow`);
      const bodyLinks = await page.locator(".markdown-content a[href]").evaluateAll(nodes => nodes.map(node => node.href));
      for (const href of bodyLinks.filter(href => href.startsWith(origin))) {
        assert(new URL(href).pathname.startsWith(base), href);
        assert((await page.request.get(href)).ok(), href);
      }
      await page.locator(".series-nav-toggle").click();
      await expect(page.locator(".series-nav-content li")).toHaveCount(8);
      await expect(page.locator('.series-nav [aria-current="page"]')).toHaveCount(1);
      const seriesItems = await page.locator(".series-nav-content li").allTextContents();
      for (let i = 0; i < articles.length; i++) assert(seriesItems[i].includes(articles[i].title));
      if ([1, 4, 5, 7, 8].includes(post.order)) {
        await page.locator("#post-cover").screenshot({ path: `${screenshots}/${device.name}-${post.slug.split('/')[1]}-cover.png`, animations: "disabled" });
        await page.locator(".expressive-code").first().screenshot({ path: `${screenshots}/${device.name}-${post.slug.split('/')[1]}-code.png`, animations: "disabled" });
      }
      if (post.order === 5) {
        await page.locator(".markdown-content table").first().screenshot({ path: `${screenshots}/${device.name}-workspace-table.png`, animations: "disabled" });
        await page.locator(".series-nav").screenshot({ path: `${screenshots}/${device.name}-series.png`, animations: "disabled" });
      }
      cases.push({ device: device.name, slug: post.slug, status: 200, coverLoaded: true, seriesItems: 8, localLinks: "pass", overflow: false });
    }
    await page.locator(".series-nav").getByRole("link", { name: /按问题查阅/ }).click();
    await expect(page).toHaveURL(guide);
    await page.goto(`${origin}${base}categories/`, { waitUntil: "domcontentloaded" });
    await page.getByRole("link", { name: "pnpm：按问题查阅", exact: true }).click();
    await expect(page).toHaveURL(guide);
    await page.goto(`${origin}${base}series/`, { waitUntil: "domcontentloaded" });
    await expect(page.getByText("pnpm 项目依赖管理", { exact: true }).first()).toBeVisible();
    await context.close();
  }
  assert.equal(errors.length, 0, JSON.stringify(errors));
  await writeFile("docs/pnpm/validation/browser-audit.json", JSON.stringify({ origin, base, cases, errors, screenshots }, null, 2));
  console.log(`Passed ${cases.length} article views, 2 guide/category/series navigation flows`);
} finally {
  await browser.close();
}
