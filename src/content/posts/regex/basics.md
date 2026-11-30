---
title: 正则表达式：字符、次数与匹配范围
image: ./images/basics-cover.webp
published: 2026-11-30
description: 用具体匹配结果理解字符类、量词、转义和锚点，分清 i、g、m、s 各自改变什么。
tags: [正则表达式, JavaScript]
category: 正则表达式
slug: regex/basics
series: 正则表达式入门与提取
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/%E6%AD%A3%E5%88%99%E8%A1%A8%E8%BE%BE%E5%BC%8F/%E6%AD%A3%E5%88%99%E8%A1%A8%E8%BE%BE%E5%BC%8F%EF%BC%88%E5%9F%BA%E7%A1%80%EF%BC%89/
---

想在一段文字里找出数字、网址或某种格式的文件名，逐个枚举字符串很麻烦。正则表达式让你写一条规则，描述要找的文字长什么样。

本系列使用 **JavaScript 正则语法**演示，可以在浏览器控制台运行。不同语言对 Unicode、断言和修饰符的支持有差别，换到 Python、Java 或编辑器搜索框时，需要核对对应工具。

## 从普通文字开始

正则 `the` 就是依次寻找 `t`、`h`、`e`。默认区分大小写：

```javascript
const text = "The fat cat sat on the mat.";
console.log(text.match(/the/g)); // ["the"]
console.log(text.match(/The/g)); // ["The"]
console.log("编号 123".match(/123/)); // 完整匹配结果在下标 0："123"
```

JavaScript 里的 `/the/g` 由两道斜线包住规则，末尾 `g` 表示查找全部匹配。后面表格只写两道斜线中间的**规则本身**；列出多个结果时，按全局搜索理解。

## 决定一个位置允许出现什么字符

| 规则 | 含义 | 输入 → 匹配结果 |
| --- | --- | --- |
| `.ar` | 一个任意字符，后面接 `ar` | `The car parked in the garage.` → `car`、`par`、`gar` |
| `[Tt]he` | 第一个字符选 `T` 或 `t` | `The car is in the garage.` → `The`、`the` |
| `ar[.]` | `ar` 后面接一个普通句点 | `A car.` → `ar.` |
| `[^c]ar` | 第一个字符不能是 `c`，后面接 `ar` | `car parked garage` → `par`、`gar` |
| `[a-z]` | 一个小写英文字母 | `A1b` → `b` |

方括号 `[]` 表示**一个字符的候选范围**，顺序不重要。`[Tt]` 一次只匹配一个字符；`(T|t)` 也能表示二选一，但它用的是下一篇会讲到的分组。

不要写成 `[T|t]`：方括号里的 `|` 是普通竖线，会额外允许 `|he` 匹配。

`^` 放在字符类开头表示排除，例如 `[^c]`；写在字符类外面则表示起始位置，含义不同。

### 常用字符类简写

| 简写 | JavaScript 中的常用含义 |
| --- | --- |
| `.` | 默认匹配一个非行终止符字符；加 `s` 后也能匹配换行 |
| `\d` / `\D` | 一个数字 `[0-9]` / 一个非数字 |
| `\w` / `\W` | 通常是 `[A-Za-z0-9_]` / 它的补集；并不代表所有语言的文字 |
| `\s` / `\S` | 一个空白字符 / 一个非空白字符 |

`\s` 包括空格、制表符、换行及其他规定的空白字符。要表达普通半角空格，可以直接写空格。`[\s\S]` 则把空白和非空白合在一起，用于匹配任意字符，包括换行。字符类的完整规则见 [MDN 字符类文档](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Regular_expressions/Character_classes)。

## 决定前一部分重复几次

量词写在字符、字符类或分组后面，限制的是**紧挨着它的前一部分**：

| 量词 | 次数 | 示例 |
| --- | --- | --- |
| `*` | 零次或更多次 | `a*` 可以匹配空字符串、`a`、`aaa` |
| `+` | 一次或更多次 | `a+` 至少需要一个 `a` |
| `?` | 零次或一次 | `https?` 可以匹配 `http`、`https` |
| `{n}` | 恰好 n 次 | `[0-9]{3}` 匹配连续三位数字 |
| `{n,}` | 至少 n 次 | `[0-9]{2,}` 匹配至少两位连续数字 |
| `{n,m}` | n 到 m 次，包含两端 | `[0-9]{2,3}` 匹配两位或三位数字 |

