---
title: Java：保存并恢复对象状态
image: ./images/serialization-cover.webp
published: 2026-12-02
description: 保存并恢复对象状态，理解 transient、序列版本号与反序列化过滤，再与显式字段二进制格式比较。
tags: [Java, 标准库]
category: Java
slug: java/serialization
series: Java 标准库与并发
seriesOrder: 8
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E6%96%87%E4%BB%B6%E4%B8%8EIO/
---

游戏存档或本地缓存需要把内存状态保存下来，再在下一次运行时恢复。可以明确写入字段，也可以使用 Java 对象序列化；选择之前，要先决定谁读取数据、类结构如何演进，以及输入是否可信。

本文以 JDK 24 为基线，完整示例最低 JDK 9，因为使用 `ObjectInputFilter`。示例只读取本进程刚刚生成的数据，不连接网络，也不读取外部上传文件。

## 对象字节不等于独立程序

`ObjectOutputStream` 写入对象图及类型描述，`ObjectInputStream` 根据本地可用的类恢复对象。序列化结果不包含一份可以自动执行的类实现；接收端仍需要相应类，并且结构与序列版本兼容。

参与默认序列化的普通类实现 `Serializable`。它是标记接口，不要求实现方法。对象引用到的其他对象也必须满足相应序列化规则；未处理的不可序列化引用会引发 `NotSerializableException`。`static` 字段属于类状态，不随实例保存；`transient` 字段默认跳过。

## 完整例子：恢复存档并比较显式字段格式

保存为 `Serialization.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/serialization/Serialization.java)。为了让例子可重复运行，两个格式都保存在内存字节数组中；把外层字节流换成文件流即可存盘。

```java
import java.io.*;

public class Serialization {
	static final class Save implements Serializable {
		private static final long serialVersionUID = 1L;
		static String game = "rain";
		String name;
		int level;
		transient String token;
		Save(String name, int level, String token) {
			this.name = name; this.level = level; this.token = token;
		}
	}
	public static void main(String[] args) throws Exception {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
			out.writeObject(new Save("Lin", 3, "temporary"));
		}
		try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
			in.setObjectInputFilter(ObjectInputFilter.Config.createFilter(
				"maxdepth=5;maxrefs=20;maxbytes=4096;Serialization$Save;!*"));
			Save restored = (Save) in.readObject();
			if (restored.level < 0) throw new InvalidObjectException("negative level");
			System.out.println(restored.name + ":" + restored.level + ":" + restored.token);
		}
		ByteArrayOutputStream raw = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(raw)) {
			out.writeUTF("Lin"); out.writeInt(3); out.writeBoolean(true);
		}
		try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw.toByteArray()))) {
			System.out.println(in.readUTF() + ":" + in.readInt() + ":" + in.readBoolean());
		}
	}
}
```

运行：

```shell
javac -encoding UTF-8 Serialization.java
java Serialization
```

输出：

```text
Lin:3:null
Lin:3:true
```

第一行来自对象恢复，姓名和等级保留下来，临时令牌因 `transient` 没有写入，恢复后是默认值 `null`。这不是令牌加密机制：敏感数据是否写入，必须根据真实字段与自定义序列化逻辑检查。

第二行来自 `DataOutputStream` / `DataInputStream`。写入顺序是字符串、整数、布尔值，读出必须使用完全相同的顺序和类型。数据流还能处理 `char`、`long`、`double` 等基本类型，`writeUTF` 使用的是 Java 的 modified UTF-8 格式，也有长度限制，不能当作任意 UTF-8 文本协议。

## 序列版本号能解决什么

显式声明 `private static final long serialVersionUID = 1L`，可以避免类结构变化后自动计算的版本号意外改变；它并不把所有结构变化都变成兼容变化。新增某些字段时，旧数据读取后该字段通常取默认值；改变字段类型、类层次或序列化方式仍可能不兼容。

`InvalidClassException` 常见于版本或类结构不兼容，`ClassNotFoundException` 则表示恢复时无法找到需要的类。应根据兼容规则制定格式版本与升级过程，不能每次报错都盲目把 UID 改回去。

普通可序列化类的构造器并不像 `new` 那样执行，恢复过程会调用第一个不可序列化父类的可访问无参构造器；因此不能仅依赖当前类构造器校验恢复后的状态。记录类的序列化机制另有规则。本例在读取后再次检查等级，真实设计还需要在合适的恢复钩子或显式格式解码阶段建立完整不变量。

## 过滤器是约束，不是信任来源

示例在第一次读取前设置过滤器，只允许存档类，并约束深度、引用数量和读取字节量。末尾 `!*` 拒绝其他类型；实际过滤器必须覆盖真实对象图，还要检查数组大小等资源边界。字符串等类型的过滤行为有专门规则，不能以为“过滤器会逐字段验证业务内容”。

官方明确指出，反序列化不可信输入具有内在风险，应尽量避免。过滤器能缩小允许范围，但不能替代认证、格式设计和业务校验；有关限制见 [ObjectInputFilter 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/io/ObjectInputFilter.html)。

面向跨语言通信、长期文件或外部输入时，通常选择有明确模式与版本的格式，例如受约束的 JSON、数据库记录或约定字段的二进制协议。若用数据流自行设计，最好先写魔数和格式版本，限制长度，再按版本解码。

## 常见错误与可观察结果

对同一个对象流连续写同一个对象，流可能保存回引用，而不是每次重新拍摄字段快照；必要时需要理解 `reset` 或创建新流的含义。向文件追加多个独立 `ObjectOutputStream` 也会重复写流头，不能简单当成一条连续对象记录流读取。

把 `.dat` 改为 `.txt` 不会让数据变成文本；以错误顺序读 `DataInputStream`，也不一定立即抛出可读的错误，可能先得到无意义的数字。先固定写入格式与预期结果，再决定是否需要通用对象序列化，能让持久化行为更容易测试。
