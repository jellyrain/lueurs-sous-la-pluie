---
title: Java：收发数据报并处理超时
image: ./images/udp-cover.webp
published: 2026-12-02
description: 运行完整的本机 UDP 请求与回复，处理数据报长度、截断和超时，并区分单播、多播与应用层可靠性。
tags: [Java, 标准库]
category: Java
slug: java/udp
series: Java 标准库与并发
seriesOrder: 13
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E7%BD%91%E7%BB%9C%E7%BC%96%E7%A8%8B/
---

传一个传感器读数或一条短状态消息，有时希望每条消息保持独立，不建立 TCP 流式连接。UDP 以数据报发送，但接收方不能假定每一包都会到达、顺序不变或只出现一次；超时和消息大小必须由应用自己考虑。

本文以 JDK 24 为基线，完整示例最低 JDK 8。程序在本机回环地址建立收发两端，交换一包后再演示接收超时，随后自动释放端口与线程。

## 一次接收得到一个数据报

`DatagramSocket` 是发送和接收数据报的端点，`DatagramPacket` 携带缓冲区、有效长度及地址端口信息。一次 `receive` 取出一个数据报；若缓冲区太小，数据报会被截断，剩余部分不会在下一次 `receive` 中补齐。

UDP 保留数据报边界，但不能保证交付、去重与排序。它也有系统发送和接收缓冲区，不能因为协议无连接就认为完全没有缓冲。大数据报可能遇到 IP 分片与路径 MTU 问题，不能把“约 64 KiB 的协议上限”直接当作可靠的业务消息大小。

## 完整例子：请求、回复与超时

保存为 `Udp.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/udp/Udp.java)。请求是 UTF-8 的“雨”，响应是带 `ack:` 前缀的同一条消息。每包最多使用 256 字节缓冲区。

```java
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class Udp {
	public static void main(String[] args) throws Exception {
		InetAddress loopback = InetAddress.getLoopbackAddress();
		ExecutorService worker = Executors.newSingleThreadExecutor();
		try (DatagramSocket server = new DatagramSocket(0, loopback);
			DatagramSocket client = new DatagramSocket(0, loopback)) {
			server.setSoTimeout(3000); client.setSoTimeout(3000);
			Future<?> served = worker.submit(() -> {
				try {
					DatagramPacket incoming = new DatagramPacket(new byte[256], 256);
					server.receive(incoming);
					String request = new String(incoming.getData(), incoming.getOffset(), incoming.getLength(), StandardCharsets.UTF_8);
					byte[] response = ("ack:" + request).getBytes(StandardCharsets.UTF_8);
					server.send(new DatagramPacket(response, response.length, incoming.getAddress(), incoming.getPort()));
				} catch (IOException ex) { throw new UncheckedIOException(ex); }
			});
			client.connect(loopback, server.getLocalPort());
			byte[] request = "雨".getBytes(StandardCharsets.UTF_8);
			client.send(new DatagramPacket(request, request.length));
			DatagramPacket reply = new DatagramPacket(new byte[256], 256);
			client.receive(reply);
			System.out.println(new String(reply.getData(), reply.getOffset(), reply.getLength(), StandardCharsets.UTF_8));
			served.get(5, TimeUnit.SECONDS);
			client.setSoTimeout(100);
			try { reply.setLength(reply.getData().length); client.receive(reply); }
			catch (SocketTimeoutException ex) { System.out.println("timeout"); }
		} finally {
			worker.shutdownNow();
			if (!worker.awaitTermination(5, TimeUnit.SECONDS)) throw new IllegalStateException("worker alive");
		}
		System.out.println("closed");
	}
}
```

运行：

```shell
javac -encoding UTF-8 Udp.java
java Udp
```

正常本机运行的输出：

```text
ack:雨
timeout
closed
```

服务端与客户端都绑定回环地址的临时端口。服务端根据收到包中的地址和端口回复，而不是猜测客户端端口。客户端调用 `connect` 选定默认对端，让发送包可以省略目标地址，也限制接收对端；UDP 的这个调用不会进行 TCP 式握手，更不会把 UDP 变为可靠连接。

第一次回复结束后，客户端再次等待，但服务端不再发送，于是得到 `SocketTimeoutException`。这展示了一条正常的失败路径；网络丢包时，第一次接收也可能超时，程序不应把示例中的成功结果理解为协议保证。

## 有效长度会随着接收改变

解码数据时必须使用 `getOffset()` 与 `getLength()` 指定有效范围。把整个缓冲数组都转成字符串，会把尾部未使用空间或上一次残留数据也解释进去。

同一个接收包被复用时，`length` 已经被上次接收改成实际长度。下一次接收前应用 `setLength(buffer.length)` 恢复容量，否则一个更长的新包可能按旧长度被截断。示例在第二次接收之前显式完成这一步。

`send` 返回意味着提交了发送操作，不能证明对端已收到或处理；未出现异常也不等于消息必达。`receive` 默认可一直等待，所以需要按业务期限设置 `setSoTimeout`。关闭 Socket 会解除相应阻塞并释放资源，但失败路径也要保证执行清理。

## 需要可靠结果时加上应用约定

状态上报可以允许丢弃旧数据，交易扣款通常不能只靠一包 UDP。若使用重试，应为消息加 ID，对重复请求去重，并限制重试次数及退避间隔；否则网络变差时反复发送会进一步增加负担。

带顺序的数据可以附带递增序号与时间戳，按需求丢弃过期包。UDP 本身没有内建的连接级拥塞控制，应用仍应控制速率，并遵守所选上层协议的拥塞策略。是否“更快”取决于负载和协议设计，不能只看少了握手。

互联网环境还要考虑地址转换、防火墙以及伪造来源等问题；回环成功只证明这份两端程序在本机完成了交互。精确的发送、截断与超时行为见 [DatagramSocket 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/net/DatagramSocket.html)。

## 多播是另一种投递范围

多播把数据发给加入某个组的接收者；IPv4 多播地址范围是 `224.0.0.0` 至 `239.255.255.255`，其中不同地址段有不同用途，不能随便选一个当生产分组。它不同于发往所有主机的广播，也不同于为每个接收者单独发送一份单播。

Java 可使用 `MulticastSocket`，先选择支持多播的 `NetworkInterface`，再用 `joinGroup(SocketAddress, NetworkInterface)` 加入指定组，结束后用匹配的 `leaveGroup` 离开。不要继续依赖仅接收 `InetAddress` 的旧重载来隐式决定接口。

组播回送可通过 `StandardSocketOptions.IP_MULTICAST_LOOP` 配置，`true` 表示启用本机回送；旧 `setLoopbackMode(boolean disable)` 的布尔参数方向恰好相反，而且已弃用。多播能否跨接口或路由传播取决于环境，本文的单播例子不要求局域网支持多播。接口和资源处理方式见 [MulticastSocket 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/net/MulticastSocket.html)。
