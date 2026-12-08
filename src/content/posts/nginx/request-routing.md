---
title: Nginx：理解请求匹配与文件路径
image: ./images/request-routing-cover.webp
published: 2026-12-07
description: 用可验证的请求理解虚拟主机与 location 匹配，区分精确、前缀和正则规则，再算清 root 与 alias 对应的磁盘路径。
tags: [Nginx, location, 静态资源]
category: Nginx
slug: nginx/request-routing
series: Nginx 部署与查阅
seriesOrder: 2
showLicense: false
---

同一台 Nginx 可以提供多个站点，每个站点又有不同路径规则。页面读错目录或 API 被当作静态文件，通常要先回答两个问题：请求进入了哪个 `server`，随后选中了哪个 `location`？

[按问题查阅本系列](../../../nginx/)

## 先选虚拟主机，再选路径

对普通 HTTP 请求，可以先按“监听地址与端口 → Host 对应的站点 → URI 对应的 location”理解。HTTPS 在读取 HTTP 头之前还涉及 TLS 和 SNI，见[HTTPS 配置](../https/)。请求处理的完整说明见 [How nginx processes a request](https://nginx.org/en/docs/http/request_processing.html)。

把下面两个 `server` 放进实验目录的 `conf/sites/demo.conf`，主配置沿用[第一篇](../getting-started/)的 `http` 骨架：

```nginx
server {
    listen 127.0.0.1:8080 default_server;
    server_name _;
    return 404;
}

server {
    listen 127.0.0.1:8080;
    server_name notes.test;

    location = /health {
        default_type text/plain;
        return 200 "healthy\n";
    }

    location / {
        return 200 "notes site\n";
    }
}
```

检查并重载之后验证，不必修改 hosts 文件：

```bash
curl -i -H 'Host: notes.test' http://127.0.0.1:8080/health
curl -i -H 'Host: unknown.test' http://127.0.0.1:8080/health
```

第一条返回 200 和 `healthy`，第二条返回 404。`default_server` 是监听地址与端口的属性；`server_name _` 没有“匹配所有域名”的特殊能力，本例兜底来自 `default_server`。

## location 的常用匹配方式

以下讨论同一个 `server` 中、没有嵌套的平级 location；不要把这张表直接套到复杂的嵌套规则。

| 写法 | 含义 | 选择规则 |
| --- | --- | --- |
| `location = /health` | 精确路径 | 命中后直接使用 |
| `location /images/` | 普通前缀 | 先记住最长的匹配前缀，再考虑正则 |
| `location ^~ /assets/` | 优先保留的前缀 | 它是最长前缀时，跳过这一层正则检查 |
| `location ~ \.png$` | 区分大小写的正则 | 按配置出现顺序选第一个命中的正则 |
| `location ~* \.png$` | 不区分大小写的正则 | 同样按正则出现顺序选择 |

表中的正则反斜杠用于匹配字面量点号。可以使用下面的配置直接观察结果；把它作为一个完整站点替换前面的两个 `server`：

```nginx
server {
    listen 127.0.0.1:8080;
    server_name localhost;
    default_type text/plain;

    location = /health { return 200 "exact\n"; }
    location ^~ /assets/ { return 200 "assets prefix\n"; }
    location /images/ { return 200 "images prefix\n"; }
    location ~* \.png$ { return 200 "image regex\n"; }
    location / { return 200 "fallback\n"; }
}
```

| 请求路径 | 响应正文 | 原因 |
| --- | --- | --- |
| `/health?verbose=1` | `exact` | 查询参数不参与 location 路径匹配 |
| `/assets/logo.png` | `assets prefix` | 最长前缀带 `^~` |
| `/images/logo.png` | `image regex` | 普通前缀之后仍检查正则 |
| `/images/readme.txt` | `images prefix` | 正则未命中，使用最长前缀 |
| `/other` | `fallback` | 使用 `/` 兜底 |

location 匹配的是规范化后的 URI 路径，并非原始请求字符串。需要原始请求及参数时看 `$request_uri`；当前处理路径看 `$uri`，它可能在内部跳转中改变。

## root 把整个 URI 接到目录后面

假设文件在 `/tmp/nginx-lab/html/images/logo.txt`：

```nginx
location /images/ {
    root /tmp/nginx-lab/html;
}
```

请求 `/images/logo.txt`，对应：

```text
/tmp/nginx-lab/html + /images/logo.txt
= /tmp/nginx-lab/html/images/logo.txt
```

`location /images/` 不会自动从 URI 中删除 `/images/`。如果把 root 写成 `/tmp/nginx-lab/html/images`，路径里就会出现两次 `images`。

## alias 替换已匹配的前缀

如果下载文件实际放在 `/tmp/nginx-lab/downloads/`，但 URL 希望使用 `/files/`：

```nginx
location /files/ {
    alias /tmp/nginx-lab/downloads/;
}
```

请求 `/files/manual.txt` 对应 `/tmp/nginx-lab/downloads/manual.txt`。这个例子中 location 和 alias 都以 `/` 结尾，目录边界清楚。不要随意删掉其中一个斜杠；路径前缀拼接错误可能导致文件映射异常。

建立文件并验证：

```bash
mkdir -p /tmp/nginx-lab/html/images /tmp/nginx-lab/downloads
printf 'root example\n' > /tmp/nginx-lab/html/images/logo.txt
printf 'alias example\n' > /tmp/nginx-lab/downloads/manual.txt
```

把这两个 location 放进一个监听 8080 的 `server`，检查并重载后：

```bash
curl http://127.0.0.1:8080/images/logo.txt
curl http://127.0.0.1:8080/files/manual.txt
```

分别得到 `root example` 和 `alias example`。正则 location 中使用 alias 还需要捕获组，这属于另一种映射方式，不能直接复制上述前缀公式；具体约束见 [core 模块的 alias 与 location 说明](https://nginx.org/en/docs/http/ngx_http_core_module.html#alias)。

## 查错时先算路径

遇到 404，先用 `nginx -T` 找到实际生效的站点，确认 Host 和端口，再按匹配规则找到 location，最后写出完整磁盘路径。只有路径正确，才继续检查文件是否存在和 worker 是否有权限读取。

需要“文件不存在时改走另一个入口”，使用下篇的 [try_files 与静态站点配置](../static-sites/)。
