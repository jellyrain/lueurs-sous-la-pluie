---
title: 正则表达式：分组与提取
image: ./images/groups-cover.webp
published: 2026-11-30
description: 分清完整匹配和捕获组，理解贪婪、惰性与反向引用，再分步骤提取固定格式的数据。
tags: [正则表达式, JavaScript]
category: 正则表达式
slug: regex/groups
series: 正则表达式入门与提取
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/%E6%AD%A3%E5%88%99%E8%A1%A8%E8%BE%BE%E5%BC%8F/%E6%AD%A3%E5%88%99%E8%A1%A8%E8%BE%BE%E5%BC%8F%EF%BC%88%E9%AB%98%E7%BA%A7%EF%BC%89/
---

假设你已经找到 `http://example.com/path`，但只想留下协议和域名。普通搜索返回整段文字，**捕获组**可以把其中几部分单独取出来。

本文继续使用 JavaScript。若对 `[]`、`+`、`?` 还不熟悉，先读[字符、次数与匹配范围](../basics/)。

## 用括号把一段规则作为整体

`[]` 从候选字符里选一个；`()` 把一段规则包成一个整体：

| 规则 | 含义 |
| --- | --- |
| `[ab]` | 一个 `a` 或一个 `b` |
| `(ab)*` | 整段 `ab` 重复零次或多次，例如 `abab` |
| `(c|g|p)ar` | `car`、`gar` 或 `par` |
| `(T|t)he|car` | `The`、`the` 或 `car` |
| `(http|ftp|svn) abc` | 三种开头之一，后面都接空格与 `abc` |

`|` 表示候选分支。它的作用范围要看括号：`http|ftp://` 的两个分支是 `http` 和 `ftp://`；`(http|ftp)://` 才是两种协议后面都接 `://`。

## 下标 0 是完整匹配，之后才是捕获组

```javascript
const result = /(http|ftp|svn):\/\/([^/]+)/.exec("http://example.com/path");
console.log(result[0]); // "http://example.com"
console.log(result[1]); // "http"
console.log(result[2]); // "example.com"
```

`[^/]+` 表示一个或多个非斜线字符，所以第二组在下一个 `/` 前停下。这个例子只用来演示分组，不是完整的网址校验；输入若可能带查询参数、端口或用户信息，解析网址应使用 `URL` 等专门工具。

捕获组按**捕获用的左括号出现顺序**从 1 编号，嵌套时也一样：

```javascript
const result = /((ab)c)/.exec("abc");
console.log(result[1]); // "abc"，外层先编号
console.log(result[2]); // "ab"
```

### 只分组、不取值，用非捕获组

只需要域名、不需要协议时，把协议部分改成 `(?:...)`：

```javascript
const result = /(?:http|ftp|svn):\/\/([^/]+)/.exec("http://example.com/path");
console.log(result[0]); // "http://example.com"
console.log(result[1]); // "example.com"
```

非捕获组仍然参与匹配，但不占捕获组编号。断言外层的 `(?=...)`、`(?<=...)` 等也不占编号；不过，**断言内部另外写的捕获括号仍会编号**，例如 `(?=(a))a` 中的 `(a)`。

### 需要全部匹配的分组时，用 matchAll

```javascript
const text = "http://a.example ftp://b.example";
const matches = [...text.matchAll(/(http|ftp|svn):\/\/([^/\s]+)/g)];
console.log(matches.map((item) => [item[1], item[2]]));
// [["http", "a.example"], ["ftp", "b.example"]]
```

这里增加 `\s`，避免把两个网址之间的空格也吞进域名。`match` 配合 `g` 返回所有完整匹配；需要同时拿到各次捕获组时，`matchAll` 更直接。

## 用反向引用要求后面出现相同内容

`\1` 引用第一捕获组**已经匹配到的文字**：

```javascript
console.log("111 222 123".match(/(\d)\1\1/g));
// ["111", "222"]
```

`(\d)` 先取一个数字，后面的两个 `\1` 要求它再出现两次。它与 `\d{3}` 不同：后者也会接受 `123`，因为三位数字不必相同。

