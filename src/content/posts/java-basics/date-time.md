---
title: Java：安排带时区的日期和时间
image: ./images/date-time-cover.webp
published: 2026-12-02
description: 区分日期、当地时间、时区和时间点，用 java.time 计算截止日期、解析输入并转换旧 Date 接口。
tags: [Java, Java SE]
category: Java
slug: java/date-time
series: Java 语言基础
seriesOrder: 15
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%B8%B8%E7%94%A8%E7%B1%BB/
---

“12 月 2 日上午 9 点开会”还不足以让另一座城市的人知道何时上线；“三天后归还”也不一定意味着恰好 72 小时。日期时间代码先要决定保存的是日历日期、当地钟表时间还是全球时间线上唯一的一刻，再选择对应类型。

本文以 JDK 24 为基线，主线使用 **Java 8 起提供的 `java.time`**，完整示例最低支持 Java 8。

## 先选择足够表达问题的类型

| 问题 | 常用类型 |
| --- | --- |
| 生日、还书日 | `LocalDate`，没有时间和时区 |
| 每天上午几点 | `LocalTime`，没有日期和时区 |
| 某地日历上的日期与钟表时间 | `LocalDateTime`，仍没有时区 |
| 全球时间线上的一刻 | `Instant` |
| 包含地区时区的会议安排 | `ZonedDateTime` |
| 已确定 UTC 偏移的时间 | `OffsetDateTime` |

`LocalDateTime` 不会自动记住服务器所在时区。将它转换为时间点时必须补充规则；`ZoneId.of("Asia/Shanghai")` 是地区规则，`ZoneOffset.ofHours(8)` 是固定偏移，两者含义不同，长期安排通常需要前者。

## 安排一次会议和一个截止日期

保存为 `MeetingTimes.java`：

```java
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Locale;

public class MeetingTimes {
    public static void main(String[] args) {
        DateTimeFormatter dateFormat = DateTimeFormatter.ofPattern("uuuu-MM-dd", Locale.ROOT)
                .withResolverStyle(ResolverStyle.STRICT);
        LocalDate borrowed = LocalDate.parse("2026-12-02", dateFormat);
        LocalDate due = borrowed.plusDays(3);
        ZoneId shanghai = ZoneId.of("Asia/Shanghai");
        ZonedDateTime meeting = LocalDateTime.of(2026, 12, 2, 9, 0).atZone(shanghai);
        DateTimeFormatter display = DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm", Locale.ROOT);
        Instant instant = meeting.toInstant();
        Clock clock = Clock.fixed(instant, shanghai);
        System.out.println("due=" + due);
        System.out.println("days=" + ChronoUnit.DAYS.between(borrowed, due));
        System.out.println("utc=" + instant);
        System.out.println("shanghai=" + display.format(meeting));
        System.out.println("tokyo=" + display.format(meeting.withZoneSameInstant(ZoneId.of("Asia/Tokyo"))));
        System.out.println("hours=" + Duration.between(instant, instant.plusSeconds(7200)).toHours());
        System.out.println("legacyRoundTrip=" + Date.from(instant).toInstant().equals(instant));
        System.out.println("today=" + LocalDate.now(clock));
    }
}
```

运行命令：

```shell
javac -encoding UTF-8 MeetingTimes.java
java MeetingTimes
```

输出：

```text
due=2026-12-05
days=3
utc=2026-12-02T01:00:00Z
shanghai=2026-12-02 09:00
tokyo=2026-12-02 10:00
hours=2
legacyRoundTrip=true
today=2026-12-02
```

上海上午 9 点和东京上午 10 点表示同一个时间点。`withZoneSameInstant` 改变显示的地区，同时保持那一刻不变；不要通过直接改小时字段来模拟时区转换。

## 运算产生新对象，不修改旧日期

