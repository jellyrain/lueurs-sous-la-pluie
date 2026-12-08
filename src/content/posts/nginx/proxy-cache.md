---
title: Nginx：缓存后端响应
image: ./images/proxy-cache-cover.webp
published: 2026-12-07
description: 用时间接口验证 MISS 与 HIT，配置缓存目录、缓存键和有效期，再通过请求与响应条件排除用户私有数据。
tags: [Nginx, proxy_cache, HTTP 缓存]
category: Nginx
slug: nginx/proxy-cache
series: Nginx 部署与查阅
seriesOrder: 10
showLicense: false
---

一个公开商品列表每次都计算相同结果，可以在 Nginx 中短暂缓存响应，减少后端重复工作。但登录用户的数据不能被另一个用户命中。代理缓存的重点不仅是出现 HIT，更是明确哪些请求有资格共享响应。

[按问题查阅本系列](../../../nginx/)

## 准备一个带时间的公共接口

将以下后端保存为 `cache-backend.mjs`，运行 `node cache-backend.mjs`：

```javascript
import http from "node:http";

http.createServer((req, res) => {
    const personal = Boolean(req.headers.authorization || req.headers.cookie);
    res.setHeader("Content-Type", "application/json");
    res.setHeader("Cache-Control", personal ? "no-store" : "public, max-age=30");
    res.end(JSON.stringify({ generatedAt: new Date().toISOString() }) + "\n");
}).listen(9004, "127.0.0.1");
```

公开请求允许缓存 30 秒，带认证或 Cookie 的请求则明确不存储。应用自身的响应策略与代理的请求筛选一起发挥作用。

## 定义缓存空间与跳过条件

以下完整文件通过主配置在 `http` 中 include。`proxy_cache_path`、`map` 与 `server` 同级：

```nginx
proxy_cache_path /tmp/nginx-lab/cache levels=1:2
                 keys_zone=public_cache:10m max_size=100m inactive=10m;

map $http_authorization $skip_auth {
    default 1;
    "" 0;
}

map $http_cookie $skip_cookie {
    default 1;
    "" 0;
}

server {
    listen 127.0.0.1:8080;
    server_name localhost;

    location /public/ {
        proxy_pass http://127.0.0.1:9004;
        proxy_cache public_cache;
        proxy_cache_key "$scheme|$proxy_host|$host|$request_uri";
        proxy_cache_valid 200 30s;
        proxy_cache_lock on;
        proxy_cache_bypass $skip_auth $skip_cookie;
        proxy_no_cache $skip_auth $skip_cookie;
        add_header X-Cache-Status $upstream_cache_status always;
    }

    location / {
        return 404;
    }
}
```

```bash
mkdir -p /tmp/nginx-lab/cache
```

缓存目录要允许 worker 写入。`keys_zone=public_cache:10m` 是共享元数据区，`max_size=100m` 约束磁盘缓存规模，`inactive=10m` 表示多久未被使用的缓存会被移除；它不等于响应的新鲜期。管理进程周期性整理文件，因此磁盘大小也不是每一瞬间都严格等于配置上限。

缓存键保留主机名、上游与完整请求 URI，避免不同参数混用结果。实际还要考虑语言、租户等影响响应的维度，或让应用正确发出 `Vary`。不要为了提高命中率就删掉业务上有意义的参数。

## 观察 MISS、HIT 与 BYPASS

启动或重载后，连续发送两次相同请求：

```bash
curl -i http://127.0.0.1:8080/public/time
curl -i http://127.0.0.1:8080/public/time
```

第一次通常是 `X-Cache-Status: MISS`，第二次是 `HIT`，两次正文的 `generatedAt` 相同。若之前已缓存，换一个新的查询参数再观察首个 MISS。上游的 max-age 优先参与有效期判断，本例与 `proxy_cache_valid` 都设为 30 秒，方便比较。

```bash
curl -i -H 'Cookie: session=demo' http://127.0.0.1:8080/public/time
curl -i -H 'Authorization: Bearer demo' http://127.0.0.1:8080/public/time
```

应看到 BYPASS，并且不会把该响应写入共享缓存。

| 配置 | 控制哪一步 |
| --- | --- |
| `proxy_cache_bypass` | 是否跳过读取已有缓存 |
| `proxy_no_cache` | 是否禁止保存本次上游响应 |

只写其中一个，可能留下“读取了不该读的内容”或“写入了不该共享的内容”的缺口。本例遇到任何 Cookie 都跳过，比较保守；实际优化前应由应用定义哪些 Cookie 会影响响应。

## 尊重应用的缓存响应头

默认情况下，上游的 `Cache-Control`、`Expires`、`Set-Cookie` 和 `Vary` 等字段会影响缓存行为。带 `Set-Cookie` 的响应通常不会被默认缓存，`Vary: *` 也会阻止缓存。详细规则见 [proxy_cache_valid 与相关响应头处理](https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_cache_valid)。

不要为了让所有请求都出现 HIT 就添加 `proxy_ignore_headers Set-Cookie Cache-Control;`。即便路径叫 `/public/`，响应仍可能因用户状态变化而成为私有数据，应用和代理需要共同保证边界。

`proxy_cache_lock on` 可以减少同一个新缓存键被并发回源填充的情况，但它不是无限等待机制；锁等待与锁年龄还有单独参数。默认只缓存适合的 GET、HEAD 请求，不要未经设计把写操作也纳入共享缓存。

## 过期、清理与使用旧内容

常见状态还有 EXPIRED、REVALIDATED、STALE、UPDATING 等；它们分别反映缓存的新鲜度、验证或更新过程，不代表同一种错误。

若业务允许短暂返回旧公共数据，可以评估 `proxy_cache_use_stale` 的特定条件，但必须先定义可接受的陈旧范围。对权限、库存和价格等结果，不应笼统认为旧值总比错误安全。

缓存更新可通过新资源版本、合理的短 TTL 或专门设计的失效机制完成。不要假定所安装的开源构建一定提供与其他产品相同的 purge 接口，也不建议把运行中的缓存目录随意递归删除作为常规发布步骤。

## 命中率低时按顺序检查

先检查请求方法和跳过条件，再看应用响应头、缓存键是否每次变化、目录写权限以及错误日志。确认功能正确后才讨论命中率。浏览器缓存与这里的共享缓存相互独立，调试时直接用 curl 查看 Nginx 返回的状态更容易判断。
