---
title: Hive：保留明细并计算排名与累计值
image: ./images/windows-cover.webp
published: 2026-12-01
description: 结合 PARTITION BY、ORDER BY 与窗口 frame 计算排名、累计值和相邻行。
tags: [Hive, Hadoop]
category: Hive
slug: hive/windows
series: Hive 函数与窗口分析
seriesOrder: 4
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Hadoop/Hive/DQL/%E5%87%BD%E6%95%B0/%E5%BC%80%E7%AA%97%E5%87%BD%E6%95%B0/
---

需要在每条订单旁显示地区累计金额时，GROUP BY 会把明细压成一行。窗口函数让明细保留下来，再为每行定义参与计算的数据范围。排序键相同的行尤其需要分清 ROWS 与 RANGE。

## OVER 保留每条明细

本篇按 Hive 3.1.2。准备四行数据，其中 seq=2 有两行，专门用来观察并列值：

```sql
CREATE TEMPORARY TABLE window_orders (id INT, region STRING, seq INT, amount INT) STORED AS ORC;
INSERT INTO window_orders VALUES
  (1,'east',1,10), (2,'east',2,20), (3,'east',2,30), (4,'east',4,5);

SELECT id, amount,
       sum(amount) OVER (PARTITION BY region) AS region_total
FROM window_orders ORDER BY id;
```

仍然返回四行，每行的 region_total 都是 65。PARTITION BY 划分窗口中的逻辑分组，与表分区目录无关。

## ROWS 根据排序后的行位置取范围

![ROWS 窗口沿当前行的前后位置移动](./images/windows-b085bf0572.png)

```sql
SELECT id, amount,
       sum(amount) OVER (
         PARTITION BY region ORDER BY seq,id
         ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
       ) AS running_total,
       sum(amount) OVER (
         PARTITION BY region ORDER BY seq,id
         ROWS BETWEEN 1 PRECEDING AND 1 FOLLOWING
       ) AS neighbor_total
FROM window_orders ORDER BY id;
```

running_total 依次为 `10、30、60、65`，neighbor_total 为 `30、60、55、35`。PRECEDING/FOLLOWING 表示相对于当前行的位置；UNBOUNDED 表示延伸到分组边界。为逐行累计提供稳定的次级排序键 id，避免同 seq 行的顺序不确定。

## RANGE 根据排序键的值取范围

![RANGE 窗口以排序值划定范围](./images/windows-05835aee35.png)

```sql
SELECT id, seq,
       sum(amount) OVER (
         ORDER BY seq RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW
       ) AS range_total
FROM window_orders ORDER BY id;
```

结果依次为 `10、60、60、65`。两条 seq=2 是 peers，CURRENT ROW 的值边界包含它们，不能解释成只含当前物理行。

在支持的排序类型上，`RANGE BETWEEN 1 PRECEDING AND 1 FOLLOWING` 根据排序值前后 1 的范围取行，与“上下各一行”不同。带有数值偏移的 RANGE 还受排序表达式数量和类型限制。

**有 ORDER BY 而省略 frame 时**，默认通常是 `RANGE BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW`；没有 ORDER BY 时的默认覆盖范围又不同。因此累计报表应显式写出想要的 frame。

## 排名与相邻值

```sql
SELECT id,
       row_number() OVER (ORDER BY seq,id) AS row_no,
       rank() OVER (ORDER BY seq) AS rank_no,
       dense_rank() OVER (ORDER BY seq) AS dense_no,
       lag(amount,1,0) OVER (ORDER BY seq,id) AS previous_amount,
       lead(amount,1,0) OVER (ORDER BY seq,id) AS next_amount
FROM window_orders ORDER BY id;
```

| id | row_no | rank_no | dense_no | previous_amount | next_amount |
| --- | --- | --- | --- | --- | --- |
| 1 | 1 | 1 | 1 | 0 | 20 |
| 2 | 2 | 2 | 2 | 10 | 30 |
| 3 | 3 | 2 | 2 | 20 | 5 |
| 4 | 4 | 4 | 3 | 30 | 0 |

LAG/LEAD 的默认值 0 仅在目标行不存在时使用，目标行金额本身是 NULL 时仍返回 NULL。NTILE 分成指定数量的桶；CUME_DIST 与 PERCENT_RANK 的分母和并列规则不同，不应混成普通序号百分比。

FIRST_VALUE/LAST_VALUE 还受 frame 影响。要取得整个分组的最后一个金额，可明确使用 `ROWS BETWEEN UNBOUNDED PRECEDING AND UNBOUNDED FOLLOWING`，不能认为 LAST_VALUE 默认总返回全组末行。

窗口内的 ORDER BY 也不保证最终结果展示顺序，外层需要时仍写 ORDER BY。语义见 [Hive Windowing and Analytics](https://hive.apache.org/docs/latest/language/languagemanual-windowingandanalytics/)。
