---
title: pnpm：安装工具并启动第一个项目
image: ./images/getting-started-cover.webp
published: 2026-12-08
description: 安装并固定 pnpm 12.23.0，从空目录建立 TypeScript 项目，完成依赖安装、类型检查、编译和运行。
tags: [pnpm, Node.js, TypeScript]
category: pnpm
slug: pnpm/getting-started
series: pnpm 项目依赖管理
seriesOrder: 1
showLicense: false
---

接手一个 Node.js 项目，第一步通常是安装依赖，再运行开发或构建命令。pnpm 负责获取依赖、维护锁文件和执行项目脚本；TypeScript 编译器等工具仍由项目自己选择。

本文从空目录建立一个会输出营业日期的小应用。系列示例固定使用 **pnpm 12.23.0、Node.js 24 和 TypeScript 5.9.3**。先检查环境，再写文件，最后看到编译后的程序输出。遇到具体问题也可以从 [pnpm 问题导航](../../../pnpm/)进入对应文章。

## 安装并确认实际使用的程序

先安装 Node.js 24，然后在终端执行：

```bash
node --version
npm install --global pnpm@12.23.0
pnpm --version
```

最后一条应显示：

```text
12.23.0
```

这里通过 npm 完成首次安装，后面的项目操作统一使用 pnpm。pnpm 12 本身是原生可执行程序，但本教程的应用和 TypeScript 工具仍需要 Node.js。[安装方式与运行条件](https://pnpm.io/installation)。

如果显示的版本不对，检查 PATH 中是否有另一份安装。PowerShell 用 `Get-Command pnpm -All`，Bash 用 `type -a pnpm`。修正对应的 PATH 后重新打开终端；只在某个旧窗口里反复安装，可能始终调用旧程序。

## 建立项目并固定工具版本

创建目录并进入：

```bash
mkdir garden-app
cd garden-app
pnpm init
```

将生成的 `package.json` 改成下面的完整内容：

```json title="package.json"
{
  "name": "garden-app",
  "version": "1.0.0",
  "private": true,
  "type": "module",
  "packageManager": "pnpm@12.23.0",
  "engines": {
    "node": ">=24 <25"
  },
  "scripts": {
    "check": "tsc --noEmit",
    "build": "tsc",
    "start": "node dist/index.js"
  }
}
```

`private` 防止误发布；`type` 选择 ESM；`packageManager` 声明团队使用的包管理器版本。`engines.node` 描述应用的 Node.js 范围，不能代替安装 Node.js，也不能当成必然阻止不兼容环境的开关；严格检查还取决于 `engineStrict` 配置。[清单字段](https://pnpm.io/package_json)。

安装运行时依赖和编译工具：

```bash
pnpm add --save-exact dayjs@1.11.13
pnpm add --save-dev --save-exact typescript@5.9.3
```

安装后 `dependencies` 中会出现 `dayjs`，`devDependencies` 中会出现 `typescript`。`--save-exact` 保存精确版本，便于第一次练习时得到一致的直接依赖声明。

## 写出源文件和编译配置

新建 `src` 目录，在编辑器里保存以下两个文件：

```json title="tsconfig.json"
{
  "compilerOptions": {
    "target": "ES2022",
    "module": "NodeNext",
    "moduleResolution": "NodeNext",
    "rootDir": "src",
    "outDir": "dist",
    "strict": true,
    "esModuleInterop": true
  },
  "include": ["src/**/*.ts"]
}
```

```typescript title="src/index.ts"
import dayjs from "dayjs";

const openingDay = dayjs("2026-12-08").format("YYYY-MM-DD");
console.log(`Garden opens on ${openingDay}`);
```

执行检查、编译和运行：

```bash
pnpm run check
pnpm run build
pnpm run start
```

应用输出为：

```text
Garden opens on 2026-12-08
```

`check` 只检查类型，`build` 生成 `dist/index.js`，`start` 执行生成的 JavaScript。pnpm 只是按 `scripts` 调用这些命令；把脚本起名为 `build` 不会自动带来编译能力。

## 哪些文件需要交给其他人

pnpm 12 的项目安装设置写在 `pnpm-workspace.yaml`，即使项目只有一个包也可以使用这个文件。不要把旧版 `package.json` 里的 `pnpm` 配置块照搬过来；认证等敏感配置另行维护，不提交凭据。[配置文件的职责](https://pnpm.io/configuring)。

现在目录大致如下：

```text
garden-app/
├── package.json
├── pnpm-lock.yaml
├── tsconfig.json
├── src/
│   └── index.ts
├── node_modules/
└── dist/
```

将下面的内容写入 `.gitignore`：

```text title=".gitignore"
node_modules/
dist/
```

提交 `package.json`、`pnpm-lock.yaml`、`tsconfig.json` 和源代码。依赖目录由安装重建，编译产物由构建重建。其他人在相同工具环境下获取项目后运行：

```bash
pnpm install --frozen-lockfile
pnpm run check
pnpm run build
pnpm run start
```

冻结安装要求依赖声明与锁文件匹配。它不会修正一份过期锁文件，也不能固定操作系统、环境变量或外部服务。[安装命令](https://pnpm.io/cli/install)。

## 启动失败时先区分哪一步

| 现象 | 先检查什么 |
| --- | --- |
| 找不到 `pnpm` | 安装位置是否进入当前终端的 PATH |
| 找不到 `tsc` | 是否在含 `package.json` 的目录安装过开发依赖 |
| 找不到 `dist/index.js` | 是否先成功运行 `pnpm run build` |
| 冻结安装报告锁文件过期 | 是否改过清单，却没有更新并提交锁文件 |
| 下载失败 | 包名和版本是否存在，注册表、代理及证书是否可用 |

如果安装提示依赖构建尚未审批，转到[安装脚本与构建权限](../build-permissions/)，按报错中的具体包处理。这个最小示例使用的 dayjs 与 TypeScript 不需要额外的依赖构建审批。
