---
title: XPath：从当前节点寻找周围节点
image: ./images/axes-cover.webp
published: 2026-11-30
description: 把轴理解成查找方向，分清后代、同级和文档顺序，再查阅节点测试与运算符。
tags: [XPath, XML]
category: XPath
slug: xpath/axes
series: XPath 定位与提取
seriesOrder: 2
showLicense: false
sourceLink: https://jellyrain.github.io/learn/XPath/XPath%EF%BC%88%E5%9F%BA%E7%A1%80%EF%BC%89/
---

已经找到一条记录后，下一步不一定是继续向下找。你可能要找包住它的列表、后面一条同级记录，或者上方最近的某个容器。

XPath 把这些查找方向称为**轴（axis）**。把“从当前节点往哪里找”说清楚，再加上元素名和筛选条件，就能写出路径。

## 一个路径步骤包含三部分

完整写法是：

```text
轴名称::节点测试[筛选条件]
```

例如 `child::book[price>35]`：先往子节点方向找，再只看 `book` 元素，最后留下价格大于 35 的书。筛选条件可以没有，也可以连续写多个。

路径中的 `/` 把步骤连起来。`/bookstore/book/title` 是从文档根出发的绝对路径；`book/title` 是从当前节点出发的相对路径。

| 完整步骤 | 常用简写或含义 |
| --- | --- |
| `child::book` | `book`，名字为 `book` 的直接子元素 |
| `attribute::lang` | `@lang`，当前元素的属性 |
| `child::*` | `*`，全部直接子元素 |
| `attribute::*` | `@*`，全部属性 |
| `child::text()` | `text()`，直接文本子节点 |
| `child::node()` | `node()`，全部直接子节点 |
| `child::*/child::price` | `*/price`，下一层元素下面的 `price` 子元素 |

节点测试决定最终选哪类节点。以下示例大多使用元素名或 `*`，所以结果是元素；换成 `node()` 时，某些轴也能选到文本、注释等节点。

## 用一个小目录理解各个方向

```html
<div id="catalog">
  <ul id="books">
    <li id="a"><a>第一本</a></li>
    <li id="b"><a>第二本</a></li>
    <li id="c"><a>第三本</a></li>
  </ul>
  <p id="note">目录结束</p>
</div>
```

假设当前节点是 `id="b"` 的 `li`：

| 方向 | 表达式 | 结果 |
| --- | --- | --- |
| 自己 | `self::li` | `b` 本身 |
| 父节点 | `parent::ul` 或 `..` | `books` 列表 |
| 子元素 | `child::a` 或 `a` | 第二本书的链接 |
| 后代 | `descendant::a` | 里面所有层级的 `a`，本例只有一个 |
| 后代及自己 | `descendant-or-self::*` | 当前 `li` 和它的 `a` |
| 祖先 | `ancestor::div` | `catalog` 容器 |
| 祖先及自己 | `ancestor-or-self::li` | 当前 `li`，本例没有其他 `li` 祖先 |
| 后面的同级元素 | `following-sibling::li` | `c` |
| 前面的同级元素 | `preceding-sibling::li` | `a` |
| 文档中后面的元素 | `following::*` | `c`、`c` 内的 `a`、`note` |
| 文档中前面的元素 | `preceding::*` | `a`、`a` 内的链接元素 |

还有 `attribute` 轴选择属性，`namespace` 轴选择命名空间节点。命名空间节点与元素不同；如果 XML 使用命名空间，通常应在宿主工具中绑定前缀再写路径，具体见 [lxml 的命名空间用法](https://lxml.de/xpathxslt.html#namespaces-and-prefixes)。

### following 与 following-sibling 有什么区别

`following-sibling` 只看同一个父节点下、排在后面的节点。上面的 `note` 和当前 `li` 父节点不同，所以不会入选。

`following` 按文档顺序看当前节点之后的节点，但**排除当前节点自己的后代**，也不包含属性和命名空间节点。它可以选到后续其他分支里的节点，例如 `note`。

`preceding` 方向相反，选当前节点之前的节点，但排除祖先，也不包含属性和命名空间节点。它不是“前面的所有父元素”。轴的边界以 [W3C 的轴定义](https://www.w3.org/TR/1999/REC-xpath-19991116/#axes)为准。

### 找“最近一个”时，留意反向轴

```text
preceding-sibling::li[1]
ancestor::*[1]
```

`preceding-sibling` 和 `ancestor` 是反向轴。直接放在这一步上的 `[1]` 分别表示最近的前一个 `li`、最近的祖先元素。

加括号后再筛选，含义会改变：`(preceding-sibling::li)[1]` 对括号结果按文档顺序取第一项，可能得到更早的那一项。不要单凭返回列表的显示顺序来判断某个轴的 `[1]`。

## 与前一篇的路径写法对应起来

在[书店 XML](../paths/)里，以下步骤依旧可以直接使用：

```text
descendant::book
ancestor::book
ancestor-or-self::book
```

第一条找当前节点下面所有层级的 `book`；第二条向上找 `book` 祖先；第三条还会检查当前节点自己是不是 `book`。

`//` 是缩写。例如 `.//book` 展开后是：

```text
./descendant-or-self::node()/child::book
```

它先把当前节点及后代作为查找起点，再选择各自的 `book` 子元素。这也解释了为什么 `.//book[1]` 与 `(.//book)[1]` 不一定相同：前者的 `[1]` 仍然作用在最后那一步上。

## 运算符：数字、比较和条件组合

| 运算符 | 示例 | 结果或作用 |
| --- | --- | --- |
| `+`、`-`、`*` | `6 + 4`、`6 - 4`、`6 * 4` | `10`、`2`、`24` |
| `div`、`mod` | `8 div 4`、`5 mod 2` | `2`、`1` |
| `=`、`!=` | `price = 9.80`、`price != 9.80` | 比较价格与数值 |
| `<`、`<=` | `price < 9.80`、`price <= 9.80` | 小于、小于等于 |
| `>`、`>=` | `price > 9.80`、`price >= 9.80` | 大于、大于等于 |
| `or` | `price = 9.80 or price = 9.70` | 至少一个条件满足 |
| `and` | `price > 9.00 and price < 9.90` | 两个条件都满足 |
| `\|` | `//book \| //cd` | 合并两个节点集 |

`*` 的含义由位置决定：`6 * 4` 是乘法，`child::*` 中是节点测试。除法写 `div`，因为 `/` 已经用于路径。

下面这条路径同时要求两个属性满足条件：

```text
//li[@data='24' and @code='55']
```

把 `and` 改为 `or`，就变成满足任意一个条件即可。`|` 则是合并节点结果，不能直接替换成布尔运算符。

### 节点集比较不等于逐项做普通数值比较

在 XPath 1.0 中，节点集与数值比较时，通常是在检查其中是否存在满足条件的节点。例如一条记录有多个 `price` 子元素时，`price = 9.80` 与 `price != 9.80` 可能同时为真：一项等于 9.80，另一项不等于。

`not(price = 9.80)` 才是否定“存在一项价格等于 9.80”。日常筛选时先确认字段是不是单值，能避免这种难发现的差别。

下一篇[用 Python 提取网页数据](../extraction/)会把路径放进 `lxml` 实际运行，比较元素、文本和属性三种结果。
