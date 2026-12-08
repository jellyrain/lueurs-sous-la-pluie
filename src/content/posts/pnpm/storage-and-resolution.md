---
title: pnpm：理解依赖存储与目录结构
image: ./images/storage-and-resolution-cover.webp
published: 2026-12-08
description: 用 is-odd 的依赖链观察内容存储、虚拟存储和链接路径，解释包复用与未声明依赖的解析边界。
tags: [pnpm, Node.js, 模块解析]
category: pnpm
slug: pnpm/storage-and-resolution
series: pnpm 项目依赖管理
seriesOrder: 3
showLicense: false
---

打开 pnpm 项目的 `node_modules`，有些目录看起来像快捷方式，实际包文件又在 `.pnpm` 下面。理解这个结构，才能判断“包没装好”和“程序没有声明它需要的包”有什么不同。

本文使用 pnpm 12.23.0、Node.js 24，以及默认的 `nodeLinker: isolated`。其他 linker、全局虚拟存储或 peer dependencies 会改变实际路径；下面先研究最简单的一条依赖链。

## 准备一条确切的依赖链

在独立目录 `garden-layout` 中保存：

```json title="package.json"
{
  "name": "garden-layout",
  "version": "1.0.0",
  "private": true,
  "packageManager": "pnpm@12.23.0",
  "dependencies": {
    "is-odd": "3.0.1"
  }
}
```

先在根目录显式选择本篇要观察的布局，避免机器上的其他配置改变实验：

```yaml title="pnpm-workspace.yaml"
nodeLinker: isolated
```

安装并查看关系：

```bash
pnpm install
pnpm why is-number
node -p "require('is-odd')(3)"
```

最后输出 `true`。is-odd 3.0.1 需要 is-number 6 系列，本例锁定结果为 6.0.0；应用自己只声明了 is-odd。

## 区分三个位置

| 位置 | 保存什么 | 与项目的关系 |
| --- | --- | --- |
| 内容寻址存储 | 按内容管理的包文件 | 同一台机器的项目可以复用 |
| `node_modules/.pnpm` | 按依赖图组织的包及其依赖关系 | 默认的项目虚拟存储 |
| `node_modules/is-odd` | 项目直接依赖的入口 | 链接到虚拟存储中的实际包目录 |

运行 `pnpm store path` 可以查看当前使用的内容存储路径。它与 `.pnpm` 不是同一个目录。

将文件从内容存储导入项目时，pnpm 可以使用硬链接、写时复制克隆或普通复制，取决于 `packageImportMethod`、平台和文件系统。不能把“每个项目都有包目录”直接等同于“磁盘上重复存了每个字节”，也不能保证每次都使用硬链接。[导入方式](https://pnpm.io/settings/node-modules#packageimportmethod)。

## 沿着链接找到实际文件

本例的关键目录可简化为：

```text
node_modules/
├── is-odd → .pnpm/is-odd@3.0.1/node_modules/is-odd
└── .pnpm/
    ├── is-odd@3.0.1/node_modules/
    │   ├── is-odd/
    │   └── is-number → ../../is-number@6.0.0/node_modules/is-number
    └── is-number@6.0.0/node_modules/
        └── is-number/
```

省略了 pnpm 的管理文件及内部提升目录。在 Windows 上，目录链接的具体实现可能不同；这里的箭头只表示目录指向关系。[默认目录结构](https://pnpm.io/symlinked-node-modules-structure)。

用 Node 自己查看路径，比在文件管理器里猜更直接：

```bash
node -p "require.resolve('is-odd')"
node -p "require('node:fs').realpathSync('node_modules/is-odd')"
```

输出的绝对路径因机器而异，但默认会落到 `.pnpm/is-odd@3.0.1/node_modules/is-odd` 附近。通常情况下，Node 沿真实路径进行模块解析，所以 is-odd 能在自己的依赖环境找到 is-number。

## 为什么应用不该直接导入间接依赖

在这个新建目录中执行：

```bash
node -p "require.resolve('is-number')"
```

默认布局下会报告 `MODULE_NOT_FOUND`。这不妨碍 is-odd 正常运行，因为两次解析的调用位置不同。

如果应用确实要直接调用 is-number，声明它：

```bash
pnpm add --save-exact is-number@6.0.0
node -p "require('is-number')('42')"
```

最后输出 `true`。直接依赖应由直接使用它的包声明；不要依赖某个无关上游暂时把它带进来。

这种布局能减少应用意外使用未声明依赖，但不等于彻底的运行隔离。默认的内部提升会让部分依赖包看到额外的包；Node 的特殊解析选项、祖先目录和显式提升配置也可能影响结果。它不能充当执行不可信代码的沙箱。[linker 与提升配置](https://pnpm.io/settings/node-modules#nodelinker)。

## 遇到兼容问题时怎样处理

优先确认导入者是谁、清单是否完整、工具是否支持链接路径。如果第三方包遗漏依赖声明，可以用[Package Extensions](../dependency-fixes/)补充；如果是项目自己遗漏，就修改自己的清单。

某些工具确实需要平铺目录时，可以在 `pnpm-workspace.yaml` 中选择：

```yaml title="pnpm-workspace.yaml"
nodeLinker: hoisted
```

然后重新安装并运行原有检查。这个配置会改变布局，应与团队一起维护；不要为了一个尚未定位的问题先全量提升依赖。

也不要直接修改 `.pnpm` 中的包文件。采用硬链接时，修改可能波及共享存储；即使只是副本，重装后也可能丢失。需要可重复的代码改动时，用 `pnpm patch` 保存补丁。
