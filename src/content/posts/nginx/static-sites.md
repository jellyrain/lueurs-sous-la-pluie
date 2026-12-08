---
title: Nginx：部署静态网站与单页应用
image: ./images/static-sites-cover.webp
published: 2026-12-07
description: 分别部署普通静态网站和单页应用，用 try_files 处理路径回退，避免缺失的 JavaScript 被错误返回成 HTML。
tags: [Nginx, 静态网站, SPA]
category: Nginx
slug: nginx/static-sites
series: Nginx 部署与查阅
seriesOrder: 3
showLicense: false
---

静态博客的每个地址往往对应一个真实 HTML 文件；单页应用的 `/settings` 可能只是浏览器路由，服务器上没有这个文件。两类站点如果使用同一套回退规则，就容易出现刷新后 404，或不存在的脚本返回了首页 HTML。

[按问题查阅本系列](../../../nginx/)

## 先看构建产物，而不是框架名称

| 类型 | 服务器上的文件 | `/about/` 怎样处理 |
| --- | --- | --- |
| 按目录输出的静态网站 | `index.html`、`about/index.html` | 查找真实目录与首页 |
| 客户端路由的 SPA | `index.html`、`assets/app.js` | 不存在真实文件时回退到入口 |
| 需要运行时服务的 SSR 应用 | 服务程序与资源文件 | HTML 请求交给运行中的后端 |

本篇处理前两种。SSR 应用还需要启动服务，再使用[反向代理](../reverse-proxy/)。不能只复制一个需要服务端执行的项目目录，就期待 Nginx 直接运行它。

以下站点文件使用 `/tmp/nginx-lab/html`，配置保存为 `conf/sites/demo.conf`，目录和主配置的建立方式见[安装与配置入门](../getting-started/)。站点配置放在主配置的 `http` include 中；每次替换后，运行同一实例的 `-t` 与 `-s reload`。

## 普通静态网站：找不到就返回 404

先创建两页和一个错误页：

```bash
mkdir -p /tmp/nginx-lab/html/about
printf '<h1>Home</h1>\n' > /tmp/nginx-lab/html/index.html
printf '<h1>About</h1>\n' > /tmp/nginx-lab/html/about/index.html
printf '<h1>Page not found</h1>\n' > /tmp/nginx-lab/html/404.html
```

完整站点配置：

```nginx
server {
    listen 127.0.0.1:8080;
    server_name localhost;
    root /tmp/nginx-lab/html;
    index index.html;

    location / {
        try_files $uri $uri/ =404;
    }

    error_page 404 /404.html;
    location = /404.html {
        internal;
    }
}
```

`try_files` 按顺序检查候选文件或目录，全部不存在时使用最后一个动作。`=404` 是返回状态码；`$uri/` 以斜杠结尾，表示检查目录。目录中的首页由 `index` 处理，必要时会发生内部跳转。语义可查 [try_files 官方说明](https://nginx.org/en/docs/http/ngx_http_core_module.html#try_files)。

```bash
curl -i http://127.0.0.1:8080/about/
curl -i http://127.0.0.1:8080/missing
```

第一条返回 200 和 About 页面；第二条返回 404，正文使用自定义错误页。`error_page 404 /404.html` 没有把错误改成 200；`internal` 表示这个地址仅供内部处理，用户直接请求它也会得到 404。

## 单页应用：只让页面路由回退到入口

准备一个最小入口和资源：

```bash
mkdir -p /tmp/nginx-lab/html/assets
printf '<h1>SPA entry</h1><script src="/assets/app.js"></script>\n' \
  > /tmp/nginx-lab/html/index.html
printf 'console.log("app loaded");\n' > /tmp/nginx-lab/html/assets/app.js
```

用下面的完整站点替换前一个：

```nginx
server {
    listen 127.0.0.1:8080;
    server_name localhost;
    root /tmp/nginx-lab/html;
    index index.html;

    location ^~ /assets/ {
        try_files $uri =404;
    }

    location = /index.html {
        try_files $uri =404;
    }

    location / {
        try_files $uri $uri/ /index.html;
    }
}
```

`/index.html` 是最后一个 URI 动作，会重新寻找匹配的 location。单独给入口配置 `try_files $uri =404`，可以在入口丢失时直接返回 404，避免入口再次回退到自身。

| 请求 | 预期结果 |
| --- | --- |
| `/settings` | 200，返回 SPA 入口，由前端接管路由 |
| `/assets/app.js` | 200，返回 JavaScript |
| `/assets/missing.js` | 404，不返回入口 HTML |

```bash
curl -i http://127.0.0.1:8080/settings
curl -i http://127.0.0.1:8080/assets/missing.js
```

这是常见资源目录为 `/assets/` 的例子。实际项目如果还有 `/images/`、`/fonts/` 等目录，应同样明确它们的处理方式。Nginx 返回入口不代表前端路由必然存在，未知页面的展示还需要前端应用处理。

## MIME 类型与部署路径也要对应

主配置的 `http` 中应有 `include mime.types;`。JavaScript 响应被标成 `text/html`，可能是漏配 MIME，也可能是资源根本没找到而触发了 SPA 回退；先看响应正文再判断。

如果站点部署在 `/notes/`，构建工具的资源基路径和 Nginx 的 URL 映射必须一起调整。HTML 中的 `/assets/app.js` 从域名根目录请求，不会因为页面位于 `/notes/` 自动变成 `/notes/assets/app.js`。

生产目录应让 worker 可读取，部署账户可写入；避免为了处理 403 给整棵目录设置 `777`。Linux 上还可能有 SELinux 或 AppArmor 的额外限制，要结合错误日志定位。

## 上线前用四个地址验收

依次请求首页、一个真实子页面、一个不存在的页面和一个不存在的资源。确认它们的正文、状态码、`Content-Type` 都符合站点类型，再检查[浏览器缓存](../compression-cache/)。只验证首页，会漏掉大多数路径配置问题。
