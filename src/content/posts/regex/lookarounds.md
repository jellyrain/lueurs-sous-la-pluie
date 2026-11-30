---
title: 正则表达式：断言与条件检查
image: ./images/lookarounds-cover.webp
published: 2026-11-30
description: 用四种前后查找检查相邻内容，理解零宽的含义，再写出同时要求字母和数字的完整校验。
tags: [正则表达式, JavaScript]
category: 正则表达式
slug: regex/lookarounds
series: 正则表达式入门与提取
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/%E6%AD%A3%E5%88%99%E8%A1%A8%E8%BE%BE%E5%BC%8F/%E6%AD%A3%E5%88%99%E8%A1%A8%E8%BE%BE%E5%BC%8F%EF%BC%88%E5%9F%BA%E7%A1%80%EF%BC%89/
---

假设文字里有 `价格 $12.50`。你想取出金额 `12.50`，但不想把 `$` 也放进结果。可以先捕获数字，也可以让正则检查“前面是不是美元符号”，再只匹配数字。后者用到**断言**。

断言在当前位置检查一个条件。检查成功后，当前位置保持不变，其他规则仍从这里继续匹配。这就是“零宽”：**断言不把输入位置向前推进**。

本文沿用 JavaScript 语法。其他引擎，特别是后行断言的长度限制和支持情况，需要另行核对。

## 四种写法：看哪边，要求存在还是不存在

| 写法 | 名称 | 在当前匹配位置检查什么 |
| --- | --- | --- |
| `(?=exp)` | 正向先行断言 | 右边能匹配 `exp` |
| `(?!exp)` | 负向先行断言 | 右边不能匹配 `exp` |
| `(?<=exp)` | 正向后行断言 | 左边能匹配 `exp` |
| `(?<!exp)` | 负向后行断言 | 左边不能匹配 `exp` |

这里的“先行、后行”可以直接记成向右看、向左看。具体语法参见 [MDN 断言说明](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Regular_expressions/Assertions)。

## 用同一段文字比较四种结果

```javascript
const text = "The fat cat sat on the mat.";

console.log(text.match(/[Tt]he(?=\sfat)/g)); // ["The"]
console.log(text.match(/[Tt]he(?!\sfat)/g)); // ["the"]
console.log(text.match(/(?<=[Tt]he\s)(fat|mat)/g)); // ["fat", "mat"]
console.log("The cat sat on cat.".match(/(?<![Tt]he\s)cat/g)); // ["cat"]
```

第一条要求 `The` 或 `the` 后面紧跟空白和 `fat`，所以只有开头的 `The` 入选；` fat` 只是检查条件，不属于完整匹配。第二条反过来，留下不满足这个条件的 `the`。

第三条取 `fat` 或 `mat`，但要求左边紧挨着 `The ` 或 `the `。第四条只取没有紧跟在 `The ` 或 `the ` 后面的 `cat`，所以留下句尾那一次。

`[Tt]` 只允许两个字母。写成 `[T|t]` 会把普通竖线也加入候选字符。

## 再用短例子看清结果边界

| 规则 | 能匹配的输入 → 结果 | 不能匹配的输入 |
| --- | --- | --- |
| `(?<=B)AAA` | `BAAA` → `AAA` | `CAAA` |
| `(?<!B)AAA` | `CAAA` → `AAA` | `BAAA` |
| `AAA(?=B)` | `AAAB` → `AAA` | `AAAC` |
| `AAA(?!B)` | `AAAC` → `AAA` | `AAAB` |

四条规则的完整匹配都是 `AAA`。这不表示断言里的文字完全不能提取：如果在断言内部另写捕获组，它仍然可以捕获文字；只是这些文字不因此进入**完整匹配**。

### 看过的文字还能被后续规则使用

```javascript
console.log(/(?=AAA)AAA/.exec("AAA")[0]); // "AAA"
```

断言先检查这里是不是 `AAA`，位置没移动，后面的普通规则再从相同位置匹配 `AAA`。不要把它理解成“先从整个字符串检查一遍，再开始搜索”；断言是在正则尝试到达的具体位置检查条件。

## 提取美元符号后的金额

```javascript
const text = "价格 $12.50，原价 $20";
console.log(text.match(/(?<=\$)\d+(?:\.\d+)?/g));
// ["12.50", "20"]
```

`(?<=\$)` 检查左边的 `$`，`\d+` 至少取一位数字，`(?:\.\d+)?` 允许再跟一段小数部分。

这只是从普通文本里提取金额片段，不是完整的货币格式校验。`[0-9.]*` 会接受空字符串和多个句点，不适合直接表达一段合法金额。

如果工具不支持后行断言，也可以捕获目标部分：

```javascript
const matches = [...text.matchAll(/\$(\d+(?:\.\d+)?)/g)];
console.log(matches.map((item) => item[1])); // ["12.50", "20"]
```

## 排除某个候选字符

```javascript
console.log("ABCZ".match(/(?!B)[A-Z]/g)); // ["A", "C", "Z"]
```

到达某个位置时，`(?!B)` 先排除接下来是 `B` 的情况，再由 `[A-Z]` 真正取一个大写字母。这条规则的目标是一个字符，排除条件也针对同一个位置。

## 校验：6 到 16 位，必须同时有字母和数字

需求分成三个条件：只允许英文字母和数字，长度为 6 到 16，不能是纯字母或纯数字。

先用 `/^[a-z0-9]{6,16}$/i` 限定字符范围和长度，再排除两种不允许的情况：

```javascript
const mixed = /^(?![a-z]+$)(?![0-9]+$)[a-z0-9]{6,16}$/i;

console.log(mixed.test("abc123")); // true
console.log(mixed.test("ABC123")); // true
console.log(mixed.test("abcdef")); // false，纯字母
console.log(mixed.test("123456")); // false，纯数字
console.log(mixed.test("ab12"));   // false，太短
console.log(mixed.test("abc_123")); // false，含下划线
```

起始位置固定后，两个负向断言都从同一个位置检查整串。它们不消耗字符，后面的 `[a-z0-9]{6,16}` 仍然从开头取值；结尾 `$` 保证没有多余内容。`i` 让英文字母大小写都可接受。

也可以直接要求“至少有一个字母、至少有一个数字”：

```javascript
const mixed = /^(?=[a-z0-9]*[a-z])(?=[a-z0-9]*[0-9])[a-z0-9]{6,16}$/i;
```

这两条规则只检查所述格式。写完后，像上面一样分别准备符合条件、长度不足、纯字母、纯数字和非法字符的输入，比只试一条成功样例更容易发现问题。
