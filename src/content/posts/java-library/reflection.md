---
title: Java：检查类型并动态调用成员
image: ./images/reflection-cover.webp
published: 2026-12-02
description: 从 Class 查询构造器、字段和方法，创建对象并动态调用，正确处理目标异常、模块访问与反射元数据。
tags: [Java, 标准库]
category: Java
slug: java/reflection
series: Java 标准库与并发
seriesOrder: 15
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%8F%8D%E5%B0%84/
---

配置文件里只写了类型名，程序需要检查它的构造器、创建实例，再按约定调用一个方法。反射把类型信息变成运行时对象，但它仍受访问控制与模块边界约束，不能保证任意私有成员都能读写。

本文以 JDK 24 为基线，完整示例最低 JDK 9，因为使用 `trySetAccessible`。代码只反射本文自己声明的类，不读取 JDK 内部字段，也不需要添加 `--add-opens`。

## 从 Class 对象开始

已知类型可以写 `Lamp.class`，已有对象可以调用 `object.getClass()`，只有名称时用 `Class.forName` 或指定类加载器的 `loadClass`。同一运行时类对应同一个 `Class` 对象，但类名相同且定义加载器不同的类型不能因此视为同一个类。

基本类型、`void`、数组、接口、枚举、注解类型也能取得类型令牌，例如 `int.class`、`void.class`、`String[].class`。基本类型令牌不是对应包装类，`int.class != Integer.class`。

| 查询 | 返回范围 |
| --- | --- |
| `getFields` / `getMethods` | 可见公共成员，包括相应继承成员 |
| `getDeclaredFields` / `getDeclaredMethods` | 当前类声明的成员，含非公共成员，不自动搜父类 |
| `getConstructors` | 当前类的公共构造器 |
| `getDeclaredConstructors` | 当前类声明的全部构造器 |

拿到元数据不代表当前调用者已经有权限使用它，`Declared` 也不是“忽略访问控制”的开关。

## 完整例子：构造对象、改字段并调用方法

保存为 `Reflection.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/reflection/Reflection.java)。

```java
import java.lang.reflect.*;
import java.util.Arrays;

public class Reflection {
	public static class Lamp {
		private String color;
		public Lamp(String color) { this.color = color; }
		public String label(String prefix) { return prefix + color; }
		public void fail() { throw new IllegalStateException("bulb broken"); }
	}
	public static void main(String[] args) throws Exception {
		Class<?> type = Class.forName("Reflection$Lamp");
		System.out.println("same=" + (type == Lamp.class));
		System.out.println("parent=" + type.getSuperclass().getSimpleName());
		System.out.println("modifiers=" + Modifier.toString(type.getModifiers()));
		System.out.println("fields=" + Arrays.toString(Arrays.stream(type.getDeclaredFields()).map(Field::getName).sorted().toArray()));
		Constructor<?> constructor = type.getConstructor(String.class);
		Object lamp = constructor.newInstance("blue");
		Field color = type.getDeclaredField("color");
		if (!color.trySetAccessible()) throw new IllegalAccessException("color inaccessible");
		color.set(lamp, "gold");
		Method label = type.getMethod("label", String.class);
		System.out.println(label.invoke(lamp, "lamp:"));
		try { type.getMethod("fail").invoke(lamp); }
		catch (InvocationTargetException ex) { System.out.println("cause=" + ex.getCause().getMessage()); }
		System.out.println("primitive=" + int.class.isPrimitive());
	}
}
```

运行：

```shell
javac -encoding UTF-8 Reflection.java
java Reflection
```

输出：

```text
same=true
parent=Object
modifiers=public static
fields=[color]
lamp:gold
cause=bulb broken
primitive=true
```

构造器按形参类型 `String.class` 查找，然后调用 `newInstance("blue")`。创建对象应使用 `Constructor.newInstance`，不要继续使用已弃用的 `Class.newInstance()`；后者依赖无参构造，还不便于区分构造器异常。

字段对象 `Field` 用 `get`、`set` 读取或赋值；实例字段需要传目标对象，静态字段相应操作可传 `null`。本例先尝试为自己的私有字段启用访问，再把颜色改为 `gold`。这种操作绕过类的正常修改接口，业务代码通常更适合调用明确的方法。

## 方法查找不做编译器式的猜测

`getMethod("label", String.class)` 按方法名和形参类型精确查找，返回类型不参与重载选择。声明参数是 `int` 时应传 `int.class`，不能用 `Integer.class` 代替查找；查找到之后的调用转换规则与查找规则也要区分。

`Method.invoke(target, args...)` 返回 `Object`，基本类型结果会装箱，`void` 方法返回 `null`。静态方法的目标可传 `null`。参数个数或类型不符会导致 `IllegalArgumentException`，成员不存在则是 `NoSuchMethodException` 或 `NoSuchFieldException`。

被调用方法自己抛出的异常，通常包装在 `InvocationTargetException` 中，示例用 `getCause` 得到 `bulb broken`。这与反射访问失败不同：前者说明方法已经执行并在内部失败，后者说明调用条件尚未满足。

## 模块封装仍然有效

`trySetAccessible()` 尝试抑制语言访问检查，不能启用时返回 `false`；`setAccessible(true)` 在模块访问条件不满足时可能抛出 `InaccessibleObjectException`。本例的嵌套类处于我们控制的同一顶层类中，成功不代表其他模块中的私有成员也能成功。

公共成员所在包是否导出、深反射目标包是否开放，都会影响访问。需要时应由模块拥有者显式设计 `exports` 或 `opens`；`--add-opens` 适合受控兼容场景，不能作为依赖 JDK 内部布局的通用修复方案。精确条件见 [AccessibleObject 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/lang/reflect/AccessibleObject.html)。

`final` 字段，尤其静态 final、记录类与其他不可修改的 final 字段，也有进一步限制。不要靠反射改常量实现配置，更不要把修改成功与其他代码一定观察到新值画等号。

## 元数据适合做什么

`getPackageName`、`getName`、`getModifiers`、`getSuperclass`、`getInterfaces` 可以检查基本类型信息；`Modifier.toString` 把位标志转为可读修饰符。泛型父类与接口信息可通过 `getGenericSuperclass`、`getGenericInterfaces` 查询，类型变量并不总能直接强转为 `Class`。

构造器和方法还能查询参数类型、异常类型，成员上的运行时注解可用注解 API 读取；注解必须采用 `RUNTIME` 保留策略才能供运行时反射读取。反射返回的成员数组通常不保证源码声明顺序，所以生成稳定报告时应排序，示例就对字段名排序后输出。

反射适合框架边界、插件装配与诊断工具。若调用目标在编译期已知，普通构造器、接口或工厂方法能获得更直接的类型检查；按字符串访问成员会让重构与错误发现延后到运行期，因此应集中封装并尽早校验配置。

若对象是非静态成员内部类，反射构造器还可能包含外部实例参数；不能只看源码括号里写出的参数推断运行时签名。数组参数与可变参数方法也要留意 `invoke` 自身的可变参数包装，必要时显式把数组作为一个 `Object` 传入。先打印实际参数类型，再调用，比反复尝试不同参数更容易定位问题。
