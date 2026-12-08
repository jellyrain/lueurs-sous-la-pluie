---
title: Nginx：把请求转发给后端服务
image: ./images/reverse-proxy-cover.webp
published: 2026-12-07
description: 用可运行的 Node.js 后端验证 proxy_pass 路径、Host 和转发头，区分各类超时，并确定客户端地址的信任边界。
tags: [Nginx, 反向代理, HTTP]
category: Nginx
slug: nginx/reverse-proxy
series: Nginx 部署与查阅
seriesOrder: 5
showLicense: false
---

前端访问 `/api/books`，后端监听本机 9001。反向代理让浏览器只访问 Nginx，由 Nginx 再连接后端。最容易出错的并不是连接本身，而是后端最终收到的路径、域名和客户端地址。

[按问题查阅本系列](../../../nginx/)

## 启动一个会报告请求内容的后端

安装 Node.js 后，将以下内容保存为 `backend.mjs`：

```javascript
import http from "node:http";

const port = Number(process.env.PORT ?? 9001);
http.createServer((req, res) => {
    res.setHeader("Content-Type", "application/json; charset=utf-8");
    res.end(JSON.stringify({
        port,
        method: req.method,
        url: req.url,
        host: req.headers.host,
        realIp: req.headers["x-real-ip"],
        forwardedFor: req.headers["x-forwarded-for"],
        forwardedProto: req.headers["x-forwarded-proto"]
    }) + "\n");
}).listen(port, "127.0.0.1");
```

```bash
node backend.mjs
```

保持终端运行，在另一个终端请求 `curl http://127.0.0.1:9001/books`，确认后端本身可用。生产应用应通过服务管理器维护进程；本例只用来观察代理行为。

## 配置一个完整的代理站点

把下面配置放进实验目录 `conf/sites/demo.conf`，使用[第一篇](../getting-started/)的主配置启动或重载：

```nginx
server {
    listen 127.0.0.1:8080;
    server_name localhost;

    location /api/ {
        proxy_pass http://127.0.0.1:9001/;
        proxy_http_version 1.1;
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $remote_addr;
        proxy_set_header X-Forwarded-Proto $scheme;
        proxy_set_header Connection "";
        proxy_connect_timeout 3s;
        proxy_send_timeout 30s;
        proxy_read_timeout 30s;
    }

    location / {
        return 404;
    }
}
```

```bash
curl http://127.0.0.1:8080/api/books?limit=2
```

关键字段应类似：

```json
{"port":9001,"method":"GET","url":"/books?limit=2","host":"127.0.0.1","realIp":"127.0.0.1","forwardedFor":"127.0.0.1","forwardedProto":"http"}
```

这里显式指定 HTTP/1.1，便于在不同版本之间保持示例行为。不要根据旧教程直接认定所有版本的默认上游 HTTP 版本都相同。

## proxy_pass 最后的斜杠改变什么

以下只讨论普通前缀 location、固定上游地址、没有额外 rewrite 的情况：

| location | proxy_pass | 请求 `/api/books?limit=2` 的上游路径 |
| --- | --- | --- |
| `/api/` | `http://127.0.0.1:9001` | `/api/books?limit=2` |
| `/api/` | `http://127.0.0.1:9001/` | `/books?limit=2` |
| `/api/` | `http://127.0.0.1:9001/v1/` | `/v1/books?limit=2` |

不带 URI 部分时通常保留请求路径；带 URI 部分时，用它替换匹配到的 location 前缀。可以依次修改配置、检查、重载，再看后端返回的 `url`，不要凭直觉猜。

正则 location、命名 location、变量形式的 proxy_pass 以及改写后的 URI 有额外规则，不能直接套用这张表，见 [proxy_pass 官方说明](https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_pass)。

## Host 与客户端地址需要分别处理

| 字段 | 本例的选择 | 用途 |
| --- | --- | --- |
| `Host` | `$host` | 告诉后端外部访问的主机名 |
| `X-Real-IP` | `$remote_addr` | 传递 Nginx 认定的客户端地址 |
| `X-Forwarded-For` | `$remote_addr` | 在单层可信入口覆盖客户端伪造的链 |
| `X-Forwarded-Proto` | `$scheme` | 告诉后端外部连接使用 HTTP 还是 HTTPS |

`$host` 通常不包含端口；如果应用确实需要原始 Host 及端口，可考虑 `$http_host`，同时约束允许的站点域名。后端若依赖外部 URL，协议、主机名和端口都要与部署设计一致。

很多示例使用 `$proxy_add_x_forwarded_for`，它会把当前地址附加到请求已有的转发链。只有明确了可信代理链，后端才能从链中正确提取用户地址。不要直接把客户端提交的最左侧值当作真实身份。

Nginx 前面还有 CDN 或负载均衡器时，应仅对可信代理网段启用 [realip 模块](https://nginx.org/en/docs/http/ngx_http_realip_module.html)，并限制后端只能从受信任入口访问。把 `set_real_ip_from` 设置为任意地址会破坏这层信任。

## 三种超时不是同一个计时器

| 指令 | 约束什么 |
| --- | --- |
| `proxy_connect_timeout` | 建立到上游的连接 |
| `proxy_send_timeout` | 向上游两次连续写操作之间的等待 |
| `proxy_read_timeout` | 从上游两次连续读操作之间的等待 |

read timeout 不是整个响应必须在指定秒数内结束。一个不断发送数据的流式响应可能持续很久，相关配置见[WebSocket 与流式响应](../realtime/)。

客户端上传体积超过 `client_max_body_size` 可能得到 413，它不属于代理读取超时。上传失败先检查状态码和日志，再决定是否调整体积或时间限制。

## HTTPS 上游还要验证证书

浏览器到 Nginx 使用 HTTPS，不代表 Nginx 到后端也被加密。若上游为 HTTPS，可以在相应 location 中明确设置：

```nginx
proxy_pass https://backend.example.com;
proxy_ssl_server_name on;
proxy_ssl_name backend.example.com;
proxy_ssl_verify on;
proxy_ssl_trusted_certificate /etc/ssl/certs/ca-certificates.crt;
```

CA 文件位置随发行版变化。按真实主机名验证证书，不要用关闭校验来长期解决名字不匹配。后端连接失败时，先直连检查，再用[日志排查流程](../troubleshooting/)定位代理环节。
