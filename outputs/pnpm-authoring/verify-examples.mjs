import { spawn } from "node:child_process";
import { readFile, writeFile, mkdir, cp, mkdtemp } from "node:fs/promises";
import os from "node:os";
import path from "node:path";
import assert from "node:assert/strict";

const repo = process.cwd();
// Run outside the site: Node must not find the site's dependencies in an ancestor.
const root = await mkdtemp(path.join(os.tmpdir(), "pnpm-articles-"));
const bin = path.join(repo, "outputs/pnpm-authoring/tools/native/package");
const pnpm = path.join(bin, "pnpm.exe");
const results = [];
const environment = {
  ...process.env,
  PATH: `${bin}${path.delimiter}${process.env.PATH}`,
  PNPM_HOME: path.join(root, "home"),
  PNPM_CONFIG_CACHE_DIR: path.join(root, "cache"),
  PNPM_CONFIG_STORE_DIR: path.join(root, "store"),
  CI: "false"
};
await mkdir(root, { recursive: true });
async function file(dir, name, value) {
  const target = path.join(dir, name);
  await mkdir(path.dirname(target), { recursive: true });
  await writeFile(target, typeof value === "string" ? value : JSON.stringify(value, null, 2));
}
async function materialize(slug, target = slug) {
  const dir = path.join(root, target);
  const md = await readFile(path.join(repo, "src/content/posts/pnpm", `${slug}.md`), "utf8");
  const seen = new Set();
  for (const match of md.matchAll(/^```\S+ title="([^"]+)"\r?\n([\s\S]*?)^```/gm)) {
    if (seen.has(match[1])) continue;
    seen.add(match[1]);
    await file(dir, match[1], match[2]);
  }
  return dir;
}
async function run(dir, args, { node = false, fail = false, pattern } = {}) {
  const command = node ? process.execPath : pnpm;
  const output = await new Promise((resolve, reject) => {
    const child = spawn(command, args, { cwd: dir, env: environment, windowsHide: true });
    let text = "";
    child.stdout.on("data", data => text += data);
    child.stderr.on("data", data => text += data);
    child.on("error", reject);
    child.on("close", code => resolve({ code, text }));
  });
  const record = { directory: path.relative(root, dir), command: `${node ? "node" : "pnpm"} ${args.join(" ")}`, ...output };
  results.push(record);
  await file(path.join(repo, "docs/pnpm/validation"), "example-validation.json", { node: process.version, pnpm: "12.23.0", results });
  assert.equal(fail ? output.code !== 0 : output.code === 0, true, JSON.stringify(record));
  if (pattern) assert.match(output.text, pattern);
  console.log(`PASS ${record.directory}: ${record.command}${fail ? " (expected failure)" : ""}`);
  return output;
}
const first = await materialize("getting-started");
await run(first, ["add", "--save-exact", "dayjs@1.11.13"]);
await run(first, ["add", "-D", "--save-exact", "typescript@5.9.3"]);
for (const task of ["check", "build", "start"]) await run(first, ["run", task], task === "start" ? { pattern: /Garden opens on 2026-12-08/ } : {});
await run(first, ["install", "--frozen-lockfile"]);

const commands = await materialize("dependencies-and-scripts");
await run(commands, ["add", "--save-exact", "dayjs@1.11.13"]);
await run(commands, ["add", "-D", "--save-exact", "prettier@3.6.2"]);
await run(commands, ["run", "start", "2026-12-09"], { pattern: /2026-12-09/ });
await run(commands, ["run", "format"]);
await run(commands, ["exec", "prettier", "--check", "index.js"]);
await run(commands, ["dlx", "prettier@3.6.2", "--check", "index.js"]);
await run(commands, ["update", "dayjs"]);
await run(commands, ["remove", "dayjs"]);
await run(commands, ["run", "start"], { fail: true, pattern: /ERR_MODULE_NOT_FOUND/ });
await run(commands, ["add", "--save-exact", "dayjs@1.11.13"]);

const storage = await materialize("storage-and-resolution");
await run(storage, ["install"]);
await run(storage, ["why", "is-number"], { pattern: /6.0.0/ });
await run(storage, ["-p", "require('is-odd')(3)"], { node: true, pattern: /true/ });
await run(storage, ["-p", "require.resolve('is-number')"], { node: true, fail: true, pattern: /MODULE_NOT_FOUND/ });
await run(storage, ["add", "--save-exact", "is-number@6.0.0"]);
await run(storage, ["-p", "require('is-number')('42')"], { node: true, pattern: /true/ });

