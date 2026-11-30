---
title: XPath：沿着文档找到节点
image: ./images/paths-cover.webp
published: 2026-11-30
description: 从一份书店 XML 出发，理解节点、上下文、路径和筛选条件，分清 //、.// 与位置序号。
tags: [XPath, XML]
category: XPath
slug: xpath/paths
series: XPath 定位与提取
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/XPath/XPath%EF%BC%88%E5%9F%BA%E7%A1%80%EF%BC%89/
---

网页或 XML 文档里可能有很多标题、链接和价格。XPath 用路径表达式告诉解析器：从哪里开始，沿着什么关系寻找，再留下符合哪些条件的节点。

本系列使用 **XPath 1.0**，与后面 Python `lxml` 的例子保持一致。XPath 也有更新版本，不能把其中的新函数直接套进 1.0 引擎。语法与数据模型可查 [W3C XPath 1.0 规范](https://www.w3.org/TR/1999/REC-xpath-19991116/)。

## 先把文档看成一棵树

后面的路径都可以在这份 XML 上理解：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<bookstore>
  <book>
    <title lang="eng">Harry Potter</title>
    <author>J K. Rowling</author>
    <year>2005</year>
    <price>29.99</price>
  </book>
  <book>
    <title lang="eng">Learning XML</title>
    <price>39.95</price>
  </book>
</bookstore>
```

`bookstore` 是根元素，它上面还有一个**文档节点**。不要把两者当成同一个节点。`book`、`title`、`price` 是元素，`lang` 是属性，`Harry Potter` 是文本。

XPath 1.0 区分根、元素、属性、文本、命名空间、处理指令、注释七类节点。XML 中的空白也可能成为文本节点，所以“全部子节点”与“全部子元素”并不相同。

| 关系 | 怎样理解 | 在第一本书中的例子 |
| --- | --- | --- |
| 父节点 parent | 直接包含当前节点的上一层 | `title` 的父元素是 `book` |
| 子节点 child | 当前节点直接包含的下一层 | `book` 有 `title`、`author`、`year`、`price` 子元素 |
| 同级节点 sibling | 具有相同父节点 | 这四个元素互为同级节点 |
| 祖先 ancestor | 父节点、父节点的父节点，逐层向上 | `title` 的元素祖先有 `book`、`bookstore` |
| 后代 descendant | 子节点及更深层的子节点 | `bookstore` 的后代包括两本书及其内部节点 |

属性也有所属元素作为父节点，但**属性不是该元素的子节点**，需要用属性轴或 `@` 单独选择。HTML 可以被解析成树后使用 XPath；HTML 本身并不是 XML 的子集。

## 先确定从哪里开始

每次计算 XPath 都有一个**上下文节点**，也就是这次查找的当前位置。

| 写法 | 作用 |
| --- | --- |
| `book` | 当前节点的 `book` 子元素，等价于 `child::book` |
| `/` | 写在路径开头时，从文档根节点开始；写在路径中间时连接两个步骤 |
| `//` | 跳过中间层级；写在开头的 `//book` 从整份文档寻找 `book` |
| `.` | 当前节点 |
| `..` | 当前节点的父节点 |
| `@lang` | 当前元素的 `lang` 属性 |

假设上下文是文档根节点：

| 路径 | 选到什么 |
| --- | --- |
| `bookstore` 或 `/bookstore` | 根元素 `bookstore` |
| `bookstore/book` | `bookstore` 下面的两个 `book` 子元素 |
| `//book` | 文档中任意层级的 `book` 元素 |
| `bookstore//book` | `bookstore` 下面任意深度的 `book` 后代 |
| `//@lang` | 整份文档中名为 `lang` 的属性 |

`bookstore` 选的是名字为 `bookstore` 的子元素，不是“bookstore 的所有子节点”。从不同上下文运行相同的相对路径，结果也会不同。

### 已经找到一个局部区域时，用 .//

如果当前节点已经是某个 `book`：

```text
title
./title
.//title
//title
```

前两条都选这本书的直接 `title` 子元素；第三条选这本书内任意深度的 `title`；最后一条重新从文档根查找，会选到其他书的标题。

因此，在循环里已经拿到单个商品、单条记录后，通常要用 `.//a` 继续在当前记录内寻找。下一篇会展开说明节点之间的其他关系。

## 用方括号留下符合条件的节点

方括号中的条件叫**谓语**，可以检查位置、属性或子元素内容：

| 路径 | 本文 XML 中的结果 |
| --- | --- |
| `/bookstore/book[1]` | 第一本书，Harry Potter |
| `/bookstore/book[last()]` | 最后一本书，Learning XML |
| `/bookstore/book[last()-1]` | 倒数第二本书，Harry Potter |
| `/bookstore/book[position()<3]` | 前两本书 |
| `//title[@lang]` | 两个带 `lang` 属性的标题 |
| `//title[@lang='eng']` | 两个 `lang` 值为 `eng` 的标题 |
| `/bookstore/book[price>35.00]` | 价格 39.95 的第二本书 |
| `/bookstore/book[price>35.00]/title` | 第二本书的标题元素 |

XPath 位置从 **1** 开始。`[1]` 是选择第一项的简写，等价于 `[position()=1]`；`last()` 是当前这组候选节点的数量。

### “每组的第一项”与“全部结果的第一项”

```text
//book[1]
(//book)[1]
```

第一条选择各自父节点下面的第一个 `book` 子元素；第二条先得到整份文档的所有 `book`，再取其中第一项。本文只有一个书店，两者结果碰巧相同；有多个书店或多个列表时，区别就会出现。

同理，`//li[1]` 不保证只返回一个 `li`。想在全局只取第一个，要写 `(//li)[1]`。

### 奇数项与偶数项

```text
/bookstore/book[position() mod 2 = 1]
/bookstore/book[position() mod 2 = 0]
```

`mod` 取余数。第一条选择奇数位置，第二条选择偶数位置。表格单元格也可以这样筛选：

```text
//tr/td[position() mod 2 = 0]
//tr/td[position() mod 2 != 0]
```

条件直接写在方括号中即可。不要写成 `[position()=(position() mod 2 = 0)]`：右侧是布尔值，和位置数字比较会发生类型转换，不能表达“所有偶数项”。

## 不知道元素名时，使用通配符

| 写法 | 选到什么 |
| --- | --- |
| `/bookstore/*` | `bookstore` 的全部子元素 |
| `//*` | 整份文档的全部元素 |
| `@*` | 当前元素的全部属性 |
| `//title[@*]` | 至少有一个属性的 `title` 元素 |
| `node()` | 默认子轴上的全部子节点，包括文本、注释等 |
| `text()` | 当前节点的直接文本子节点 |

`*` 不是“任意类型节点”。默认子轴上它只匹配元素；要连文本和注释也选上，用 `node()`。

## 把几条路径的结果合在一起

`|` 对节点集取并集：

```text
//book/title | //book/price
//title | //price
/bookstore/book/title | //price
```

第一条选择书的标题与价格，第二条选择文档中的全部标题与价格，第三条把指定路径的标题与全局价格合起来。它合并的是节点，同一个节点不会重复出现；不要理解成按书自动生成“标题、价格”配对。需要逐条记录提取时，先选择 `book`，再分别读取内部字段。

<details>
<summary>补充：原子值与 Item 属于哪个版本的概念？</summary>

XPath 1.0 的主要结果类型是节点集、布尔值、数字和字符串。更高版本的数据模型引入序列，序列中的一项（Item）可以是节点或原子值等。原子值例如字符串、数字，并不是“没有父或子的节点”。

本系列的 `lxml` 例子使用 1.0，不需要先掌握更高版本的数据模型。

</details>

接下来阅读[从当前节点寻找周围节点](../axes/)，学习父节点、祖先、同级节点等方向的完整写法。
