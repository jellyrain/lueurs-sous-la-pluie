---
title: Hive：创建数据库、管理表与外部表
image: ./images/tables-cover.webp
published: 2026-12-01
description: 创建与修改库表，比较管理表和外部表的数据生命周期及删除行为。
tags: [Hive, Hadoop]
category: Hive
slug: hive/tables
series: Hive 入门与数据管理
seriesOrder: 3
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DDL/%E5%BA%93/
---

同样是 DROP TABLE，有的表会连文件一起删除，有的只移除元数据。建表时先决定数据由谁管理，再选择表类型、存储路径和分隔符，才能让后续维护符合预期。

## 建库并查看元数据

以下按 Hive 3.1.2 的普通非事务表说明，在 Beeline 中执行。示例使用专用实验库，创建前确认同名对象未被其他工作使用。

```sql
CREATE DATABASE IF NOT EXISTS hive_lab COMMENT 'tutorial examples';
SHOW DATABASES LIKE 'hive*';
DESCRIBE DATABASE EXTENDED hive_lab;
USE hive_lab;
ALTER DATABASE hive_lab SET DBPROPERTIES ('purpose'='practice');
```

数据库默认位置与 warehouse 配置有关，也可以用 LOCATION 指定，不能假设所有库都硬编码在一个固定路径。default 数据库也不按普通库名推导为 `default.db`。

## 创建一张完整的文本表

```sql
CREATE TABLE ddl_students (
  id INT COMMENT 'student id',
  name STRING,
  score DECIMAL(6,2)
)
COMMENT 'text table example'
ROW FORMAT DELIMITED FIELDS TERMINATED BY '\t'
STORED AS TEXTFILE;

DESCRIBE FORMATTED ddl_students;
SHOW CREATE TABLE ddl_students;
```

列的顺序、SerDe 与文件内容必须匹配。建表不会自动把任何文件转换成正确的列布局。`CREATE TABLE ... LIKE ...` 复制兼容的表定义，CTAS 则执行查询创建并写入新表，两者用途不同。

## 管理表和外部表的删除边界

```sql
CREATE EXTERNAL TABLE ddl_external (
  id INT,
  name STRING
)
ROW FORMAT DELIMITED FIELDS TERMINATED BY '\t'
STORED AS TEXTFILE
LOCATION '/user/hadoop/hive-external/ddl_students';
```

| 操作 | 本篇普通管理表 | 本篇普通外部表 |
| --- | --- | --- |
| DROP TABLE | 删除元数据，并按配置删除或回收表数据 | 默认删除元数据，保留外部数据 |
| LOCATION | 指定表使用的位置 | 关联由外部流程管理的位置 |
| TRUNCATE TABLE | 受支持的管理表可清空数据 | 不能当作 3.1.2 外部表通用清空命令 |

Hive 4.0.0+ 的 `external.table.purge=true` 改变外部表删除行为，不能套到本篇 3.1.2 的语义中。管理表若使用 `auto.purge` 等设置也会改变回收行为，删除前检查实际表属性。

## 修改结构不等于重写文件

```sql
ALTER TABLE ddl_students RENAME TO ddl_students_v2;
ALTER TABLE ddl_students_v2 ADD COLUMNS (remark STRING);
ALTER TABLE ddl_students_v2 CHANGE COLUMN name student_name STRING;
DESCRIBE ddl_students_v2;
```

ADD、CHANGE 和受支持场景的 REPLACE COLUMNS 主要修改元数据。对于按位置解释的文本文件，重排列名、替换字段类型并不会自动重写原来的每一行，可能导致读错数据；需要实际转换时，用新表和 INSERT SELECT 明确转换。

普通非事务表在满足限制时可用 `ALTER TABLE ... SET TBLPROPERTIES ('EXTERNAL'='TRUE')` 等方式改变表类型属性，但这也不是移动文件的操作。事务表、严格管理模式和存储处理器还有额外限制。Hive 3.1.2 原生 `hive.strict.managed.tables` 默认 false，不能把某个发行版强制开启的设置当作所有安装的默认行为。

## 清理本例对象前确认数据归属

`DROP TABLE hive_lab.ddl_external` 默认保留本例外部数据；`DROP TABLE hive_lab.ddl_students_v2` 会影响管理数据。删除库时，RESTRICT 拒绝删除非空库，CASCADE 会连同其中的对象一起删除，并遵守各对象的数据生命周期规则。

```sql
DROP DATABASE hive_lab RESTRICT;
```

只要库中还有对象，这条命令应失败，帮助避免误删；不要为让它通过就直接改成 CASCADE。

具体语法与版本限制见 [Hive DDL](https://hive.apache.org/docs/latest/language/languagemanual-ddl/)和 [HiveConf 3.1.2](https://github.com/apache/hive/blob/rel/release-3.1.2/common/src/java/org/apache/hadoop/hive/conf/HiveConf.java)。
