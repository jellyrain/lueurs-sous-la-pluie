---
title: Nginx：为多个后端分配请求
image: ./images/load-balancing-cover.webp
published: 2026-12-07
description: 启动两个可区分的后端，验证 upstream 的轮询、权重与最少连接，再理解被动故障判断和请求重试的边界。
tags: [Nginx, 负载均衡, upstream]
category: Nginx
slug: nginx/load-balancing
series: Nginx 部署与查阅
seriesOrder: 6
showLicense: false
---

同一套应用运行了两个实例，入口应当把请求分配给它们，并在一个实例连接失败时尽量使用另一个实例。Nginx 的 `upstream` 用来定义这一组后端，但“分配请求”“发现故障”和“共享登录状态”仍是不同问题。

[按问题查阅本系列](../../../nginx/)

## 运行两个能区分身份的后端

安装 Node.js 后，将下面的最小后端保存为 `backend.mjs`。响应中的端口用来区分实例：

```javascript
import http from "node:http";

const port = Number(process.env.PORT ?? 9001);
http.createServer((req, res) => {
    res.setHeader("Content-Type", "application/json");
    res.end(JSON.stringify({ port, url: req.url }) + "\n");
}).listen(port, "127.0.0.1");
```

在两个终端分别运行：

```bash
PORT=9001 node backend.mjs
```

```bash
PORT=9002 node backend.mjs
```

两个响应的 `port` 分别是 9001、9002。先直连验证它们都正常，再进行负载均衡；否则看到 502 时很难判断故障来自应用还是入口。

## upstream 放在 http 中

将下面整个文件放入实验主配置的 `sites/*.conf` include，替换之前的站点。这个 include 位于 `http` 中，所以 `upstream` 与 `server` 在同一层：

```nginx
upstream api_pool {
    server 127.0.0.1:9001 max_fails=2 fail_timeout=10s;
    server 127.0.0.1:9002 max_fails=2 fail_timeout=10s;
    keepalive 16;
}

server {
    listen 127.0.0.1:8080;
    server_name localhost;

    location /api/ {
        proxy_pass http://api_pool/;
        proxy_http_version 1.1;
        proxy_set_header Connection "";
        proxy_set_header Host $host;
        proxy_connect_timeout 1s;
        proxy_read_timeout 5s;
        proxy_next_upstream error timeout http_502 http_503 http_504;
        proxy_next_upstream_tries 2;
        proxy_next_upstream_timeout 3s;
    }
}
```

检查并重载后，在 Bash 中连续请求：

```bash
for i in {1..6}; do
  curl -s http://127.0.0.1:8080/api/books
done
```

在本实验的单 worker、无其他流量条件下，应观察到两个端口交替出现。生产环境受多个 worker、并发请求、连接复用和失败重试影响，不宜通过很少几次请求推断精确比例。

`keepalive 16` 保留每个 worker 的空闲上游连接，减少重复建连；它不是整个后端连接数的硬上限。相关参数见 [upstream 模块](https://nginx.org/en/docs/http/ngx_http_upstream_module.html#keepalive)。

## 按场景选择调度方式

| 方式 | 写法 | 适用考虑 |
| --- | --- | --- |
| 加权轮询 | `server ... weight=3;` | 容量不同的实例承担不同份额 |
| 最少连接 | upstream 中加 `least_conn;` | 请求持续时间差异较大 |
| 客户端地址哈希 | upstream 中加 `ip_hash;` | 希望同一来源尽量落到同一实例 |

例如把第一台权重设为 3，第二台保持默认 1：

```nginx
upstream api_pool {
    server 127.0.0.1:9001 weight=3;
    server 127.0.0.1:9002;
}
```

替换整个原 upstream，不要在同一配置中定义两个同名组。稳定、足量的请求中，分配会倾向于 3:1；这不是每一瞬间的并发连接比例。算法与例子见 [官方 HTTP 负载均衡指南](https://nginx.org/en/docs/http/load_balancing.html)。

`ip_hash` 也不等于应用会话复制。共享出口后的多个用户可能具有同一地址，后端增减和故障还会改变落点。可靠的登录状态通常应放在共享存储，或使用应用自身支持的无状态会话方案。

## max_fails 与 fail_timeout 做被动故障判断

前面的 `max_fails=2 fail_timeout=10s` 表示：在判断时间窗口中达到指定失败次数后，暂时把该后端视为不可用，之后再允许尝试。哪些情况算失败，与 `proxy_next_upstream` 的规则有关。

这是从真实请求中发现问题的被动检查，不会自动定时请求 `/health`。本系列使用开源版常规配置，主动健康检查等功能应按所用发行版或产品的实际能力另行确认。只有一个后端时，相关失败参数还有特殊行为，不能据此获得真正冗余。

实验时可停止 9002 的后端，再重复发送 GET 请求，观察剩余实例是否接手，同时检查错误日志。恢复 9002 后等待故障窗口过去，再验证它重新收到流量。

## 重试要考虑业务副作用

本例将连接错误、超时和指定 5xx 纳入重试条件，并限制最多尝试两个后端。`proxy_next_upstream_timeout` 约束能够继续转交下一后端的时间窗口，不应误当成整个客户端请求的绝对截止时间。

只有还没向客户端发出响应时，才可能切换到下一后端；已经发送一部分流式数据后不能把响应无缝接到另一台机器。对写入、支付、发消息等操作，后端可能已经处理成功，只是响应丢失。不要为追求“看不到错误”随意启用非幂等请求重试，应由业务设计幂等键与重复处理规则。

## 同时记录尝试过的上游

在日志格式中加入 `$upstream_addr`、`$upstream_status`、`$upstream_response_time`，可以看见一次请求是否尝试了多个后端。这些字段可能包含多个值，不要按单个数字解析。完整日志格式与 502、504 排查见[日志篇](../troubleshooting/)。
