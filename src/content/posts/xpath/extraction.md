---
title: XPath：用 Python 提取网页数据
image: ./images/extraction-cover.webp
published: 2026-11-30
description: 用可运行的 lxml 样例提取链接、文字和属性，比较局部查找、条件函数及节点关系的实际结果。
tags: [XPath, Python, lxml]
category: XPath
slug: xpath/extraction
series: XPath 定位与提取
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/XPath/XPath%EF%BC%88%E9%AB%98%E7%BA%A7%EF%BC%89/
---

一条 XPath 在语法上没问题，运行后却可能选到别的列表，或者只取到半个标题。最有效的检查方式是准备一份小样例，把选中的节点和返回值直接打印出来。

下面使用 Python 的 `lxml`。它支持 XPath 1.0，`.xpath()` 根据表达式返回元素列表、字符串列表、布尔值、数字或字符串。返回类型与命名空间的说明见 [lxml 官方文档](https://lxml.de/xpathxslt.html)。

## 准备一份可重复运行的样例

在你的 Python 环境中安装：

```bash
python -m pip install lxml
```

把下面内容保存到 `xpath_demo.py`。后面的代码都接在它后面运行：

```python
from lxml import etree

html = """
<html><body>
  <div id="testid">
    <ul id="books">
      <li id="item-a" class="item-0" data="24" code="55"><a id="book-a" href="/test/1">Harry <em>Potter</em></a> <span id="price-a">29.99</span></li>
      <li id="item-b" class="item-1" data="24"><a id="book-b" href="/test/2">Learning XML</a></li>
      <li id="item-c" class="test-book"><a id="book-c" href="/other/3">XPath guide</a></li>
    </ul>
  </div>
  <ul id="other"><li class="item-0">其他列表</li></ul>
</body></html>
"""

root = etree.HTML(html)
books = root.xpath('//ul[@id="books"]')[0]
first = books.xpath('./li')[0]

print(books.tag)  # ul
print(first.get("id"))  # item-a
```

`root` 是解析后的根元素，`books` 是指定列表，`first` 是列表中第一条记录。实际数据中，索引 `[0]` 前要先确认列表非空；这里的样例保证节点存在。

## 在局部节点内查找，用 .//

```python
print(len(books.xpath('.//li')))  # 3，只查 books 内部
print(len(books.xpath('//li')))   # 4，重新查整份文档

print(root.xpath('//li[1]/@id'))    # ['item-a']，另一个列表的首项没有 id
print(len(root.xpath('//li[1]')))   # 2，每个父节点下面的第一个 li
print(len(root.xpath('(//li)[1]'))) # 1，全部 li 中的第一个
```

开头的 `//` 不会因为是在 `books` 对象上调用就自动限制范围。循环提取列表里的每一条记录时，优先使用 `./`、`.//`。

## 元素、直接文本、后代文本是三种结果

```python
print(first.xpath('./a'))
# 元素对象列表，显示形式类似 [<Element a at ...>]

print(first.xpath('./a/text()'))
# ['Harry ']

print(first.xpath('.//text()'))
# ['Harry ', 'Potter', ' ', '29.99']

print(first.xpath('string(./a)'))
# Harry Potter

print(first.xpath('string(.)'))
# Harry Potter 29.99
```

`/text()` 只取直接文本子节点，所以链接里的 `<em>Potter</em>` 不在 `./a/text()` 里。`.//text()` 会返回后代文本，通常是多个字符串。`string(.)` 把当前节点的后代文本按文档顺序连接成一个字符串，**不会主动补空格**。

同样的查找写成完整路径是：

```python
print(root.xpath('//li[@class="item-0"]/a/text()'))
print(root.xpath('//li[@class="item-0"]//text()'))
print(root.xpath('string(//li[@class="item-0"])'))
```

注意，本文有两个 `class="item-0"`。`string(节点集)` 只取其中文档顺序第一项的字符串值，不会把两条记录都转成字符串。要逐条获取，应先循环：

```python
for item in books.xpath('./li'):
    title = item.xpath('normalize-space(string(./a))')
    href = item.xpath('./a/@href')
    print(title, href[0] if href else None)
```

输出：

```text
Harry Potter /test/1
Learning XML /test/2
XPath guide /other/3
```

`normalize-space` 去掉首尾空白，并把中间连续空白压成一个空格，适合这里的标题文本；有意保留缩进或换行的内容则不应这样处理。

## 属性用 @，不要当作普通子元素

```python
print(first.xpath('./a/@id'))       # ['book-a']
print(first.xpath('.//@id'))        # ['item-a', 'book-a', 'price-a']
print(first.xpath('attribute::class'))  # ['item-0']
print(first.xpath('@*'))            # 当前 li 的所有属性值
```

`./a/@id` 取直接子元素 `a` 的 `id`；`.//@id` 取当前元素及后代元素上的 `id`。属性没有“子孙属性”这种层级，这里的层级说的是**属性所属的元素**。

同样的查找也可以写成完整路径：

```python
print(root.xpath('//ul/li/attribute::*'))
print(root.xpath('//ul/li/attribute::class'))
print(root.xpath('//li[@class="item-0"]/a/@id'))
print(root.xpath('//li[@class="item-0"]//@id'))
```

最后一条使用的是完整绝对查找起点。已经持有 `first` 时，用 `.//@id` 更容易看出查找范围。

## 使用函数筛选文本、属性和数量

| 表达式 | 本文样例里的效果 |
| --- | --- |
| `//a[contains(., 'Harry')]` | 选择完整文本包含 Harry 的链接 |
| `//*[contains(@href, 'test')]` | 选择 href 含 test 的两个链接 |
| `//li[starts-with(@class, 'test')]` | 选择 class 以 test 开头的第三条记录 |
| `//ul[count(li)>2]` | 选择有三个直接 li 子元素的 books 列表 |
| `//li[not(@data)]` | 选择没有 data 属性的记录 |
| `//li[@data='24' or @code='55']` | 本例选择 books 的前两条 |
| `//li[@data='24' and @code='55']` | 本例只选择第一条 |

`//ul[count(li)>10]` 表示至少 11 个直接 `li` 子元素，放到本文样例会得到空列表。`count(li)` 不包括更深层嵌套列表里的 `li`；需要统计全部后代时才使用 `count(.//li)`。

### contains(text(), ...) 容易漏掉什么

```python
print(first.xpath('./a[contains(text(), "Potter")]'))  # []
print(len(first.xpath('./a[contains(., "Potter")]'))) # 1
```

在 XPath 1.0 中，函数参数位置的 `text()` 节点集通常会转换为第一项的字符串。它既没有包含 `<em>` 里的文本，也不等于“检查所有文本片段”。`contains(., "Potter")` 使用当前元素的完整字符串值，适合这个场景。

因此，`//*[contains(text(), "123")]` 与 `//*[contains(., "123")]` 的范围不同；后者还可能选到包含该文本的祖先元素。最好先用 `//a`、`//li` 等限定目标元素。

## 实际查看父、子、祖先与同级节点

```python
print([node.tag for node in books.xpath('child::*')])
# ['li', 'li', 'li']

print(first.xpath('parent::ul/@id'))  # ['books']
print(first.xpath('ancestor::div/@id'))  # ['testid']
print(first.xpath('following-sibling::li/@id'))  # ['item-b', 'item-c']
print(first.xpath('preceding-sibling::li/@id'))  # []

print([node.tag for node in first.xpath('descendant::*')])
# ['a', 'em', 'span']
print([node.tag for node in first.xpath('descendant-or-self::*')])
# ['li', 'a', 'em', 'span']
```

`//ul/child::*`、`//ul/child::li` 是对整份文档中的各个 `ul` 运行同样的子轴查找；`//li/parent::*`、`//li/parent::ul` 则从各个 `li` 向上一层查找。

查看某个容器及其祖先，可以运行：

```python
container = root.xpath('//div[@id="testid"]')[0]
print([node.tag for node in container.xpath('ancestor::*')])
# ['html', 'body']
print([node.tag for node in container.xpath('ancestor-or-self::*')])
# ['html', 'body', 'div']
print(container.xpath('ancestor::div'))  # []
print(container.xpath('ancestor-or-self::div'))  # [当前 div 元素]
```

`ancestor` 不含自己，`ancestor-or-self` 才包含自己，而且还要通过 `::` 后的节点测试。

### 看清 following 与 preceding 究竟选了谁

```python
for node in first.xpath('following::li'):
    print(etree.tostring(node, encoding="unicode", with_tail=False))

second = books.xpath('./li')[1]
for node in second.xpath('preceding::li'):
    print(etree.tostring(node, encoding="unicode", with_tail=False))
```

第一段会包含 `books` 的后两条和外面另一个列表的记录；若改成 `following-sibling::li`，就只剩 `books` 内的后两条。第二段只得到第一条。`etree.tostring` 展示实际选中的元素，避免只看到内存地址。

## 按位置或多个路径取结果

```python
print(books.xpath('./li[position()<3]/@id'))
# ['item-a', 'item-b']
print(books.xpath('./li[position()<6 and position()>3]/@id'))
# []，样例只有三项，条件要求第四、第五项
print(books.xpath('./li[last()]/@id'))  # ['item-c']
print(books.xpath('./li[last()-2]/@id')) # ['item-a']
print(books.xpath('./li[position() mod 2 = 0]/@id')) # ['item-b']
```

多条路径可以取并集，但结果会合成一个节点列表，不会按原表达式分组：

```python
print(root.xpath('//ul//a/text() | //li/@class'))
print(root.xpath('//li[@data="24"]/text() | //li[@code="55"]/text()'))
```

第二条即使选对了 `li`，`/text()` 也只返回其直接文本。本例的标题在 `a` 里，直接文本主要是分隔空格。要得到标题，应先筛选 `li` 再在内部读取 `a`，像前面的循环那样逐条提取。