`+` 包含“一次”，不能解释成“大于一次”。`*` 允许零次，所以 `a*` 在没有 `a` 的位置也可能匹配出**空字符串**；这不等于它匹配了任意字符。

```javascript
console.log("The car parked in the garage #21.".match(/[a-z]+/g));
// ["he", "car", "parked", "in", "the", "garage"]

console.log("The car parked in the garage.".match(/[T]?he/g));
// ["The", "he"]，第二个来自单词 the，规则没有要求单词边界

console.log("The fat cat sat on the mat.".match(/c.+t/g));
// ["cat sat on the mat"]
```

最后一条中的 `.` 不只匹配字母，也能匹配空格；`+` 默认尽量多取，所以会一直延伸到后面的 `t`。如何让它少取，见[下一篇的贪婪与惰性匹配](../groups/)。

### 用数字例子分清“次数”与“整个值”

在 `The number was 9.9997 but we rounded it off to 10.0.` 中：

| 规则 | 全部匹配结果 |
| --- | --- |
| `[0-9]{2,3}` | `999`、`10` |
| `[0-9]{2,}` | `9997`、`10` |
| `[0-9]{3}` | `999` |

这些规则寻找的是**连续数字片段**，不会自动理解小数，也没有要求整个数字必须满足位数限制。

`\s*cat\s*` 则表示：`cat` 两边允许有零个或多个空白。它仍然可能找到 `concatenation` 中间的 `cat`。若只想找独立的英文单词，可加单词边界 `\bcat\b`。

## 把特殊符号当普通文字搜索

`.`、`*`、`+`、`?`、`^`、`$`、`|`、括号和反斜线等符号有特殊用途。需要寻找它们本身时，通常在前面加 `\`，这叫**转义**。

```javascript
console.log("版本 1.2".match(/1\.2/)[0]); // "1.2"
console.log("The fat cat sat on the mat.".match(/(f|c|m)at\.?/g));
// ["fat", "cat", "mat."]
```

第二条里的 `\.?` 表示“一个可选的普通句点”。`[.]` 也能匹配普通句点。

JavaScript 正则字面量用 `/` 作分隔符，所以匹配斜线要写 `\/`。如果用字符串创建正则，反斜线还会经过字符串语法处理：

```javascript
const first = /\d+/;
const second = new RegExp("\\d+"); // 两者的规则都是 \d+
```

## 限制匹配发生在开头或结尾

`^` 与 `$` 检查的是位置，本身不消耗字符：

```javascript
console.log(/^a/.test("abc")); // true
console.log(/^b/.test("abc")); // false
console.log("The car is parked in the garage.".match(/^(T|t)he/g));
// ["The"]，开头以外的 the 不会入选

console.log("The fat cat. sat. on the mat.".match(/(at\.)/g));
// ["at.", "at.", "at."]
console.log("The fat cat. sat. on the mat.".match(/(at\.)$/g));
// ["at."]，只剩结尾的那一次
```

寻找片段和校验整串是两件事。`/\d+/` 能在 `abc123` 里找到数字；`/^\d+$/` 要求整串都是数字。JavaScript 未加 `m` 时，`^` 和 `$` 检查整个输入的起止位置。

## 用修饰符改变查找方式

| 修饰符 | 改变什么 | 不会自动做什么 |
| --- | --- | --- |
| `i` | 忽略大小写 | 不会自动查出全部结果 |
| `g` | 在 `match` 等操作中查出全部匹配 | 不会忽略大小写 |
| `m` | 让 `^`、`$` 也检查每行的起止位置 | 不会让 `.` 匹配换行 |
| `s` | 让 `.` 也匹配行终止符 | 不会改变锚点的作用范围 |

```javascript
const text = "The fat cat sat on the mat.";
console.log(text.match(/The/gi)); // ["The", "the"]
console.log(text.match(/.(at)/g)); // ["fat", "cat", "sat", "mat"]
// 不加 g 时，match 返回首次完整匹配及捕获组等信息。

const lines = "The fat\ncat sat\non the mat.";
console.log(lines.match(/.at\.?$/g));  // ["mat."]
console.log(lines.match(/.at\.?$/gm)); // ["fat", "sat", "mat."]
```

这里想匹配可选的句点，应写 `\.?`。`(.)?` 表示“可选的任意一个非换行字符”，并不限定为句点，也不是“一个或多个”。

接下来阅读[分组与提取](../groups/)，把找到的一整段内容拆成真正需要的数据。