const versions = await materialize("versions-and-lockfile");
await run(versions, ["install"]);
await run(versions, ["test"], { pattern: /date check passed/ });
const versionManifest = JSON.parse(await readFile(path.join(versions, "package.json"), "utf8"));
versionManifest.dependencies.dayjs = "1.11.13";
await file(versions, "package.json", versionManifest);
await run(versions, ["install", "--frozen-lockfile"], { fail: true, pattern: /OUTDATED_LOCKFILE/ });
await run(versions, ["install"]);
await run(versions, ["test"]);

const workspace = await materialize("workspaces");
await run(workspace, ["install"]);
await run(workspace, ["run", "build"]);
await run(workspace, ["run", "check"]);
await run(workspace, ["--filter", "@garden/dashboard", "run", "start"], { pattern: /Temperature: 21.0/ });
await run(workspace, ["--filter", "@garden/dashboard...", "run", "build"]);
await run(workspace, ["--filter", "...@garden/format", "run", "check"]);
await run(workspace, ["install", "--frozen-lockfile"]);

const fixes = await materialize("dependency-fixes");
await run(fixes, ["install"]);
await run(fixes, ["why", "is-number"], { pattern: /6.0.0/ });
await run(fixes, ["--dir", "vendor/garden-legacy", "pack", "--pack-destination", "../.."]);
await run(fixes, ["add", "./garden-legacy-1.0.0.tgz"]);
await file(fixes, "pnpm-workspace.yaml", await readFile(path.join(fixes, "pnpm-workspace.yaml"), "utf8") + "\npackageExtensions:\n  garden-legacy@1.0.0:\n    dependencies:\n      dayjs: 1.11.13\n");
await run(fixes, ["install"]);
await run(fixes, ["why", "dayjs"], { pattern: /garden-legacy/ });
await run(fixes, ["-p", "require('garden-legacy')()"], { node: true, pattern: /2026-12-08/ });
await run(fixes, ["patch", "is-odd@3.0.1", "--edit-dir", ".patch-work/is-odd"]);
const patchFile = path.join(fixes, ".patch-work/is-odd/index.js");
const original = await readFile(patchFile, "utf8");
assert.ok(original.includes("expected a number"));
await writeFile(patchFile, original.replace("expected a number", "Garden input must be a number"));
await run(fixes, ["patch-commit", ".patch-work/is-odd"]);
await run(fixes, ["verify-patch.cjs"], { node: true, pattern: /patch check passed/ });
const fresh = path.join(root, "dependency-fixes-fresh");
await cp(fixes, fresh, { recursive: true, filter: source => !source.split(path.sep).some(segment => ["node_modules", ".patch-work"].includes(segment)) });
await run(fresh, ["install", "--frozen-lockfile"]);
await run(fresh, ["verify-patch.cjs"], { node: true, pattern: /patch check passed/ });

const permissions = await materialize("build-permissions");
// The annotated allowBuilds file is a later step, not part of the initial fixture.
await file(permissions, "pnpm-workspace.yaml", "packages:\n  - .\n");
await run(permissions, ["--dir", "vendor/garden-builder", "pack", "--pack-destination", "../.."]);
await run(permissions, ["add", "./garden-builder-1.0.0.tgz"], { fail: true, pattern: /IGNORED_BUILDS/ });
await file(permissions, "pnpm-workspace.yaml", "packages:\n  - .\nallowBuilds:\n  'garden-builder@file:garden-builder-1.0.0.tgz': true\n");
await run(permissions, ["install"]);
await run(permissions, ["rebuild", "garden-builder"]);
await run(permissions, ["-p", "require('garden-builder')"], { node: true, pattern: /garden build ready/ });
const denied = await materialize("build-permissions", "build-permissions-denied");
await file(denied, "pnpm-workspace.yaml", "packages:\n  - .\nallowBuilds:\n  garden-builder: false\nsideEffectsCache: false\n");
await run(denied, ["--dir", "vendor/garden-builder", "pack", "--pack-destination", "../.."]);
await run(denied, ["add", "./garden-builder-1.0.0.tgz"]);
await run(denied, ["-p", "require('garden-builder')"], { node: true, fail: true, pattern: /MODULE_NOT_FOUND/ });

const ci = await materialize("continuous-integration");
await run(ci, ["install", "--no-frozen-lockfile"]);
await run(ci, ["install", "--frozen-lockfile"]);
for (const task of ["check", "build", "test", "start"]) await run(ci, ["run", task]);
console.log(`Validated ${results.length} commands`);
