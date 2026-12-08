---
title: pnpm：统一版本并修补第三方依赖
image: ./images/dependency-fixes-cover.webp
published: 2026-12-08
description: 分清 Catalogs、Overrides、Package Extensions 和 Patch，用可复现的例子统一版本、补全声明并保存源码修补。
tags: [pnpm, Workspace, 依赖管理]
category: pnpm
slug: pnpm/dependency-fixes
series: pnpm 项目依赖管理
seriesOrder: 6
showLicense: false
---

多个包重复写版本号、间接依赖需要替换、第三方包漏声明依赖、发布代码需要临时修复，这四个问题看起来都与“改依赖”有关，实际上要改的对象不同。

本文使用 pnpm 12.23.0 与 Node.js 24。先区分工具，再在一个独立的 `garden-fixes` 项目里完成练习；不需要准备完整的多包仓库。

| 机制 | 改变什么 | 典型用途 |
| --- | --- | --- |
| Catalogs | 供清单引用的版本范围 | 多个成员共享同一处版本声明 |
| Overrides | 依赖图中的解析选择 | 强制某个间接依赖使用指定版本 |
| Package Extensions | 包的依赖元数据 | 补充上游遗漏的依赖或 peer 声明 |
| Patch | 包发布后的文件内容 | 保存一项临时源码修复 |

## 用 Catalogs 集中维护声明

保存下面两个文件：

```json title="package.json"
{
  "name": "garden-fixes",
  "version": "1.0.0",
  "private": true,
  "packageManager": "pnpm@12.23.0",
  "dependencies": {
    "dayjs": "catalog:",
    "is-odd": "3.0.1"
  }
}
```

```yaml title="pnpm-workspace.yaml"
packages:
  - .
catalog:
  dayjs: 1.11.13
overrides:
  "is-odd>is-number": 6.0.0
```

执行：

```bash
pnpm install
pnpm list --depth 0
pnpm why is-number
```

`catalog:` 从默认目录读取 dayjs 的版本。多个成员都声明 `"dayjs": "catalog:"` 时，只需改一个 catalog 条目，再安装并提交锁文件。命名目录可以写成 `catalog:某个名称`。[Catalogs](https://pnpm.io/catalogs)。

Catalogs 集中的是被引用的版本范围；它不会自动改写所有传递依赖，也不保证整个依赖图只有一个版本。

## 用 Overrides 指定解析结果

本例的 `"is-odd>is-number": 6.0.0` 只针对 is-odd 的 is-number 依赖。`pnpm why is-number` 应显示这条关系使用 6.0.0。这个目标仍满足 is-odd 3.0.1 的原始范围，便于先观察配置的效果。

Overrides 放在项目根配置里。没有父包限定的 `is-number: 6.0.0` 会影响更广的匹配范围。强制跨越原依赖范围可能引入不兼容行为，因此必须知道上游使用了什么 API，并运行相应检查。[Overrides](https://pnpm.io/settings/dependency-resolution#overrides)。

若目的是修复漏洞，应核对具体公告中的受影响范围与修复版本；不要仅凭某个版本数字更大就认定问题已解决。

## 用 Package Extensions 补全遗漏的声明

为了观察这项机制，自己制作一个故意漏写依赖的小包。新建两个文件：

```json title="vendor/garden-legacy/package.json"
{
  "name": "garden-legacy",
  "version": "1.0.0",
  "main": "index.cjs"
}
```

```javascript title="vendor/garden-legacy/index.cjs"
const dayjs = require("dayjs");
module.exports = () => dayjs("2026-12-08").format("YYYY-MM-DD");
```

从 `garden-fixes` 根目录打包并安装：

```bash
pnpm --dir vendor/garden-legacy pack --pack-destination ../..
pnpm add ./garden-legacy-1.0.0.tgz
```

这个包使用 dayjs，却没在自己的清单中声明它。即使碰巧能从祖先目录找到 dayjs，也不能视为清单正确。在 `pnpm-workspace.yaml` 原有内容下追加：

```yaml
packageExtensions:
  garden-legacy@1.0.0:
    dependencies:
      dayjs: 1.11.13
```

重新执行：

```bash
pnpm install
pnpm why dayjs
node -p "require('garden-legacy')()"
```

依赖关系中应能看到 garden-legacy → dayjs，最后输出 `2026-12-08`。扩展补的是安装时的元数据，不会替上游修复已经发布的压缩包；实际项目应同时向上游报告遗漏。[Package Extensions](https://pnpm.io/settings/dependency-resolution#packageextensions)。

## 用 Patch 保存文件级修复

为了让补丁效果可以直接检查，这次修改 is-odd 在非法输入时的报错文字，不改变奇偶计算逻辑。先准备可编辑副本：

```bash
pnpm patch is-odd@3.0.1 --edit-dir .patch-work/is-odd
```

打开 `.patch-work/is-odd/index.js`，找到 `expected a number`，只把这段字符串替换为 `Garden input must be a number`，然后执行：

```bash
pnpm patch-commit .patch-work/is-odd
```

pnpm 会生成 `patches` 下的补丁文件，登记 `patchedDependencies`，并通过安装应用它。不要把自己的 `package.json` 依赖改成补丁工作目录。[patch](https://pnpm.io/cli/patch)、[patch-commit](https://pnpm.io/cli/patch-commit)。

在根目录新建验证文件：

```javascript title="verify-patch.cjs"
const assert = require("node:assert/strict");
const isOdd = require("is-odd");

assert.equal(isOdd(3), true);
assert.equal(isOdd(4), false);
assert.throws(() => isOdd("flower"), {
  message: "Garden input must be a number"
});
console.log("patch check passed");
```

执行：

```bash
node verify-patch.cjs
pnpm install --frozen-lockfile
node verify-patch.cjs
```

两次都应显示 `patch check passed`。更强的复现检查是在新工作副本中安装，再运行这个文件，确认效果来自已提交的补丁，而非旧目录残留。

## 让其他人也能得到修补结果

提交清单、工作区配置、锁文件和 `patches` 目录。本例还使用了本地压缩包，因此需要保留该包及其实验源文件；真实项目通常依赖正式发布的上游包。将 `.patch-work/` 加入 `.gitignore`，它只是编辑副本。

升级已打补丁的包时，重新确认补丁是否还能应用、问题是否已被上游修复。若已修复，删除对应补丁配置与文件，再安装和测试。依赖关系的调整使用 Overrides 或 Package Extensions，源码调整才使用 Patch；不要通过给包的清单打补丁来替代解析配置。
