---
title: Hive：清理字符串并提取结构化字段
image: ./images/strings-cover.webp
published: 2026-12-01
description: 查找函数签名，使用字符串、正则、URL 与 JSON 函数清理和提取字段。
tags: [Hive, Hadoop]
category: Hive
slug: hive/strings
series: Hive 函数与窗口分析
seriesOrder: 1
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DQL/%E5%87%BD%E6%95%B0/%E6%9F%A5%E8%AF%A2%E5%87%BD%E6%95%B0%E7%94%A8%E6%B3%95/
---

日志字段常混有空格、大小写、URL 或 JSON。先用函数帮助确认签名和返回类型，再把原始字符串变成可以分组统计的字段，比一次写很长的表达式更容易检查。

## 先查当前版本的签名

本篇按 Hive 3.1.2 说明，下面多数例子是常量查询，可以直接在 Beeline 执行：

```sql
SHOW FUNCTIONS;
DESCRIBE FUNCTION upper;
DESCRIBE FUNCTION EXTENDED regexp_extract;
```

函数说明中要同时看参数类型、返回类型和 NULL 行为。SQL 字符串使用半角引号；智能引号不是字符串分隔符。

## 清理与拼接

| 表达式 | 结果 | 说明 |
| --- | --- | --- |
| `length('abcdefg')` | 7 | 字符串长度，和字节数概念不同 |
| `reverse('abc')` | cba | 反转 |
| `concat('abc','def','gh')` | abcdefgh | 连接字符串 |
| `concat_ws(',','abc','def','gh')` | abc,def,gh | 指定分隔符 |
| `upper('Apple')` / `ucase('Apple')` | APPLE | 转大写 |
| `lower('Apple')` / `lcase('Apple')` | apple | 转小写 |
| `trim(' abc ')` | abc | 去两端普通空格 |
| `ltrim(' abc ')` | `abc ` | 去左侧空格 |
| `rtrim(' abc ')` | ` abc` | 去右侧空格 |
| `space(3)` | 三个空格 | 不是空字符串 |
| `repeat('abc',3)` | abcabcabc | 重复 |
| `ascii('abc')` | 97 | 第一个字符的相应值，别拿它当通用 Unicode 解码器 |

```sql
SELECT concat('a',cast(NULL AS string)) AS plain,
       concat_ws(',', 'a',cast(NULL AS string),'') AS separated;
```

plain 为 NULL，separated 为 `a,`。concat_ws 跳过 NULL，但保留空串；分隔符本身为 NULL 时也有自己的 NULL 语义。清洗时不能把这两个输入状态混在一起。

## 截取、补齐和拆分

| 表达式 | 结果 |
| --- | --- |
| `substr('abcde',3)` | cde |
| `substring('abcde',-1)` | e |
| `substr('abcde',3,2)` | cd |
| `substring('abcde',-2,2)` | de |
| `lpad('abc',5,'#')` | ##abc |
| `rpad('abc',5,'#')` | abc## |
| `split('ab,cd,ef',',')` | 三个元素的数组 |
| `find_in_set('cd','ab,cd,ef')` | 2 |

位置通常从 1 开始，负位置从末尾计算。pad 长度小于原串时会截短，不仅能“补足”。split 的第二参数是 Java 正则，不是永远按字面匹配的分隔符；例如点号需要正确转义。find_in_set 的列表是逗号分隔字符串，不添加 `{}`，找不到返回 0。

## 正则提取的是匹配组

```sql
SELECT regexp_replace('foobar','oo|ar','') AS replaced,
       regexp_extract('foothebar','foo(.*?)(bar)',0) AS whole,
       regexp_extract('foothebar','foo(.*?)(bar)',1) AS first_group,
       regexp_extract('foothebar','foo(.*?)(bar)',2) AS second_group;
```

结果依次是 `fb、foothebar、the、bar`。index=0 表示完整匹配，后续编号是捕获组，不是字符串里的第几个字符。Java 正则中的反斜杠还要经过 SQL 字符串转义；无匹配、NULL 和非法模式应分别检查。

## 从 URL 和 JSON 提取字段

```sql
SELECT parse_url('https://example.com/path/p.php?k1=v1&k2=v2#ref1','HOST') AS host,
       parse_url('https://example.com/path/p.php?k1=v1&k2=v2#ref1','QUERY','k1') AS value,
       get_json_object('{"name":"rain","age":25}','$.name') AS name;
```

结果为 `example.com、v1、rain`。parse_url 可选部分包括 HOST、PATH、QUERY、REF、PROTOCOL、AUTHORITY、FILE、USERINFO；第三参数用于 QUERY 的键提取。get_json_object 返回字符串形式的选中内容，无效 JSON 等情况可返回 NULL。

这类提取函数不替代完整的 URL/JSON 验证，也不能假定所有 JSONPath 写法都受支持。需要处理数组或对象时，先确认该版本的路径限制，再决定解析方式。

完整签名与行为见 [Hive UDF](https://hive.apache.org/docs/latest/language/languagemanual-udf/)，版本差异可查 [Hive 3.1.2 UDF 实现](https://github.com/apache/hive/tree/rel/release-3.1.2/ql/src/java/org/apache/hadoop/hive/ql/udf)。