## 贪婪与惰性：同一个量词为什么取到不同长度

```javascript
const text = "<div>a</div><div>b</div>";
console.log(text.match(/<div>(.*)<\/div>/g));
// ["<div>a</div><div>b</div>"]

console.log(text.match(/<div>(.*?)<\/div>/g));
// ["<div>a</div>", "<div>b</div>"]
```

`.*` 默认先尽量多取，再在必要时退回，让后面的 `</div>` 也能匹配。`.*?` 则先少取，后续条件不满足时再逐渐扩展。

所以，惰性匹配并不保证永远在第一个结束标记停下；它仍然要让**后面的整段规则**匹配成功。上面得到两个结果，还依赖 `g` 继续搜索。

| 贪婪量词 | 惰性写法 | 次数范围 |
| --- | --- | --- |
| `*` | `*?`，例如 `.*?` | 零次或更多次 |
| `+` | `+?`，例如 `.+?` | 一次或更多次 |
| `?` | `??`，例如 `.??` | 零次或一次 |
| `{n,m}` | `{n,m}?` | n 到 m 次 |
| `{n,}` | `{n,}?` | 至少 n 次 |

`https?` 里的 `?` 是次数；`.*?` 最后的 `?` 是把前面的量词改成惰性。具体机制可查 [MDN 量词说明](https://developer.mozilla.org/en-US/docs/Web/JavaScript/Guide/Regular_expressions/Quantifiers)。

如果内容含有换行，可以用 `s`，或用 `[\s\S]*?` 代替 `.*?`：

```javascript
const text = "<div>a\nb</div>";
console.log(/<div>(.*?)<\/div>/s.exec(text)[1]); // "a\nb"
console.log(/<div>([\s\S]*?)<\/div>/.exec(text)[1]); // 相同结果
```

## 提取数据时，分清范围、无关内容和目标

写正则前先回答三件事：哪段固定文字能定位范围，中间允许跳过什么，最终要保留哪部分。下面是格式已经确定的练习片段；真实网页有嵌套、属性顺序变化和实体转义时，用 HTML 解析器配合 [XPath](../../xpath/paths/) 更合适。

### 先限定要处理的模块

```html
<div id="module_1">
  <div class="content">content 1</div>
</div>
<div id="module_2">
  <div class="content">content 2</div>
</div>
```

只按 `class="content"` 查找会得到两处。已知模板如上，可以先取第一个模块，再提取内部文字：

```javascript
const html = `<div id="module_1">
  <div class="content">content 1</div>
</div>
<div id="module_2">
  <div class="content">content 2</div>
</div>`;

const module = /<div id="module_1">([\s\S]*?)<\/div>\s*<div id="module_2">/.exec(html);
const content = /<div class="content">([\s\S]*?)<\/div>/.exec(module[1]);
console.log(content[1]); // "content 1"
```

第一条规则依赖后面紧接 `module_2` 来确定边界，捕获结果仍含内层的结束标签，供第二条使用。它适用于这里的固定样例，不能用来处理任意层数的 `div`。

同一模板也可以合成一条：

```javascript
const result = /<div id="module_1">\s*<div class="content">([\s\S]*?)<\/div>/.exec(html);
console.log(result[1]); // "content 1"
```

这里的定位文字是 `id="module_1"`，不要把它与正则中表示起止位置的“锚点”`^`、`$` 混为一谈。

### 跳过无关部分，只捕获字符集名称

```javascript
const meta = '<meta content="text/html; charset=utf-8" http-equiv="content-type">';
const result = /<meta[^>]*?charset=([^"\s;>]+)[^>]*>/.exec(meta);
console.log(result[1]); // "utf-8"
```

`<meta` 找到开始位置，`[^>]*?` 在当前标签里前进，`charset=` 标明目标起点，捕获组取出字符集名称，再匹配标签余下部分。这比只看最终一长串规则更容易检查。

若样例改成单引号、出现多种写法，或需要处理完整网页，就应改用解析器。下一篇[断言与条件检查](../lookarounds/)会说明：如何检查目标前后的内容，同时让结果只包含目标。
