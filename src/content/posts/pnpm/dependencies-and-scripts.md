---
title: pnpm：管理依赖与运行命令
image: ./images/dependencies-and-scripts-cover.webp
published: 2026-12-08
description: 用一个日期输出程序区分 install、add、remove 和 update，掌握项目脚本、exec 与 dlx 的使用场景。
tags: [pnpm, Node.js, 依赖管理]
category: pnpm
slug: pnpm/dependencies-and-scripts
series: pnpm 项目依赖管理
seriesOrder: 2
showLicense: false
---

“把现有项目装起来”和“给项目增加一个库”是两件事。前者按清单安装，后者修改清单。混淆这两种操作，容易出现本机可以运行、提交后别人缺依赖的情况。

以下使用 pnpm 12.23.0 与 Node.js 24，在独立的 `garden-commands` 目录练习。所有命令都在该目录执行。

## 从一个可运行的小程序开始

在编辑器中新建两个文件：

```json title="package.json"
{
  "name": "garden-commands",
  "version": "1.0.0",
  "private": true,
  "type": "module",
  "packageManager": "pnpm@12.23.0",
  "scripts": {
    "start": "node index.js",
    "format": "prettier --write index.js",
    "format:check": "prettier --check index.js"
  }
}
```

```javascript title="index.js"
import dayjs from "dayjs";

const date = process.argv[2] ?? "2026-12-08";
console.log(dayjs(date).format("YYYY-MM-DD"));
```

增加依赖并执行：

```bash
pnpm add --save-exact dayjs@1.11.13
pnpm add -D --save-exact prettier@3.6.2
pnpm run start 2026-12-09
```

应用输出：

```text
2026-12-09
```

脚本名后面的日期会传给 `node index.js`，由 `process.argv[2]` 读取。pnpm 自身的选项放在脚本名前，程序的参数放在脚本名后；不要把其他包管理器的参数分隔习惯直接套过来。[运行脚本](https://pnpm.io/cli/run)。

## 把依赖放在正确的位置

| 命令 | 清单中的位置 | 适用情况 |
| --- | --- | --- |
| `pnpm add dayjs@1.11.13` | `dependencies` | 程序运行时需要的库 |
| `pnpm add -D prettier@3.6.2` | `devDependencies` | 格式化、编译或测试工具 |
| `pnpm add -O 某个包` | `optionalDependencies` | 业务能明确处理缺失情况的可选组件 |
| `pnpm add --save-exact dayjs@1.11.13` | 保存精确版本 | 不为新声明自动加版本范围前缀 |

不能只因为某个包“只在我的电脑上用”，就把它装成全局依赖。构建工具应写进项目，其他人的安装和 CI 才能得到它。[添加依赖](https://pnpm.io/cli/add)。

`devDependencies` 表示依赖用途，不表示构建时可以省略。例如 TypeScript 应用要先用编译器构建，再决定运行环境是否只安装生产依赖。

## 安装、更新、删除各自改变什么

```bash
pnpm install
pnpm update dayjs
pnpm remove dayjs
```

`install` 根据已有清单和锁文件安装；`update` 请求在允许范围内更新；`remove` 删除对应声明并更新安装结果与锁文件。上例将 dayjs 精确锁定为 `1.11.13`，所以普通 `update dayjs` 不会自动跨到其他版本。

删除后，`index.js` 仍然导入 dayjs，运行就会失败。删除依赖时也要删掉对应代码，或者选择替代实现。继续练习前重新添加：

```bash
pnpm add --save-exact dayjs@1.11.13
```

## 分清 run、exec 与 dlx

格式化这个文件有三种不同目的的入口：

```bash
pnpm run format
pnpm exec prettier --check index.js
pnpm dlx prettier@3.6.2 --check index.js
```

| 入口 | 命令从哪里来 | 何时使用 |
| --- | --- | --- |
| `run` | `package.json` 的 `scripts` | 团队共享固定的检查、构建或启动流程 |
| `exec` | 当前项目执行环境；把本地 `.bin` 加进 PATH | 直接调用已安装的命令行工具 |
| `dlx` | 获取指定的工具包后执行 | 临时运行脚手架或一次性工具 |

`exec` 也能找到 PATH 中已有的系统命令，不会替你下载一个缺失工具。`dlx` 不把工具加入项目依赖，不能代替项目中需要长期复现的工具声明。pnpm 12 的文档将它称为 `pnx`，`pnpm dlx` 仍是别名。[exec](https://pnpm.io/cli/exec)、[pnx / dlx](https://pnpm.io/cli/pnx)。

首次格式化后，检查命令成功时退出码为零。`--check` 只检查，`--write` 才修改文件。临时执行的工具同样是在本机运行代码，执行前应确认具体包名和版本。

## 查看依赖再决定怎么改

```bash
pnpm list --depth 0
pnpm why dayjs
pnpm outdated
```

`list` 查看当前安装的直接依赖，`why` 追踪一个包为什么出现，`outdated` 对照注册表检查可更新版本。最后一条需要网络，查到有更新也不等于应该立即更新；升级步骤见[控制版本与锁文件](../versions-and-lockfile/)。

修改依赖后，一起检查并提交 `package.json` 和 `pnpm-lock.yaml`。只提交其中一个，会让别人安装时才发现两者不一致。
