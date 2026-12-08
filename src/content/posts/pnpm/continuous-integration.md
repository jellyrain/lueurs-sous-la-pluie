---
title: pnpm：在 CI 中安装、检查与构建
image: ./images/continuous-integration-cover.webp
published: 2026-12-08
description: 为 TypeScript 项目编写 GitHub Actions，固定 Node.js 与 pnpm、冻结安装、运行测试和构建，并扩展到 Workspace。
tags: [pnpm, CI, GitHub Actions]
category: pnpm
slug: pnpm/continuous-integration
series: pnpm 项目依赖管理
seriesOrder: 8
showLicense: false
---

本地运行成功，只说明当前机器的目录和环境可以工作。CI 从新的检出开始安装和构建，能及早发现遗漏文件、锁文件过期和依赖未声明等问题。

下面使用 GitHub Actions 验证一个最小的 TypeScript 项目。示例固定 pnpm 12.23.0 与 TypeScript 5.9.3，Node.js 选择 24 系列；若要求运行时补丁级版本也一致，可将 `node@24` 改成团队确定的完整版本。

## 先让本地命令可以独立完成任务

在新的 `garden-ci` 目录保存以下文件：

```json title="package.json"
{
  "name": "garden-ci",
  "version": "1.0.0",
  "private": true,
  "type": "module",
  "packageManager": "pnpm@12.23.0",
  "scripts": {
    "check": "tsc --noEmit",
    "build": "tsc",
    "test": "node --test tests/*.test.mjs",
    "start": "node dist/index.js"
  },
  "devDependencies": {
    "typescript": "5.9.3"
  }
}
```

```json title="tsconfig.json"
{
  "compilerOptions": {
    "target": "ES2022",
    "module": "NodeNext",
    "moduleResolution": "NodeNext",
    "rootDir": "src",
    "outDir": "dist",
    "strict": true
  },
  "include": ["src/**/*.ts"]
}
```

```typescript title="src/reading.ts"
export function formatReading(label: string, value: number): string {
  if (!Number.isFinite(value)) {
    throw new TypeError("Reading must be finite");
  }
  return `${label}: ${value.toFixed(1)}`;
}
```

```typescript title="src/index.ts"
import { formatReading } from "./reading.js";

console.log(formatReading("Temperature", 21));
```

NodeNext 下源文件的相对导入使用编译产物的 `.js` 扩展名。编译器解析到对应 TypeScript，Node 执行生成文件时也能找到目标。

```javascript title="tests/reading.test.mjs"
import assert from "node:assert/strict";
import test from "node:test";
import { formatReading } from "../dist/reading.js";

test("formats a finite reading", () => {
  assert.equal(formatReading("Temperature", 21), "Temperature: 21.0");
});

test("rejects a non-finite reading", () => {
  assert.throws(() => formatReading("Temperature", NaN), TypeError);
});
```

本例测试编译后的 JavaScript，因此顺序是检查、编译、测试：

```bash
pnpm install
pnpm run check
pnpm run build
pnpm test
pnpm run start
```

应有两个测试通过，应用输出 `Temperature: 21.0`。把生成的 `pnpm-lock.yaml` 一并提交；在 `.gitignore` 排除 `node_modules/` 和 `dist/`。

## 编写 GitHub Actions

保存下面的工作流并提交到自己的仓库：

```yaml title=".github/workflows/ci.yml"
name: Node checks

on:
  push:
  pull_request:

permissions:
  contents: read

jobs:
  verify:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v7
      - name: Set up pnpm and Node.js
        uses: pnpm/setup@v3
        with:
          runtime: node@24
          install: false
          cache: true
      - name: Show tool versions
        run: |
          node --version
          pnpm --version
      - name: Install locked dependencies
        run: pnpm install --frozen-lockfile
      - name: Check types
        run: pnpm run check
      - name: Build
        run: pnpm run build
      - name: Test compiled code
        run: pnpm test
```

`pnpm/setup` 从清单的 `packageManager` 选择 pnpm，并安装指定运行时。该 action 默认也会安装项目依赖；这里用 `install: false` 关闭自动安装，让冻结安装成为明确的一步。[pnpm/setup 的输入与行为](https://github.com/pnpm/setup)。

这是验证工作流，不包含发布操作。团队若固定 action 的完整提交 SHA，应将示例中的主版本标签替换成核验后的 SHA，并定期维护更新。

## 冻结安装失败时修哪一份文件

CI 的 `--frozen-lockfile` 阻止安装过程改写解析结果。清单新增了依赖、工作区目录变了，或安装配置改变后，锁文件可能也需要更新。应在开发分支使用相同版本 pnpm 安装，检查差异，再提交锁文件。[CI 安装行为](https://pnpm.io/continuous-integration)。

不要通过在 CI 中删除锁文件来解决这类错误。若依赖需要安装脚本，预先提交[构建权限配置](../build-permissions/)，不要等待流水线交互审批。

## 缓存保存的是加速材料

`cache: true` 缓存 pnpm 的存储，缓存未命中仍然应该能够完整安装。它不能代替 `pnpm install`，也不是保存某次构建结果的发布制品。

是否提速取决于网络、包数量和缓存传输成本。不要为了追求“命中”而跨不兼容环境复用整个 `node_modules`。有多个独立锁文件时，按项目选择 action 的 `working-directory` 或 `cache-dependency-path`。

## 扩展到 Workspace

对于[应用加公共包的 Workspace](../workspaces/)，仍从根目录执行冻结安装。因为公共包导出的是 `dist`，首次检出应先按拓扑顺序构建，再检查应用：

```bash
pnpm install --frozen-lockfile
pnpm -r run build
pnpm -r run check
```

如果各成员都定义了自己的测试脚本，可以追加 `pnpm -r run test`。根目录单独定义的测试不会因为 `-r` 自动被执行，需要明确调用。

对大型仓库可用 `--filter` 缩小任务范围，但必须包含受影响的依赖与使用方。只构建应用却不构建它依赖的本地包，可能意外使用旧产物，从而掩盖问题。

## 从 npm 或 Yarn 接入时

先保持原清单与锁文件可追溯，运行 `pnpm import` 生成 pnpm 锁文件，再在新的安装目录验证检查、构建和测试。导入会参考原锁定结果，不保证逐项完全相同。[锁文件导入](https://pnpm.io/cli/import)。

确认工具和 CI 都已切换后，再移除不再使用的锁文件。项目中保留一种实际维护的安装流程，比不同环境各自选择一种包管理器更容易复现。
