---
title: pnpm：控制依赖版本与锁文件
image: ./images/versions-and-lockfile-cover.webp
published: 2026-12-08
description: 区分版本范围与实际安装结果，通过一次可控升级理解冻结安装、锁文件差异和 peer dependencies。
tags: [pnpm, 依赖管理, 版本控制]
category: pnpm
slug: pnpm/versions-and-lockfile
series: pnpm 项目依赖管理
seriesOrder: 4
showLicense: false
---

两个人拿到同一个 `package.json`，如果没有锁文件，可能在不同日期得到不同的依赖图。版本范围描述“允许哪些版本”，锁文件记录“这次解析选择了什么”；两者承担的工作不同。

以下使用 pnpm 12.23.0、Node.js 24。在独立目录 `garden-versions` 中完成一次从 dayjs 1.11.12 到 1.11.13 的可控变更。

## 先有一份可以检查的安装结果

保存两个文件：

```json title="package.json"
{
  "name": "garden-versions",
  "version": "1.0.0",
  "private": true,
  "type": "module",
  "packageManager": "pnpm@12.23.0",
  "scripts": {
    "test": "node verify.mjs"
  },
  "dependencies": {
    "dayjs": "1.11.12"
  }
}
```

```javascript title="verify.mjs"
import assert from "node:assert/strict";
import dayjs from "dayjs";

assert.equal(dayjs("2026-12-08").format("YYYY/MM/DD"), "2026/12/08");
console.log("date check passed");
```

执行：

```bash
pnpm install
pnpm test
pnpm list --depth 0
```

断言成功后显示 `date check passed`。在 Git 中提交这份可工作的清单、锁文件和测试，再开始升级，回退时才有明确起点。

## 版本范围不会固定整棵依赖图

| 声明 | 允许的稳定版本范围 |
| --- | --- |
| `1.11.12` | 仅这个版本 |
| `~1.11.12` | `>=1.11.12 <1.12.0` |
| `^1.11.12` | `>=1.11.12 <2.0.0` |
| `^0.2.3` | `>=0.2.3 <0.3.0` |
| `^0.0.3` | `>=0.0.3 <0.0.4` |

预发布版本还涉及额外的匹配规则，不能只比较数字大小。[npm 的语义化版本范围](https://github.com/npm/node-semver#ranges)。

即使所有直接依赖都写成精确版本，它们自己的依赖仍可能使用范围。要共享完整的解析结果，还需要锁文件。锁文件也会记录 importer、依赖快照及完整性等信息；应由 pnpm 维护，不要手工拼接一个看起来相似的版本号。

## 故意制造一次冻结安装失败

只把 `package.json` 中 dayjs 改成 `1.11.13`，先不更新锁文件，然后执行：

```bash
pnpm install --frozen-lockfile
```

应以非零状态退出，指出锁文件与清单不一致，常见错误标识为 `ERR_PNPM_OUTDATED_LOCKFILE`。冻结模式要求已有锁文件可以满足当前声明，不替你重新解析和改写它。[install 的冻结模式](https://pnpm.io/cli/install#--frozen-lockfile)。

在开发环境中确认这次变更确实是自己需要的，再执行：

```bash
pnpm install
pnpm test
git diff -- package.json pnpm-lock.yaml
```

确认差异是预期的 dayjs 升级，并且测试仍然通过，然后一起提交两个文件。CI 遇到同类错误时，通常应该修复开发分支的锁文件，而不是把 CI 改成永久允许重写。

## 主动更新与普通安装有什么区别

```bash
pnpm outdated
pnpm update dayjs
pnpm update dayjs --latest
```

`outdated` 用来发现候选版本；`update dayjs` 尊重清单的范围；`--latest` 可以越过原范围，连同清单声明一起调整。在本例的精确声明下，普通更新不应跨出 1.11.13。[更新规则](https://pnpm.io/cli/update)、[过期依赖检查](https://pnpm.io/cli/outdated)。

这些是不同目的的命令，不必按顺序全部运行。对重要依赖，可以直接选择经过确认的目标：

```bash
pnpm add --save-exact dayjs@1.11.13
pnpm test
```

升级应围绕一个包或一组相关包进行，读取变更说明并运行受影响功能的检查。锁文件差异很大时，先确认包管理器版本和配置是否变化，不要只看清单多改了几行。

## peer dependencies 是对宿主环境的要求

插件可能要求宿主提供某个框架版本。例如一个插件声明 `react: ^19` 的 peer dependency，意思是它预期与宿主的 React 19 协作。安装目录里能找到 React，不代表插件与当前宿主版本兼容。

pnpm 可以按配置自动安装非可选 peer，但这不会消除多个插件之间的版本冲突。排查时查看报错中的需求范围与实际版本，结合 `pnpm why 包名` 找到来源。需要让不满足的 peer 要求直接阻止安装时，在项目配置中设置：

```yaml title="pnpm-workspace.yaml"
strictPeerDependencies: true
```

不要用“忽略全部 peer 检查”代替确认插件支持范围。[peer 解析与检查配置](https://pnpm.io/settings/peer-dependencies)。

## 回退依赖也要回退相应文件

发现升级有问题，恢复已知正常提交中的 `package.json` 与 `pnpm-lock.yaml`，再执行冻结安装和测试。需要撤销整个升级提交时可以用 `git revert`；工作区有其他修改时，先检查差异再决定恢复范围。

锁文件提高的是依赖解析的可重复性。原生扩展、操作系统、CPU 架构、环境变量和远端资源仍可能导致不同结果，因此还需要在 CI 中明确运行环境。
