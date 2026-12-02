---
title: Java：精确计算金额并生成随机值
image: ./images/numbers-and-random-cover.webp
published: 2026-12-02
description: 用 BigDecimal 计算金额和舍入，用 BigInteger 处理大整数，区分随机范围、复现实验与安全随机数。
tags: [Java, Java SE]
category: Java
slug: java/numbers-and-random
series: Java 语言基础
seriesOrder: 14
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%B8%B8%E7%94%A8%E7%B1%BB/
---

三件单价 19.90 元的商品，应得到 59.70 元。折扣分摊又可能出现无限小数。与其等用户发现账目最后一位对不上，不如先选择能表达十进制规则的类型，再明确每个需要舍入的位置。随机数也一样：先定义范围和用途，再选择生成器。

本文以 JDK 24 为基线；示例采用 Java 17 的 `RandomGenerator` 接口，最低支持 **Java 17**。数值类型本身更早已提供。

## 先运行金额计算

保存为 `MoneyAndRandom.java`：

```java
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Random;
import java.util.random.RandomGenerator;

public class MoneyAndRandom {
    public static void main(String[] args) {
        BigDecimal total = new BigDecimal("19.90").multiply(BigDecimal.valueOf(3));
        BigDecimal third = BigDecimal.ONE.divide(BigDecimal.valueOf(3), 2, RoundingMode.HALF_UP);
        BigDecimal left = new BigDecimal("2.0");
        BigDecimal right = new BigDecimal("2.00");
        BigInteger large = new BigInteger("123456789123456789123456789");
        RandomGenerator random = new Random(7);
        RandomGenerator repeated = new Random(7);
        int die = random.nextInt(1, 7);
        System.out.println("total=" + total.toPlainString());
        System.out.println("third=" + third.toPlainString());
        System.out.println("equalValue=" + (left.compareTo(right) == 0));
        System.out.println("equalRepresentation=" + left.equals(right));
        System.out.println("large=" + large.multiply(BigInteger.TEN));
        System.out.println("floor=" + Math.floor(-1.5));
        System.out.println("ceil=" + Math.ceil(-1.5));
        System.out.println("round=" + Math.round(-1.5));
        System.out.println("diceInRange=" + (die >= 1 && die <= 6));
        System.out.println("repeatable=" + (die == repeated.nextInt(1, 7)));
    }
}
```

编译并运行：

```shell
javac -encoding UTF-8 MoneyAndRandom.java
java MoneyAndRandom
```

输出：

```text
total=59.70
third=0.33
equalValue=true
equalRepresentation=false
large=1234567891234567891234567890
floor=-2.0
ceil=-1.0
round=-1
diceInRange=true
repeatable=true
```

金额使用字符串构造十进制值，不先经过 `double`。`new BigDecimal(0.1)` 会把二进制浮点值的实际近似误差带进来；已有 `double` 需要转换时，`BigDecimal.valueOf` 通常更符合人对十进制表示的预期，但也不能修复此前已经发生的运算误差。

## 不可变计算要保存返回结果

`BigDecimal`、`BigInteger` 的加减乘除都通过方法返回新值，不能使用对象的 `+` 做数值相加，也不能调用 `add` 后丢弃返回值，再期待旧变量已改变。`subtract`、`multiply`、`divide`、`remainder` 分别处理减法、乘法、商和余数。

`BigInteger` 适合超出 `long` 的整数，比如很大的组合计数。它的整数除法仍然得到整数商，不能因为名称有“大”就期待保留小数。转回 `int` 或 `long` 时若必须完整，可用 `intValueExact`、`longValueExact` 让越界显式失败，避免静默截断。

`BigDecimal.compareTo` 比较数值，`2.0` 与 `2.00` 相等；`equals` 同时考虑表示的 scale，因此两者不相等。在哈希集合中，相等与哈希值遵循 `equals` 契约；若业务只关心金额数值，应先统一表示规则，不能混用比较方式。

## 舍入必须成为业务约定

`1 / 3` 无法用有限十进制精确表示，直接调用要求精确结果的 `divide` 可能抛出 `ArithmeticException`。示例明确指定两位小数和 `HALF_UP`。`setScale` 调整小数位数，`MathContext` 的 precision 则约束有效数字数量，两者不是同一个参数。

| 模式 | 舍入方向 |
| --- | --- |
| `DOWN` / `UP` | 向零 / 远离零 |
| `FLOOR` / `CEILING` | 向负无穷 / 向正无穷 |
| `HALF_UP` | 最近值，正中间时远离零 |
| `HALF_DOWN` | 最近值，正中间时向零 |
| `HALF_EVEN` | 最近值，正中间时使保留位为偶数 |
| `UNNECESSARY` | 断言无需舍入，否则失败 |

“向上”不能笼统当成正方向；负数时 `UP` 与 `CEILING` 就不同。分摊金额还需决定余下的一分钱给哪一项，单次除法的舍入方式不能自动解决总额守恒问题。完整规则见 [JDK 24 BigDecimal 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/math/BigDecimal.html)。

## 普通数学工具也有边界

`Math.abs`、`min`、`max` 处理绝对值与边界，`pow`、`sqrt` 和 `PI` 适合常见近似数学计算。整数最小负值的绝对值可能无法由同一个整数类型表示，不能假定 `Math.abs(Integer.MIN_VALUE)` 一定为正。

`floor(-1.5)` 得到 −2，`ceil(-1.5)` 得到 −1。`Math.round(double)` 返回 `long`，正中间向正无穷方向选择，因此 `round(-1.5)` 是 −1，不能简单理解成对正负数完全对称的财务四舍五入。金额规则应使用明确的十进制舍入方式。

## 数值精确与业务正确仍有距离

小数计算精确，不代表可以忽略单位、比例和累计顺序。一张收据逐项舍入再相加，可能不同于先求未舍入总额再统一舍入；折扣到底应用到单价、行金额还是总金额，也会影响结果。应先写出计算顺序，再用类型实现它，并选择能暴露差异的测试数据。

随机抽样同样需要检查算法。把一个很大的随机整数直接取绝对值再求余，可能遇到最小负整数无法变正，也可能造成分布偏差；直接调用有边界的生成方法更合适。需要不重复抽签时，独立生成几次数字还不够，必须另行设计无放回抽样或洗牌流程。数值工具只负责它声明的局部行为，不会替程序建立这些业务约束。

## 随机范围与可复现性分别设计

`nextInt(1,7)` 包含 1、不包含 7，适合六面骰。`nextInt(bound)` 则从 0 开始，要求 `bound` 为正；`nextDouble()` 和 `Math.random()` 通常落在 `[0,1)`。`nextBoolean`、`nextBytes`、`nextLong` 可处理其他类型，`nextGaussian` 产生正态分布而非均匀范围内的值。

示例使用固定种子的 `Random`，相同种子与相同调用顺序得到相同序列，适合重现实验。增加一次随机调用就会推进状态，后续结果也可能全部变化；测试不应依赖某个默认生成算法永远不变。`RandomGenerator` 提供统一接口，算法和线程使用方式仍需按具体生成器选择，见 [JDK 24 随机生成器接口](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/util/random/RandomGenerator.html)。密码重置令牌等用途应使用 `SecureRandom`，不要给它手动设置一个可预测种子来追求复现。

`System.currentTimeMillis` 表示墙上时钟的毫秒时间，测量经过时间更适合取两次 `nanoTime` 的差。`System.gc()` 只是请求垃圾回收，不能用它保证立即释放资源；`System.exit` 则结束进程，不应成为普通工具方法处理输入错误的方式。
