---
title: Java：用数组整理一周的记录
image: ./images/arrays-cover.webp
published: 2026-12-02
description: 用一周降雨记录练习定长数组、索引、遍历和复制，正确使用 Arrays 的排序搜索与二维数组的每行长度。
tags: [Java, Java SE]
category: Java
slug: java/arrays
series: Java 语言基础
seriesOrder: 4
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E6%95%B0%E7%BB%84/
---

记录一周的降雨量，需要保存七个同类型数值，并计算合计、排序和查找。七个独立变量会让每次计算都重复写名字；数组用一个变量表示一组元素，再通过索引访问其中一个。

本文以 JDK 24 为基线，示例最低支持 Java 8。数组本身是对象，即使元素类型是 `int`，`int[]` 也是引用类型。

## 长度在创建时确定

已有七个值时写 `int[] rain = {0, 5, 8, 0, 2, 9, 3};`。如果只是先准备七个位置，写 `new int[7]`，再逐项赋值。两种创建方式不要混写成 `new int[7]{...}`。

`{...}` 简写只能与声明合在一起；先声明再赋值需要 `rain = new int[]{...};`。数组的 `length` 是属性，不是 `length()` 方法。长度不会因为元素变多而增长，要得到更多位置就创建新数组，或者以后使用可增长集合。

数组的索引从 0 到 `length - 1`。空数组长度是 0，没有“第 0 个元素”；访问负索引或 `length` 都会触发 `ArrayIndexOutOfBoundsException`。`null` 表示没有数组对象，对它访问元素或长度会触发 `NullPointerException`。

## 在保留原始顺序的同时排序

保存为 `WeeklyRain.java`：

```java
import java.util.Arrays;

public class WeeklyRain {
    public static void main(String[] args) {
        int[] rain = {0, 5, 8, 0, 2, 9, 3};
        int total = 0;
        for (int amount : rain) {
            total += amount;
        }
        int[] sorted = Arrays.copyOf(rain, rain.length);
        Arrays.sort(sorted);
        int missing = Arrays.binarySearch(sorted, 6);
        int[][] groups = {{1, 2}, {3}};
        int[] rebuilt = new int[rain.length];
        System.arraycopy(rain, 0, rebuilt, 0, rain.length);
        System.out.println("total=" + total);
        System.out.println("original=" + Arrays.toString(rain));
        System.out.println("sorted=" + Arrays.toString(sorted));
        System.out.println("fiveAt=" + Arrays.binarySearch(sorted, 5));
        System.out.println("missingInsertion=" + (-missing - 1));
        System.out.println("same=" + Arrays.equals(rain, rebuilt));
        System.out.println("matrix=" + Arrays.deepToString(groups));
        System.out.println("extended=" + Arrays.toString(Arrays.copyOf(rain, 9)));
    }
}
```

编译并运行：

```shell
javac -encoding UTF-8 WeeklyRain.java
java WeeklyRain
```

输出：

```text
total=27
original=[0, 5, 8, 0, 2, 9, 3]
sorted=[0, 0, 2, 3, 5, 8, 9]
fiveAt=4
missingInsertion=5
same=true
matrix=[[1, 2], [3]]
extended=[0, 5, 8, 0, 2, 9, 3, 0, 0]
```

`Arrays.sort` 直接修改传入的数组，因此先用 `copyOf` 创建副本，再排序。原始数组仍保留星期顺序。`binarySearch` 要求按相同规则排好序，没找到时返回 `-(插入点) - 1`；将负结果换算为插入点，不能直接当数组下标。出现重复值时，二分搜索不承诺返回第一个相等元素。

## 遍历时分清“元素值”与“位置”

增强 `for (int amount : rain)` 按顺序读取每个元素，很适合求和。如果把 `amount = 0`，只会改变这一轮的局部变量，不会修改原数组。要按位置更新就使用普通循环：

```java
for (int i = 0; i < rain.length; i++) {
    rain[i] = Math.max(0, rain[i]);
}
```

循环条件使用 `<`，不能写成 `<=`。需要相邻元素时还要留意 `i + 1` 是否越界。把索引和业务编号区分开：用户所说的“第 1 天”对应索引 0，可在界面边界转换，而不要把整个数组浪费一个位置来掩盖差异。

新建整数数组的元素默认是 0，浮点数组是 0.0，布尔数组是 `false`，`char` 数组是 `\u0000`，引用数组是 `null`。`\u0000` 不是普通空格，只是通常不可见。创建 `new String[3]` 也不会自动创建三个空字符串。

## 复制的是引用还是元素

`int[] other = rain` 只复制引用，两个变量指向同一个数组，任一变量修改元素都会被另一边看到。`Arrays.copyOf`、`copyOfRange`、`clone` 可以创建新数组；对于基本类型，元素值独立。对于对象数组，复制的仍是对象引用，修改对象本身的状态仍可能影响两边，这叫浅复制。

`copyOfRange(a, from, to)` 和排序的范围版本通常使用左闭右开的区间 `[from, to)`。`Arrays.fill` 可以填入整段默认值；`System.arraycopy` 适合把一段元素复制进已有数组，也允许同一数组内范围重叠，但要保证源和目标范围有效。数组容量变化时还要自己记录哪些位置有业务数据，不能把扩展出的 0 一律理解为真实记录。

数组的 `==` 比较是否是同一个对象。基本类型一维数组按值比较用 `Arrays.equals`，打印用 `Arrays.toString`；直接 `println(rain)` 不会显示元素列表。嵌套数组则相应使用 `deepEquals`、`deepToString`。

## 算法要说明空数组与对象别名

求和可以从零开始，因此空数组的和自然得到零；求最大值若直接读取第一个元素，则必须先拒绝空数组，或者使用显式的“无结果”表达。不要为了让代码继续运行就返回一个可能也是合法业务值的特殊数字。每个数组算法都应说明它允许空数组、空引用和空元素中的哪些情况。

对象数组还有运行时类型检查。例如一个实际的字符串数组向上看成 `Object[]` 后，仍不能存入整数对象；编译可能允许该赋值，实际存储时却会失败。二维数组的行也可以被多个位置共享：若两行都引用同一个 `int[]`，改第一行的某个元素，第二行看到的值也会变化。需要独立行时必须逐行创建或复制，不能只复制外层引用。

## 二维数组其实是数组的数组

`int[][] groups = {{1, 2}, {3}}` 有两行，但每行长度不同。外层 `groups.length` 是 2，`groups[0].length` 是 2，第二行长度是 1。遍历时先取一行，再根据这一行的长度循环，不能假定所有行都等长。

`new int[2][]` 只创建外层数组，两行起初均为 `null`，需要分别分配；`new int[2][3]` 则同时创建两个长度为 3 的行。Java 规范保证索引访问、类型和边界行为，并不要求程序依赖某种底层连续内存布局。选择数组时，应看重固定长度与索引访问模型，而不是把具体虚拟机的内存细节当接口承诺。

排序、填充、复制和搜索的前提可以查 [JDK 24 Arrays 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/Arrays.html)。
