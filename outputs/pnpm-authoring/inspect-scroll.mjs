import { chromium } from "@playwright/test";
import { writeFile } from "node:fs/promises";
import assert from "node:assert/strict";
const browser = await chromium.launch({ headless: true, channel: "chrome" });
const records = [];
try {
  for (const device of [{name:"desktop",width:1440,height:1000},{name:"mobile",width:390,height:844}]) {
    const page = await browser.newPage({ viewport: { width:device.width,height:device.height } });
    await page.goto("http://127.0.0.1:4358/lueurs-sous-la-pluie/posts/pnpm/workspaces/");
    const table = page.locator(".markdown-content table").first();
    const wrapper = table.locator("..");
    await wrapper.scrollIntoViewIfNeeded();
    const geometry = await wrapper.evaluate(node => {
      const before = node.scrollLeft;
      node.scrollLeft = node.scrollWidth;
      return { class:node.className, clientWidth:node.clientWidth, scrollWidth:node.scrollWidth, before, after:node.scrollLeft };
    });
    assert(geometry.after > geometry.before);
    await wrapper.screenshot({ path:`docs/pnpm/validation/screenshots/${device.name}-workspace-table-scrolled.png`,animations:"disabled" });
    if(device.name === "mobile") {
      await page.screenshot({ path:"docs/pnpm/validation/screenshots/mobile-workspace-table-viewport.png",animations:"disabled" });
    }
    records.push({device:device.name,table:geometry});
    await page.close();
  }
  await writeFile("docs/pnpm/validation/table-scroll-audit.json",JSON.stringify(records,null,2));
  console.log(JSON.stringify(records));
} finally { await browser.close(); }
