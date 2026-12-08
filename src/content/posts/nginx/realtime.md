---
title: Nginx：处理 WebSocket 与流式响应
image: ./images/realtime-cover.webp
published: 2026-12-07
description: 分别配置 WebSocket 协议升级与 SSE 流式输出，验证 101、逐条事件、缓冲和读超时，避免把两种通信机制混为一谈。
tags: [Nginx, WebSocket, SSE]
category: Nginx
slug: nginx/realtime
series: Nginx 部署与查阅
seriesOrder: 8
showLicense: false
---

聊天连接刚建立就断开，或服务器每秒发送一条消息、页面却等很久才一起显示，可能是代理没有处理协议升级、开启了响应缓冲，或长时间没有上游数据。先分清连接是哪一种，再调整对应配置。

[按问题查阅本系列](../../../nginx/)

## WebSocket 和 SSE 的入口不同

| 方式 | 连接特点 | 代理重点 |
| --- | --- | --- |
| WebSocket | HTTP 握手后升级，支持双向消息 | 转发 Upgrade 与 Connection，收到 101 |
| SSE | 持续输出 `text/event-stream` 的 HTTP 响应 | 及时刷出数据、关闭不需要的响应缓冲 |

SSE 不需要返回 101，也不需要发送 `Connection: upgrade`。普通流式下载同样不是 WebSocket。

## WebSocket：显式传递升级头

以下整个配置文件通过实验主配置在 `http` 中 include。`map` 放在 `server` 外：

```nginx
map $http_upgrade $connection_upgrade {
    default upgrade;
    '' close;
}

server {
    listen 127.0.0.1:8080;
    server_name localhost;

    location /ws {
        proxy_pass http://127.0.0.1:9003;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection $connection_upgrade;
        proxy_set_header Host $host;
        proxy_read_timeout 75s;
    }
}
```

9003 需要运行一个支持 `/ws` 的 WebSocket 服务。为了直接验证握手，可以把下面的最小服务保存为 `ws-handshake.mjs`，然后运行 `node ws-handshake.mjs`：

```javascript
import http from "node:http";
import { createHash } from "node:crypto";

const server = http.createServer((req, res) => res.writeHead(404).end());
server.on("upgrade", (req, socket) => {
    if (req.url !== "/ws" || !req.headers["sec-websocket-key"]) {
        socket.destroy();
        return;
    }
    const accept = createHash("sha1")
        .update(req.headers["sec-websocket-key"] + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11")
        .digest("base64");
    socket.on("error", () => {});
    socket.write(
        "HTTP/1.1 101 Switching Protocols\r\n" +
        "Upgrade: websocket\r\nConnection: Upgrade\r\n" +
        "Sec-WebSocket-Accept: " + accept + "\r\n\r\n"
    );
    socket.on("data", () => socket.end(Buffer.from([0x88, 0x00])));
    socket.setTimeout(10000, () => socket.destroy());
});
server.listen(9003, "127.0.0.1");
```

这个服务只用于握手检查，收到客户端后续数据就发送关闭帧，不实现聊天消息处理。真实应用应使用成熟的 WebSocket 服务端实现。

升级头属于逐跳头，不会按普通请求头自动一直转发到后端，需要明确配置；上游也必须同意升级并返回 101。原理与配置见 [WebSocket proxying](https://nginx.org/en/docs/http/websocket.html)。

使用 Node.js 22 或更新版本的内置客户端验证握手：

```bash
node --input-type=module -e '
const ws = new WebSocket("ws://127.0.0.1:8080/ws");
ws.addEventListener("open", () => {
  console.log("WebSocket connected");
  ws.close();
});
ws.addEventListener("error", () => process.exit(1));
'
```

终端应显示 `WebSocket connected`。实际应用还要测试双向消息、断线重连和会话鉴权，不能只用握手成功代替应用验收。

## SSE：让事件逐条到达

下面是可以独立运行的最小 SSE 后端，保存为 `sse.mjs`。它也使用 9003，先在前一个服务的终端按 Ctrl+C 停止，再运行本节示例：

```javascript
import http from "node:http";

http.createServer((req, res) => {
    if (req.url !== "/events") {
        res.writeHead(404).end();
        return;
    }
    res.writeHead(200, {
        "Content-Type": "text/event-stream",
        "Cache-Control": "no-cache"
    });
    res.flushHeaders();
    let count = 0;
    const timer = setInterval(() => {
        res.write(`data: ${++count}\n\n`);
        if (count === 3) {
            clearInterval(timer);
            res.end();
        }
    }, 1000);
    res.on("close", () => clearInterval(timer));
}).listen(9003, "127.0.0.1");
```

在前面的同一个 `server` 中加入：

```nginx
location = /events {
    proxy_pass http://127.0.0.1:9003;
    proxy_http_version 1.1;
    proxy_set_header Connection "";
    proxy_buffering off;
    proxy_cache off;
    gzip off;
    proxy_read_timeout 30s;
}
```

```bash
node sse.mjs
```

另一个终端检查：

```bash
curl -N http://127.0.0.1:8080/events
```

约每秒出现一组，而不是等响应结束后一起出现：

```text
data: 1

data: 2

data: 3
```

`-N` 关闭 curl 自己的输出缓冲。代理、后端框架、压缩层和客户端都有可能缓冲数据，所以只修改其中一层并不保证端到端及时可见。

## proxy_buffering 与请求缓冲方向相反

`proxy_buffering off` 影响后端到客户端的响应流。`proxy_request_buffering off` 影响客户端上传到后端的请求体，适用于确有流式上传要求的接口，不能用来修复 SSE 响应延迟。

后端也可使用 `X-Accel-Buffering: no` 控制响应缓冲，但是否允许该头起作用要与代理策略一致。缓冲行为见 [proxy_buffering](https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_buffering)。

## 空闲超时需要心跳配合

`proxy_read_timeout 75s` 表示两次上游读取之间允许等待的时间，不是 WebSocket 最多只能连接 75 秒。客户端一直向后端发送消息，也不能自动证明上游到 Nginx 的方向有数据。

WebSocket 服务可发送 ping，SSE 可发送以 `:` 开头的注释心跳。心跳间隔要短于链路中最小的空闲超时，同时考虑 CDN、负载均衡器和浏览器的限制。无限增大超时无法解决失联连接的回收问题。

排查时按“直连后端 → 经 Nginx → 经公网入口”逐层验证，记录 101 或 200、首条消息时间和断开时间，就能缩小问题所在的层。
