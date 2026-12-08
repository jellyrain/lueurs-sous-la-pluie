---
title: pnpm：用 Workspace 管理多个包
image: ./images/workspaces-cover.webp
published: 2026-12-08
description: 建立一个 TypeScript 应用和公共格式化包，用 workspace 协议关联本地代码，按依赖顺序构建并筛选任务。
tags: [pnpm, Workspace, TypeScript]
category: pnpm
slug: pnpm/workspaces
series: pnpm 项目依赖管理
seriesOrder: 5
showLicense: false
---

一个仓库里有应用，也有供应用复用的工具包。如果靠手工复制源文件共享代码，修复容易漏同步。Workspace 让这些目录各自保留清单，同时由根目录统一安装和关联。

下面使用 pnpm 12.23.0、Node.js 24 和 TypeScript 5.9.3，建立一个输出温度读数的小应用。公共包会先编译，再由应用通过包名导入。

## 列出工作区成员

在新的 `garden-workspace` 目录建立结构：

```text
garden-workspace/
├── package.json
├── pnpm-workspace.yaml
├── packages/format/
│   ├── package.json
│   ├── tsconfig.json
│   └── src/index.ts
└── apps/dashboard/
    ├── package.json
    ├── tsconfig.json
    └── src/index.ts
```

```yaml title="pnpm-workspace.yaml"
packages:
  - apps/*
  - packages/*
```

根目录负责整个仓库的任务入口和共用编译工具：

```json title="package.json"
{
  "name": "garden-workspace",
  "version": "1.0.0",
  "private": true,
  "packageManager": "pnpm@12.23.0",
  "scripts": {
    "build": "pnpm -r run build",
    "check": "pnpm -r run check"
  },
  "devDependencies": {
    "typescript": "5.9.3"
  }
}
```

Workspace 根目录有自己的清单，也可以声明依赖。把共用编译工具放在根目录，是这个例子的组织约定；应用真正导入的运行时包仍要在应用清单中声明。[Workspace 定义](https://pnpm.io/workspaces)。

## 让公共包导出编译结果

```json title="packages/format/package.json"
{
  "name": "@garden/format",
  "version": "1.0.0",
  "private": true,
  "type": "module",
  "exports": {
    ".": {
      "types": "./dist/index.d.ts",
      "default": "./dist/index.js"
    }
  },
  "scripts": {
    "build": "tsc",
    "check": "tsc --noEmit"
  }
}
```

```typescript title="packages/format/src/index.ts"
export function formatReading(label: string, value: number): string {
  return `${label}: ${value.toFixed(1)}`;
}
```

```json title="packages/format/tsconfig.json"
{
  "compilerOptions": {
    "target": "ES2022",
    "module": "NodeNext",
    "moduleResolution": "NodeNext",
    "rootDir": "src",
    "outDir": "dist",
    "declaration": true,
    "strict": true
  },
  "include": ["src/**/*.ts"]
}
```

这里的入口是 `dist`，不是 `src`。因此应用首次检查类型之前，需要生成公共包的 JavaScript 和声明文件。

## 通过 workspace 协议依赖本地包

```json title="apps/dashboard/package.json"
{
  "name": "@garden/dashboard",
  "version": "1.0.0",
  "private": true,
  "type": "module",
  "scripts": {
    "build": "tsc",
    "check": "tsc --noEmit",
    "start": "node dist/index.js"
  },
  "dependencies": {
    "@garden/format": "workspace:*"
  }
}
```

```typescript title="apps/dashboard/src/index.ts"
import { formatReading } from "@garden/format";

console.log(formatReading("Temperature", 21));
```

应用的 `tsconfig.json` 使用下面的完整内容：

```json title="apps/dashboard/tsconfig.json"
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

`workspace:*` 要求 pnpm 使用工作区中的同名包，找不到时应失败，而不是悄悄下载注册表中的同名包。链接成功不等于源代码已经编译。[workspace 协议](https://pnpm.io/workspaces#workspace-protocol-workspace)。

## 从根目录安装和构建

```bash
pnpm install
pnpm run build
pnpm run check
pnpm --filter "@garden/dashboard" run start
```

应用输出：

```text
Temperature: 21.0
```

递归运行默认按依赖拓扑顺序调度，因此 format 先构建，dashboard 再构建。相互没有依赖关系的包可以并行；这不代表任何自定义文件关系都能被 pnpm 推断出来。[递归执行](https://pnpm.io/cli/recursive)。

本例第一次先 build 再 check，是因为应用的类型入口指向公共包的 `dist/index.d.ts`。如果希望清空产物后直接跨包检查，需要另行设计 TypeScript Project References 或源码入口策略。

## 精确选择要执行的包

| 命令 | 选择范围 |
| --- | --- |
| `pnpm --filter "@garden/dashboard" run build` | 只构建应用；不会自动先构建公共包 |
| `pnpm --filter "@garden/dashboard..." run build` | 应用及其工作区依赖 |
| `pnpm --filter "...@garden/format" run check` | 公共包以及依赖它的工作区成员 |
| `pnpm -r run check` | 默认对工作区成员执行检查，不包含根项目 |

省略号放在前后含义不同。把选择器加引号，可以避免 shell 把通配符提前展开。[筛选语法](https://pnpm.io/filtering)。

给某个成员新增依赖时，同样从根目录指定成员：

```bash
pnpm --filter "@garden/dashboard" add --save-exact dayjs@1.11.13
```

给根目录新增开发工具则使用 `pnpm add -Dw 工具名`。`-w` 明确表示工作区根目录，避免误把本属于应用的依赖放错位置。

## 共享仓库时保留哪些关系

提交根目录与成员的清单、工作区配置、共享的 `pnpm-lock.yaml`、各自的源文件与编译配置。将每层的 `node_modules` 和 `dist` 排除在 Git 之外。

如果报本地包缺失，先看 `packages` 模式是否包含该目录，再看包名是否一致。如果已链接却找不到入口，检查公共包是否成功构建，以及 `exports` 的路径是否对应实际产物。
