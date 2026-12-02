---
title: Java：观察类的加载与初始化
image: ./images/class-loading-cover.webp
published: 2026-12-02
description: 用可观察日志区分类加载与初始化，理解编译期常量、当前内建类加载器、委派模型和常见加载错误。
tags: [Java, 标准库]
category: Java
slug: java/class-loading
series: Java 标准库与并发
seriesOrder: 14
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E5%8F%8D%E5%B0%84/
---

给类加一条静态初始化日志后，读常量没有输出，访问静态字段却有输出；拿到 `Class` 对象，有时也不会运行初始化代码。要理解这些现象，需要区分“加载了类型”和“初始化了类型”。

本文以 JDK 24 为基线，完整示例最低 JDK 9，其中平台类加载器查询接口从 JDK 9 提供。示例只观察自己的嵌套类，不依赖 JDK 内部实现类名或旧的运行时目录布局。

## 加载、连接、初始化各做什么

![类从加载经验证准备解析到初始化的阶段示意](./images/class-lifecycle.png)

图中把连接展开成验证、准备和解析。应把它读成阶段关系，不能推断所有符号都必须在某一固定时刻一次性解析完；JVM 可以采用延迟解析等策略，但初始化之前必须完成必要的加载与连接。

加载让 JVM 获得类型的二进制表示，并建立相应运行时类型。验证检查格式与字节码约束；准备分配静态字段所需存储并设置相应默认状态；解析把符号引用关联到运行时实体。初始化则执行类初始化逻辑，包括静态字段初始化表达式和静态初始化块，按语言规则的顺序发生。

类的生命周期还包括使用和卸载。普通代码不能要求某个已使用类立刻卸载，也不能把释放某一个实例等同于卸载其类。

## 完整例子：观察什么会触发初始化

保存为 `Loading.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/class-loading/Loading.java)。

```java
public class Loading {
	static class Parent {
		static final int CONSTANT = 7;
		static int count = initialize();
		static int initialize() { System.out.println("parent:init"); return 10; }
	}
	static class Child extends Parent {
		static { System.out.println("child:init"); }
	}
	public static void main(String[] args) throws Exception {
		Class<?> literal = Child.class;
		System.out.println("constant=" + Child.CONSTANT);
		Child[] array = new Child[2];
		System.out.println("array=" + array.length);
		Class<?> loaded = Class.forName("Loading$Child", false, Loading.class.getClassLoader());
		System.out.println("same=" + (literal == loaded));
		System.out.println("inherited=" + Child.count);
		Class.forName("Loading$Child");
		System.out.println("bootstrap=" + (String.class.getClassLoader() == null));
		System.out.println("application=" + (Loading.class.getClassLoader() == ClassLoader.getSystemClassLoader()));
		System.out.println("platform=" + (ClassLoader.getPlatformClassLoader() != null));
	}
}
```

运行：

```shell
javac -encoding UTF-8 Loading.java
java Loading
```

输出：

```text
constant=7
array=2
same=true
parent:init
inherited=10
child:init
bootstrap=true
application=true
platform=true
```

`Child.class` 取得类型令牌，创建 `Child[]` 只建立数组，都不触发 `Child` 初始化。`CONSTANT` 是基本类型的编译期常量，因此读取它也不会触发声明类初始化。

`Class.forName(name, false, loader)` 明确不要求初始化；它与类字面量得到同一个运行时类型，所以 `same=true`。之后读取 `Child.count`，字段实际声明在 `Parent`，只触发父类初始化；最后单参数 `Class.forName` 要求初始化 `Child`，于是出现 `child:init`。

## 不要把 static final 全当成编译期常量

`static final int A = 7` 是常量变量，但 `static final Integer B = 7` 或 `static final int C = load()` 不满足同样的编译期常量条件。读取后两种字段仍可能触发声明类初始化。

一般来说，首次创建实例、调用声明在该类中的静态方法、读写非常量静态字段会触发初始化。初始化子类前要先处理父类；接口与默认方法相关规则还有专门规定。并不是任意反射查询都初始化类，获得元信息、创建实例、调用静态方法等动作应分别判断。规范见 [JLS 12.4.1](https://docs.oracle.com/javase/specs/jls/se24/html/jls-12.html#jls-12.4.1)。

初始化过程对同一运行时类有同步约束。若静态初始化失败，初次使用可能见到 `ExceptionInInitializerError`，后续使用可能因该类已处于错误状态而得到 `NoClassDefFoundError`，并不是每次自动重新尝试初始化。

## JDK 24 的内建加载器

当前运行时的内建层次包括引导加载器、平台加载器和系统（应用）加载器。引导加载器通常以 `null` 表示；这不是“类没有被加载”。平台加载器通过 `ClassLoader.getPlatformClassLoader()` 获取，系统加载器通过 `getSystemClassLoader()` 获取。

JDK 9 引入模块化运行时之后，不能再使用 `jre/rt.jar` 和扩展目录解释当前 JDK 的平台类来源；扩展类加载器也不再是 JDK 24 的内建名称。核心类分布在模块中，具体由哪个内建加载器定义，不应仅凭“它是标准库”猜测。

类加载器的父子通常是委派关系，不是 Java 继承关系。默认 `loadClass` 逻辑先检查已加载类型，再按委派方式寻找；常见自定义加载器重写 `findClass`，在合适位置调用 `defineClass`。特殊框架可以采用不同策略，所以“双亲委派”不是所有加载器必须完全一致执行的语言限制。

## 排查类找不到与类型不相容

`ClassNotFoundException` 常出现在显式按名称加载失败；`NoClassDefFoundError` 可能来自运行期依赖缺失，也可能来自前面初始化失败，应该检查完整原因链。除了类名，还要核对 classpath、module path、依赖版本及大小写。

运行时类型身份不仅由二进制类名决定，也与定义它的加载器有关。两个加载器各自定义同名类，可以产生互不兼容的类型，这解释了插件系统里“看起来同名却不能转换”的异常。内建加载器与委派模型见 [ClassLoader 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/lang/ClassLoader.html)。
