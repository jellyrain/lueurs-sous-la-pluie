---
title: Nginx：配置压缩与浏览器缓存
image: ./images/compression-cache-cover.webp
published: 2026-12-07
description: 为文本资源启用 gzip，按 HTML 与带版本资源分别设置缓存，通过真实 GET 请求检查 Content-Encoding、Cache-Control 和 304。
tags: [Nginx, gzip, HTTP 缓存]
category: Nginx
slug: nginx/compression-cache
series: Nginx 部署与查阅
seriesOrder: 9
showLicense: false
---

页面加载慢，可以先减少每次传输的字节，再减少重复传输的次数。压缩与浏览器缓存解决的是这两个问题；它们都不等于让 Nginx 缓存后端响应，后者见[代理缓存篇](../proxy-cache/)。

[按问题查阅本系列](../../../nginx/)

## 先区分三种机制

| 机制 | 改变什么 | 验证时看什么 |
| --- | --- | --- |
| gzip | 响应在传输时的编码与体积 | `Content-Encoding`、传输字节 |
| 浏览器缓存 | 客户端能否重用之前的响应 | `Cache-Control`、网络面板 |
| 条件请求 | 内容没变时不再返回完整正文 | `ETag`、`Last-Modified`、304 |

压缩不保证每类文件都更小。JPEG、WebP、ZIP 等已经压缩的资源通常没有必要再次 gzip；优先处理 HTML、CSS、JavaScript、SVG 等文本内容。

## 一份可直接验证的静态站点配置

将以下配置放入实验主配置的 `http` include 中。主配置保留 `include mime.types;`，资源使用 `/tmp/nginx-lab/html`：

```nginx
server {
    listen 127.0.0.1:8080;
    server_name localhost;
    root /tmp/nginx-lab/html;
    index index.html;

    gzip on;
    gzip_vary on;
    gzip_min_length 1024;
    gzip_comp_level 5;
    gzip_types text/plain text/css application/javascript
               application/json image/svg+xml;

    location ^~ /assets/ {
        try_files $uri =404;
        add_header Cache-Control "public, max-age=31536000, immutable";
    }

    location / {
        try_files $uri $uri/ =404;
        add_header Cache-Control "no-cache";
    }
}
```

`text/html` 本来就在 gzip 的处理范围中，不必重复写进 `gzip_types`。`gzip_vary on` 会让可压缩响应带上与编码协商相关的 `Vary` 信息，避免共享缓存混淆压缩和未压缩版本。参数语义见 [gzip 模块](https://nginx.org/en/docs/http/ngx_http_gzip_module.html)。

这里的长缓存假设 `/assets/` 下的文件名包含内容版本，例如 `app.a1b2c3.js`。内容变化时必须生成新文件名；如果仍覆盖 `app.js`，用户可能在很长时间内继续使用旧副本。

## 用足够大的 GET 响应验证压缩

创建一个超过 1024 字节的测试资源：

```bash
mkdir -p /tmp/nginx-lab/html/assets
node --input-type=module -e '
import fs from "node:fs";
fs.writeFileSync("/tmp/nginx-lab/html/assets/demo.v1.js",
  "console.log(\"hello nginx\");\n".repeat(200));
'
```

检查并重载配置，再请求：

```bash
curl -sS -D - -o /dev/null -H 'Accept-Encoding: gzip' \
  http://127.0.0.1:8080/assets/demo.v1.js
curl -sS -o /dev/null -w '%{size_download}\n' \
  http://127.0.0.1:8080/assets/demo.v1.js
curl -sS -o /dev/null -w '%{size_download}\n' -H 'Accept-Encoding: gzip' \
  http://127.0.0.1:8080/assets/demo.v1.js
```

第一条应看到 `Content-Encoding: gzip` 和 `Vary: Accept-Encoding`；后两条可比较实际下载字节。这里使用 GET，避免只看 HEAD 就判断响应体是否经过压缩。需要查看自动解压后的正文时，可以用 `curl --compressed URL`。

## no-cache 与 no-store 不同

| 值 | 客户端应该怎样处理 |
| --- | --- |
| `max-age=300` | 在规定新鲜期内可以重用 |
| `no-cache` | 可以存储，但重用前需要向服务器验证 |
| `no-store` | 不应存储此响应 |
| `private` | 允许私有缓存，不能由共享缓存存储 |
| `immutable` | 在新鲜期内把资源视为不会变化 |

入口 HTML 用 `no-cache`，可以让它及时发现新资源地址，同时在未变化时利用 304。含敏感信息的页面要根据业务使用 `private`、`no-store` 等合适策略，不能把所有页面都设置为公共长缓存。HTTP 缓存指令的准确定义见 [RFC 9111](https://www.rfc-editor.org/rfc/rfc9111.html#name-cache-control)。

条件验证可先读取静态文件的 `Last-Modified`，再原样发回：

```bash
curl -I http://127.0.0.1:8080/assets/demo.v1.js
curl -i -H 'If-Modified-Since: 把上一步的 Last-Modified 值填在这里' \
  http://127.0.0.1:8080/assets/demo.v1.js
```

文件未变时应得到 304。第二条中的占位内容需要替换成真实日期，也可以使用响应的 ETag 配合 `If-None-Match`。

## expires 和 add_header 避免重复表达

`expires 1h;` 可以同时生成 `Expires` 和相应的 `Cache-Control: max-age=3600`。如果又用 add_header 写一个不同的 max-age，就可能得到让人困惑的多个缓存字段。本篇直接使用一个 Cache-Control 策略，便于阅读与验证；expires 的行为见 [headers 模块](https://nginx.org/en/docs/http/ngx_http_headers_module.html#expires)。

在默认继承规则下，子级定义任何 `add_header` 后，就不再自动继承父级的整组 add_header；`always` 只改变适用状态码，不改变继承。新版本有额外继承控制指令，但为了兼容不同发行版，本例在各 location 明确设置需要的响应头。

## 发布新版本时检查两类地址

先看 HTML 是否需要验证，再看它引用的新资源是否使用新文件名；旧资源最好保留到旧 HTML 的访问窗口结束。用浏览器网络面板检查实际响应与来源，临时勾选“禁用缓存”只适合诊断，不能代替正确的缓存策略。

本篇压缩配置仅用于静态站点。动态页面同时包含秘密和可被攻击者影响的输入时，压缩可能引入额外风险，应按应用实际场景决定是否启用。