`plusDays(3)` 返回三天后的新日期，`minusMonths`、`withDayOfMonth` 等也遵循这种不可变模式。调用后必须接住结果。`getYear`、`getMonthValue`、`getDayOfWeek`、`getDayOfYear` 读取各个日历字段，`isBefore`、`isAfter` 比较先后；`with(TemporalAdjuster)` 可表达本月最后一天等日历调整。

日期并非固定天数的整数拼装。月末加一个月可能调整到目标月最后一个有效日期，直接指定无效日则可能抛出 `DateTimeException`。处理“每月 31 日”一类规则时，应先决定不存在该日期时要顺延、截到月末还是拒绝，而不只是选择一个 API。

`Period` 表示按年、月、日计算的日历量，`Duration` 表示按秒和纳秒计算的时间长度；`ChronoUnit.DAYS.between` 可得到日期间天数。跨夏令时变更时，某地的“明天同一时间”与“24 小时之后”可能不同，不能把一天永远当作 86,400 秒。

## 时区规则可能让当地时间不唯一

某些地区切换夏令时时，当地的一段时间不存在，另一段时间又会出现两次。`LocalDateTime.atZone(zone)` 有规定的默认解决方式：缺口中通常向后调整，重叠时通常选择较早偏移。预约、计费或审计若要求严格匹配，应使用 `zone.getRules().getValidOffsets(local)` 检查得到零个、一个还是两个有效偏移，再按业务规则决定。

地区规则会随政治决定和 JDK 的时区数据更新变化。面向未来的当地事件，可以同时保留当地时间与 `ZoneId`；记录已经发生的事件，则通常保存 `Instant`，需要展示时再选择时区。不能只保存一个看似格式完整却没有时区的字符串。

## 明确格式和解析严格度

ISO 标准格式最适合机器边界，例如 `LocalDate.parse("2026-12-02")`、`Instant.parse("...Z")`。用户界面可用 `DateTimeFormatter.ofPattern`。示例使用 `uuuu-MM-dd` 配合 `ResolverStyle.STRICT`，让非法日期立即失败；不能把 `yyyy` 的年代表达、`YYYY` 的周所属年与普通公历年混为一谈。

模式中 `MM` 是月份，`mm` 是分钟，`HH` 是 24 小时，`hh` 是 12 小时。月份文字、星期和本地化格式还依赖 `Locale`。格式器不应请求输入类型根本不含的字段，比如对 `LocalDate` 强行输出小时。`DateTimeFormatter` 不可变，可安全共享。

## 区间端点也属于时间契约

检索某一天的事件时，常用该地区当天起点到下一天起点的左闭右开区间，而不是拼一个 `23:59:59.999` 作为结束。后者会绑定某种精度，可能漏掉更精细的时间点。起点也应按地区规则计算，不要假定每一天都由固定的秒数构成。

日期字段和事件时间点应分别比较：生日可以只比较月日，日志顺序通常按 `Instant`，当地日程则要结合时区。先写出“比较的到底是什么”，再选 `isBefore`、`equals` 或时间线比较，能避免看似相同的日期字符串掩盖不同时间点。

## 与旧 API 交接，并让“现在”可测试

`java.util.Date` 实际表示时间点，可通过 `Date.from(instant)` 和 `date.toInstant()` 转换；它没有自行保存一个地区时区。`getTime()` 返回从 Unix epoch 起的毫秒，精度转换可能丢掉纳秒。

旧 `Calendar` 是可变的字段容器，月份常量使用从零开始的编号；`SimpleDateFormat` 也是可变的，通常不能在多线程中无保护共享，解析默认还可能宽松。维护旧接口时应明确 locale、时区和宽松规则，新逻辑优先使用 `java.time`。

直接调用 `now()` 会读取系统时钟，使测试跟着当天变化。示例注入 `Clock.fixed`，让“今天”固定可验；生产中可改用 `Clock.system(zone)`，业务方法继续接收 `Clock`。类型边界与不可变约定见 [JDK 24 java.time 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/time/package-summary.html)。
