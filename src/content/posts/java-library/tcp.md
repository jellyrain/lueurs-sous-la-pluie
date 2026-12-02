---
title: Java：建立连接并交换完整消息
image: ./images/tcp-cover.webp
published: 2026-12-02
description: 运行完整的本机 TCP 客户端与服务端，以 UTF-8 和换行定义消息边界，并处理超时、半关闭与资源释放。
tags: [Java, 标准库]
category: Java
slug: java/tcp
series: Java 标准库与并发
seriesOrder: 12
showLicense: false
sourceLink: https://jellyrain.github.io/learn/Java/%E5%9F%BA%E7%A1%80/%E7%BD%91%E7%BB%9C%E7%BC%96%E7%A8%8B/
---

客户端发送“雨”，服务端回复“ack:雨”，看起来只需一读一写。真正容易卡住的地方是：TCP 只提供字节流，接收端怎么知道一条消息已经结束？如果双方都等对方先发，程序又该怎样退出？

本文以 JDK 24 为基线，完整示例最低 JDK 8，不依赖第三方库。一个进程内启动服务端任务和客户端，只绑定本机回环地址，由系统分配临时端口，运行后自动关闭两端。

## 地址、端口与连接各负责什么

`InetAddress` 表示 IP 地址，常见实例包括 IPv4 与 IPv6。`getByName("example.com")` 可解析域名，解析可能耗时或失败；`getByAddress(byte[])` 根据原始地址字节建立地址对象，IPv4 地址高于 127 的字节在 Java 的有符号 `byte` 中需要转换。

`getHostAddress()` 返回地址文本，`getHostName()` 可能触发名字查询，`getLocalHost()` 依赖本机主机名配置，并不总是外网可达地址。教学程序用 `getLoopbackAddress()`，避免依赖公网 DNS 或把监听端口暴露到其他主机。

服务端 `ServerSocket` 绑定地址与端口并 `accept`，每次成功接受连接会得到一个新的 `Socket`。客户端 `Socket.connect` 连接目标地址与端口。监听 Socket 负责接受连接，通信 Socket 负责该连接上的输入输出，不能混用。

![应用程序通过Socket与系统网络实现交换数据的过程](./images/tcp-model.png)

图左侧观察发送端从应用写入 Socket 的方向，右侧观察接收端从 Socket 读出的方向。图简化了系统实现；Java 程序主要管理套接字、流和消息协议，无需手动把字节搬到网卡。

## 完整例子：用换行分隔请求和响应

保存为 `Tcp.java`，或下载[完整源码](/lueurs-sous-la-pluie/examples/java/library/tcp/Tcp.java)。两端约定 UTF-8 文本，每条消息由一个 LF 结束，内容本身不包含换行。

```java
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;

public class Tcp {
	static String exchange(Socket socket, String message) throws IOException {
		socket.setSoTimeout(3000);
		BufferedWriter out = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
		BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
		out.write(message); out.write('\n'); out.flush();
		String response = in.readLine();
		if (response == null) throw new EOFException("missing response");
		return response;
	}
	public static void main(String[] args) throws Exception {
		InetAddress loopback = InetAddress.getLoopbackAddress();
		ExecutorService worker = Executors.newSingleThreadExecutor();
		try (ServerSocket server = new ServerSocket(0, 1, loopback)) {
			server.setSoTimeout(3000);
			Future<?> served = worker.submit(() -> {
				try (Socket peer = server.accept()) {
					peer.setSoTimeout(3000);
					BufferedReader in = new BufferedReader(new InputStreamReader(peer.getInputStream(), StandardCharsets.UTF_8));
					BufferedWriter out = new BufferedWriter(new OutputStreamWriter(peer.getOutputStream(), StandardCharsets.UTF_8));
					String request = in.readLine();
					if (request == null) throw new EOFException("missing request");
					out.write("ack:" + request + "\n"); out.flush();
				} catch (IOException ex) { throw new UncheckedIOException(ex); }
			});
			try (Socket client = new Socket()) {
				client.connect(new InetSocketAddress(loopback, server.getLocalPort()), 3000);
				System.out.println(exchange(client, "雨"));
				client.shutdownOutput();
			}
			served.get(5, TimeUnit.SECONDS);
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
javac -encoding UTF-8 Tcp.java
java Tcp
```

输出：

```text
ack:雨
closed
```

服务端先完成绑定，再提交接收任务；客户端连接后写入请求与换行，并立即 `flush`。服务端 `readLine` 读到换行后才返回，随后写回响应并刷新。客户端拿到完整响应后关闭连接，主流程还会检查服务端 Future，防止后台异常被遗漏。

监听端口传 0 表示由系统分配可用端口，实际端口通过 `getLocalPort()` 取得，因此连续运行不会依赖一个固定端口恰好空闲。示例中服务端的监听、读取与客户端连接都设了超时，执行器也在 `finally` 中停止。

## TCP 不保留应用写入边界

一次 `write` 不对应对端的一次 `read`，连续写两段也可能被一次读到，或者一段内容拆成多次读到。不能把 `InputStream.available()` 当成“完整请求已到达”的信号，更不能根据本次读到了几字节猜消息边界。

常见边界方式是固定长度、长度前缀、分隔符，或者用连接的 EOF 表示结束。本文选换行，是为了让过程容易观察；生产协议还需要限制每条消息长度，`BufferedReader.readLine()` 本身不会替你设置业务长度上限。

如果使用长度前缀，先限定长度范围再分配缓冲区，并循环读够指定数量。对端提前关闭则应报告不完整消息，不能把收到的半截内容当成功。TCP 负责有序可靠字节传输，但连接成功不代表业务请求已经被处理，写入成功也不是业务确认。

## 半关闭与资源关闭不同

`shutdownOutput()` 表示本端不再发送，已排队的内容之后以 TCP 正常结束输出的方式通知对端；仍然可以继续读取对端响应。`shutdownInput()` 则让后续本端读取返回 EOF。它们都不等于完整释放 Socket，最终仍应 `close()`。

本例采用换行作为消息终点，半关闭只是完成发送后的演示步骤，不是使 `readLine` 返回的必要条件。如果协议以 EOF 结束请求，客户端可以写完后 `shutdownOutput`，再读取响应；不要先关闭整个 Socket，否则响应通道也一起关闭。

关闭 Socket 会关闭相关输入输出流。直接关闭包装在 Socket 上的 Reader 或 Writer 也可能关闭连接，所以要明确谁拥有连接生命周期，避免服务端还想写回复时输入包装已把连接关掉。

## 常见故障从哪一层检查

连接被拒绝，先检查监听地址和实际端口；读超时，检查双方是否都在等读、是否写了协议终点、缓冲输出是否刷新。`setSoTimeout` 约束阻塞读取，不等于给整个业务操作设置统一截止时间；建立连接的超时由 `connect` 的参数控制。

`getInetAddress`、`getPort` 观察远端，`getLocalAddress`、`getLocalPort` 观察本端。跨机器部署时再把回环地址换成明确的接口地址，同时配置网络访问范围；本例只能在本机访问，目的是验证协议与生命周期。

需要同时服务多个客户端时，把接受连接与处理连接分开，并限制并发量、请求大小和空闲时间。相关行为见 [Socket 文档](https://docs.oracle.com/en/java/javase/24/docs/api/java.base/java/net/Socket.html)。
