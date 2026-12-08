---
title: Nginx：配置重定向与 URL 改写
image: ./images/rewrites-cover.webp
published: 2026-12-07
description: 分清浏览器重定向和服务器内部改写，用 return、rewrite 与 map 调整地址，保留查询参数并避免循环。
tags: [Nginx, HTTP, URL]
category: Nginx
slug: nginx/rewrites
series: Nginx 部署与查阅
seriesOrder: 4
showLicense: false
---

旧文章从 `/old/42` 搬到 `/articles/42`，可以让浏览器换地址；外部地址保持不变、服务器改到另一路径处理，则是内部改写。这两种操作的访问记录、缓存行为和排错方式都不同。

[按问题查阅本系列](../../../nginx/)

## 先决定要不要让浏览器换地址

| 需求 | 常用写法 | 浏览器是否再发请求 |
| --- | --- | --- |
| 固定旧地址搬家 | `return 301 /new-path;` | 是 |
| 临时调整且保留方法 | `return 307 ...;` | 是 |
| 永久调整且保留方法 | `return 308 ...;` | 是 |
| 按正则改内部路径 | `rewrite ... last;` | 否，由 Nginx 继续处理 |

301、302 在一些客户端行为中可能把 POST 改成 GET；有保留请求方法的要求时使用 307、308。开始验证时可以先用临时跳转，避免浏览器长期记住错误的永久地址。HTTP 语义见 [RFC 9110 的重定向状态码](https://www.rfc-editor.org/rfc/rfc9110.html#name-redirection-3xx)。

## 固定地址优先用 return

将下面配置保存到实验目录的 `conf/sites/demo.conf`，主配置使用[第一篇](../getting-started/)的骨架：

```nginx
server {
    listen 127.0.0.1:8080;
    server_name localhost;

    location = /old-home {
        return 308 /home$is_args$args;
    }

    location = /home {
        default_type text/plain;
        return 200 "new home\n";
    }
}
```

`$is_args` 在有参数时是 `?`，没有参数时为空；`$args` 是当前查询参数。显式拼接可以让 `?from=bookmark` 跟随跳转。

```bash
curl -i 'http://127.0.0.1:8080/old-home?from=bookmark'
curl -L 'http://127.0.0.1:8080/old-home?from=bookmark'
```

第一条应返回 308，`Location` 指向 `/home?from=bookmark`；Nginx 可能把站内相对地址展开成带域名和端口的绝对地址。第二条跟随跳转，最后得到 `new home`。

整站强制 HTTPS 时，应使用明确的目标域名，例如 `return 308 https://notes.example.com$request_uri;`。`$request_uri` 保留原始路径与参数，不要再追加 `$args`。

## 按模式跳转，区分两种参数处理

需要把一组旧文章地址映射到新地址时，在同一 `server` 中加入：

```nginx
location /old/ {
    rewrite ^/old/([0-9]+)$ /articles/$1 permanent;
}

location /articles/ {
    default_type text/plain;
    return 200 "article route\n";
}
```

`permanent` 产生 301。对 `/old/42?ref=mail`，目标路径是 `/articles/42?ref=mail`。rewrite 默认会把原查询参数附加到新的参数之后；若替换字符串末尾加 `?`，则丢弃旧参数：

```nginx
rewrite ^/legacy/([0-9]+)$ /articles/$1? permanent;
```

这与 `return` 直接拼目标字符串不同。不要先手动在 rewrite 的替换里追加一次 `$args`，又让它自动附加一次。指令行为见 [rewrite 模块](https://nginx.org/en/docs/http/ngx_http_rewrite_module.html#rewrite)。

## 内部改写用 last，让新路径重新匹配

```nginx
location /legacy/ {
    rewrite ^/legacy/([0-9]+)$ /articles/$1 last;
}
```

请求 `/legacy/42` 会在服务器内部变成 `/articles/42`，重新匹配上面的 `/articles/` location。客户端拿到 200，地址栏仍是原地址。用 `curl -i` 检查时不会看到 3xx 和 `Location`。

| 标记 | 改写后的动作 |
| --- | --- |
| `last` | 结束本轮 rewrite，按新 URI 重新选择 location |
| `break` | 结束当前 rewrite 指令集，继续在当前 location 处理 |
| `redirect` | 返回 302 |
| `permanent` | 返回 301 |

只有明确希望保留当前 location 时才选 `break`。文件检查与入口回退更适合使用 [try_files](../static-sites/)，无需为所有场景都引入正则。

## 少量离散地址可以用 map

下面的 map 放在 `http` 中、与 `server` 同级，而不是放进 location：

```nginx
map $uri $redirect_target {
    default "";
    /guide-old /guide/;
    /contact-old /contact/;
}
```

在目标 `server` 中使用：

```nginx
if ($redirect_target != "") {
    return 308 $redirect_target$is_args$args;
}
```

这里的条件只执行直接返回，适合做简单跳转。不要把代理、文件映射等完整业务逻辑塞进多个互相交叉的 `if`。map 的上下文和匹配规则见 [map 模块](https://nginx.org/en/docs/http/ngx_http_map_module.html)。

## 避免两类循环

外部循环会让浏览器在几个地址之间不断跳转，可以用 `curl -IL --max-redirs 5 URL` 查看每次 `Location`。内部循环则常见于改写后的 URI 再次命中同一条规则，错误日志可能出现 `rewrite or internal redirection cycle`。

验证每条规则时，至少检查无参数、有参数、已经是新地址、完全不相关的地址四种请求。已经到达目标路径的请求应直接处理，不能继续跳回起点。
