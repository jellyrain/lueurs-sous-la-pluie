---
title: Nginx：控制访问与请求速率
image: ./images/access-control-cover.webp
published: 2026-12-07
description: 配置 IP 规则和基础认证，用真正经过访问阶段的请求验证限制，再区分请求速率、突发额度与活动连接数。
tags: [Nginx, 访问控制, 限流]
category: Nginx
slug: nginx/access-control
series: Nginx 部署与查阅
seriesOrder: 11
showLicense: false
---

管理入口需要限制谁能访问，公共接口需要限制短时间内能请求多少次。这是两类不同控制：认证和地址规则判断访问资格，限流判断请求节奏。把它们分别验证，才能避免“配置写上了，实际没有执行”的情况。

[按问题查阅本系列](../../../nginx/)

## IP 规则按顺序匹配

先准备一个真实文件，让请求经过静态文件处理流程：

```bash
mkdir -p /tmp/nginx-lab/html/internal
printf 'internal page\n' > /tmp/nginx-lab/html/internal/index.html
```

在监听 8080 的实验 `server` 中配置：

```nginx
root /tmp/nginx-lab/html;
index index.html;

location /internal/ {
    allow 127.0.0.1;
    deny all;
    try_files $uri $uri/ =404;
}
```

规则按顺序检查，到第一条匹配为止。把 `deny all` 放在前面，后面的 allow 就无法放行。规则语义见 [access 模块](https://nginx.org/en/docs/http/ngx_http_access_module.html)。

从本机请求 `/internal/` 应得到 200。验证拒绝规则时，可以临时把允许地址改成一个与本机不同的测试地址，再检查、重载，确认本机得到 403，随后恢复。

不要把 `return 200` 写在受保护的 location 里当测试内容：return 在 rewrite 阶段直接结束请求，可能早于访问控制阶段，不能用这种响应证明 allow、认证或限流有效。

## 基础认证需要密码文件

在 Linux 中使用 Apache 工具提供的 `htpasswd`，创建文件时输入密码：

```bash
htpasswd -c /tmp/nginx-lab/conf/users.htpasswd reader
```

`-c` 会创建或覆盖密码文件，添加第二个用户时去掉它。工具通常来自 Debian/Ubuntu 的 `apache2-utils` 或其他发行版的相应软件包。密码文件放在站点根目录之外，限制读取权限，但要允许 Nginx worker 读取。

```nginx
location /private/ {
    auth_basic "Notes admin";
    auth_basic_user_file /tmp/nginx-lab/conf/users.htpasswd;
    try_files $uri $uri/ =404;
}
```

同样先创建 `html/private/index.html`，检查并重载：

```bash
curl -i http://127.0.0.1:8080/private/
curl -i -u reader http://127.0.0.1:8080/private/
```

第一条应返回 401 和认证挑战，第二条由 curl 提示输入密码，正确时返回页面。Basic 的凭据编码不提供加密，公网入口必须配合 [HTTPS](../https/)。它适合简单入口保护，不能替代需要角色、审计和会话管理的应用认证。参数见 [auth_basic 模块](https://nginx.org/en/docs/http/ngx_http_auth_basic_module.html)。

同一路径同时使用地址限制和密码认证时，默认需要同时满足；`satisfy any` 会改成满足任一条件即可，必须明确这是否符合访问规则。

## 请求限速：zone 在 http，应用规则在 location

下面是一个完整的独立站点文件，通过主配置的 `http` include 载入。先用 Node.js 启动一个监听 9001 的最小后端，保持该终端运行：

```bash
node --input-type=module -e '
import http from "node:http";
http.createServer((req, res) => res.end("ok\n")).listen(9001, "127.0.0.1");
'
```

```nginx
limit_req_zone $binary_remote_addr zone=per_ip:10m rate=1r/s;

server {
    listen 127.0.0.1:8080;
    server_name localhost;

    location /api/ {
        limit_req zone=per_ip burst=2 nodelay;
        limit_req_status 429;
        proxy_pass http://127.0.0.1:9001/;
    }
}
```

`$binary_remote_addr` 作为键，表示按来源地址分别计数。`rate=1r/s` 约束平均节奏；`burst=2` 允许一定的突发超额额度；`nodelay` 让符合突发额度的请求立即通过，但不会取消后续额度的消耗与恢复。

去掉 nodelay 后，允许范围内的超额请求会被延后处理；超过突发容量仍会拒绝。它不是“每个自然秒清零一次”的固定窗口计数器，行为见 [limit_req 模块](https://nginx.org/en/docs/http/ngx_http_limit_req_module.html)。

```bash
for i in {1..8}; do
  curl -s -o /dev/null -w '%{http_code}\n' \
    http://127.0.0.1:8080/api/books
done
```

快速连续请求应观察到 200 和 429，具体顺序受请求耗时和额度恢复影响。先做一个新会话中的基线请求，再制造突发，不要硬性要求每次都得到完全一样的状态码序列。

## 活动连接数限制是另一套规则

如果还需要限制同一来源的活动连接，在 `http` 中加入：

```nginx
limit_conn_zone $binary_remote_addr zone=connections_per_ip:10m;
```

再在目标 location 中加入 `limit_conn connections_per_ip 10;`。它不会把所有空闲 keepalive 套接字都算进去；HTTP/2、HTTP/3 的并发请求还有相应计数方式，见 [limit_conn 模块](https://nginx.org/en/docs/http/ngx_http_limit_conn_module.html)。

限速、连接数限制与下载速度限制不是一回事。需要约束响应带宽时，应另外理解 `limit_rate` 的作用范围。

## 代理之后先确认计数对象

如果 Nginx 前面还有 CDN，默认看到的 remote_addr 可能全是 CDN 节点。直接按它限流，会让很多用户共享一份额度；盲目信任客户端自报的转发头，又会让限制容易绕过。应先按[可信代理地址的处理方式](../reverse-proxy/)恢复可信客户端地址，再设计键。

同一公司或校园出口也可能有很多真实用户共享 IP。生产阈值应根据请求成本与流量数据制定，可以先使用 `limit_req_dry_run on;` 观察日志，再逐步实施。
