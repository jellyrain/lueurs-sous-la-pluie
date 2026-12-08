---
title: pnpm：管理安装脚本与构建权限
image: ./images/build-permissions-cover.webp
published: 2026-12-08
description: 制作一个只生成文本文件的本地依赖，实看 pnpm 12 阻止、允许和拒绝安装脚本的结果，并区分依赖权限与项目脚本。
tags: [pnpm, Node.js, 构建]
category: pnpm
slug: pnpm/build-permissions
series: pnpm 项目依赖管理
seriesOrder: 7
showLicense: false
---

依赖下载完成后，安装仍可能失败：有的包需要执行 `install` 或 `postinstall`，生成文件、编译扩展或准备二进制程序。pnpm 12 会检查这类依赖构建是否经过允许。

本文使用 pnpm 12.23.0、Node.js 24。先制作一个只在自身目录生成文本文件的小包，观察权限决定的实际效果，再介绍真实项目的处理顺序。

## 制作一个能看见构建结果的依赖

新建 `garden-permissions` 目录，保存根清单：

```json title="package.json"
{
  "name": "garden-permissions",
  "version": "1.0.0",
  "private": true,
  "packageManager": "pnpm@12.23.0"
}
```

再创建 `vendor/garden-builder`，放入两个文件：

```json title="vendor/garden-builder/package.json"
{
  "name": "garden-builder",
  "version": "1.0.0",
  "main": "built.cjs",
  "files": ["build.cjs"],
  "scripts": {
    "postinstall": "node build.cjs"
  }
}
```

```javascript title="vendor/garden-builder/build.cjs"
const fs = require("node:fs");
const path = require("node:path");

fs.writeFileSync(
  path.join(__dirname, "built.cjs"),
  'module.exports = "garden build ready";\n'
);
```

从根目录打包：

```bash
pnpm --dir vendor/garden-builder pack --pack-destination ../..
pnpm add ./garden-builder-1.0.0.tgz
```

压缩包故意不包含 `built.cjs`，只有安装脚本能生成入口。第一次安装尚未审批时，pnpm 12 默认的严格检查会以非零状态退出，报告依赖构建未获允许，常见标识为 `ERR_PNPM_IGNORED_BUILDS`。依赖可能已经下载或链接，因此安装失败不能理解为“什么都没发生”。

## 先看脚本做什么，再决定是否允许

本例的脚本只有上面一段文件写入，可以逐行检查。实际依赖应确认包来源、版本和脚本内容，以及它需要的系统工具和网络访问。

交互终端可以执行：

```bash
pnpm approve-builds
```

选择需要构建的包并确认。CI 没有人操作，应该提前提交经过检查的权限决定。对于这个已知的本地包，可以直接在根目录的 `pnpm-workspace.yaml` 写入：

```yaml title="pnpm-workspace.yaml"
allowBuilds:
  "garden-builder@file:garden-builder-1.0.0.tgz": true
```

本例依赖来自本地压缩包，允许规则使用错误信息中的完整包标识。普通注册表依赖可以使用 `esbuild: true` 这样的包名规则；不能假定包名允许规则也会批准同名的文件或 Git 来源。如果文件已有其他配置，保留它们，只合并这个键。然后执行：

```bash
pnpm install
pnpm rebuild garden-builder
node -p "require('garden-builder')"
```

最后输出：

```text
garden build ready
```

安装会按当前权限处理待构建依赖；显式 `rebuild` 可以重新执行所选依赖的构建，但它仍受权限和脚本配置约束。[审批命令](https://pnpm.io/cli/approve-builds)、[rebuild](https://pnpm.io/cli/rebuild)。

## 允许、拒绝和未决定有不同含义

| 配置状态 | 含义 |
| --- | --- |
| 完整文件来源标识设为 `true` | 允许这个匹配项运行依赖构建脚本 |
| `garden-builder: false` | 已决定拒绝，不应再次当成待审批项 |
| 没有决定 | 尚未审查；默认严格模式下会使安装失败 |

`false` 不是“暂时先跳过，下次自动再问”。`strictDepBuilds: false` 则把未审批的情况从错误降为警告，它不会等价于批准脚本执行。[构建配置](https://pnpm.io/settings/build#allowbuilds)。

把已构建包改成 `false` 后，旧的生成文件可能还在。要验证拒绝状态，应在新的工作副本中安装，不能仅凭旧项目仍然可以运行，就认定策略没有生效。

## permissions 与旧配置的区别

pnpm 12.23.0 也支持以下写法：

```yaml
permissions:
  "garden-builder@file:garden-builder-1.0.0.tgz":
    build: true
```

同一包的 `permissions` 构建决定优先于 `allowBuilds`。当文件已有 `permissions` 设置时，审批命令会向那里记录 build 决定；否则通常写入 `allowBuilds`。教程统一采用后者，便于观察单项权限。

旧资料里的 `onlyBuiltDependencies`、`neverBuiltDependencies`、`ignoredBuiltDependencies` 等配置已经被替代。升级时需要核对版本，不能把旧字段原样复制后假定仍然有效。[当前配置与替代关系](https://pnpm.io/settings/build)。

## 项目脚本与依赖构建分开看

`allowBuilds` 管的是依赖安装过程中的构建权限，不会替你审批每次 `pnpm run build`。项目清单里的脚本、显式运行的命令，以及配置钩子，各有自己的执行入口。

`--ignore-scripts` 用于跳过安装生命周期脚本，但不是任意 JavaScript 执行的隔离开关；配置钩子等仍需要单独理解。不要把它当成浏览不可信仓库时的完整沙箱。

## 真实原生依赖失败时怎样排查

先分清是未批准构建，还是构建已经获准却执行失败。前者检查当前包对应的匹配项；后者查看脚本的首个失败命令、Node.js 版本、CPU 架构、编译工具以及二进制下载地址。

提交权限配置与相应锁文件后，让 CI 执行冻结安装。不要在 CI 中临时批准所有包，也不要把交互式审批直接放进无人操作的步骤；需要允许哪些构建，应当是可审阅的项目配置。
