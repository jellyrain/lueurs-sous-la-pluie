---
title: Nginx：通过日志排查访问故障
image: ./images/troubleshooting-cover.webp
published: 2026-12-07
description: 配置带请求编号和上游耗时的 JSON 日志，按客户端、入口、后端逐层排查，定位 403、404、502、504 与内部跳转循环。
tags: [Nginx, 日志, 故障排查]
category: Nginx
slug: nginx/troubleshooting
series: Nginx 部署与查阅
seriesOrder: 12
showLicense: false
---

访问得到 502，不能直接得出“把超时调大”的结论。先确定请求是否到达目标 Nginx、进入了哪个配置、是否连接到上游，再解释状态码。一个能关联请求与后端尝试的日志，比反复猜配置更有效。

[按问题查阅本系列](../../../nginx/)

## 记录能关联起来的字段

下面的格式定义放在 `http` 中，必须出现在引用它的 access_log 之前。可以放在主配置的 `include sites/*.conf;` 之前：

```nginx
log_format diagnostic escape=json
    '{"time":"$time_iso8601",'
    '"id":"$request_id",'
    '"client":"$remote_addr",'
    '"host":"$host",'
    '"method":"$request_method",'
    '"uri":"$uri",'
    '"status":$status,'
    '"request_time":"$request_time",'
    '"upstream":"$upstream_addr",'
    '"upstream_status":"$upstream_status",'
    '"connect_time":"$upstream_connect_time",'
    '"header_time":"$upstream_header_time",'
    '"response_time":"$upstream_response_time"}';
```

在目标 server 中使用：

```nginx
access_log logs/diagnostic.log diagnostic;
error_log logs/error.log notice;
add_header X-Request-ID $request_id always;
```

在代理 location 中还可以加入 `proxy_set_header X-Request-ID $request_id;`，让后端使用同一个编号记录请求。客户端提供的编号不要未经校验就当作唯一可信标识。

`escape=json` 负责转义变量中的特殊字符。上游相关时间保留为字符串，因为未访问上游时可能是 `-`，重试时也可能出现多个值。把它们直接当单个 JSON 数字写出，会产生无效日志。格式配置见 [log 模块](https://nginx.org/en/docs/http/ngx_http_log_module.html#log_format)。

本例使用不带查询参数的 `$uri`，避免在常规日志中直接记录 URL 查询里的令牌。它可能被内部跳转改写，想分析原始地址时可按需要增加 `$request_uri`，同时做好敏感参数过滤与日志访问控制。不要直接记录 Authorization 或完整 Cookie。

## 四类时间分别看

| 字段 | 解释方向 |
| --- | --- |
| `$request_time` | Nginx 处理本次请求的总耗时，包括与客户端交互 |
| `$upstream_connect_time` | 与上游建立连接的时间，HTTPS 还涉及握手 |
| `$upstream_header_time` | 等待上游响应头的时间 |
| `$upstream_response_time` | 一次上游尝试的响应时间 |

总耗时明显大于上游耗时，可能还包含客户端上传、下载或其他处理；响应头时间较长，则应关注后端在输出响应前的工作。不要把这些字段简单相减后就认定差值一定属于某一段网络。

## 按同一请求逐层验证

先记录 URL、方法、时间和响应头中的请求编号，然后按顺序检查：

```bash
curl -i -H 'Host: notes.test' http://127.0.0.1:8080/api/books
nginx -p /tmp/nginx-lab/ -c conf/nginx.conf -t
nginx -p /tmp/nginx-lab/ -c conf/nginx.conf -T
tail -n 30 /tmp/nginx-lab/logs/error.log
tail -n 30 /tmp/nginx-lab/logs/diagnostic.log
curl -i http://127.0.0.1:9001/books
```

`-T` 展开实际解析的配置，适合找“改错文件”或重复监听的问题。直连上游时，路径要使用代理转换之后的路径，否则可能把正常代理误判为故障；参考 [proxy_pass 的路径对照](../reverse-proxy/)。

## 按状态码缩小范围

| 现象 | 常见线索 | 下一步 |
| --- | --- | --- |
| 403 | `Permission denied`、目录不允许列出、访问规则拒绝 | 检查实际文件、父目录权限、index、allow/deny 与安全策略 |
| 404 | `No such file`、请求进入错误站点、后端返回不存在 | 先匹配 server/location，再计算磁盘或上游路径 |
| 413 | 请求体超过允许大小 | 检查 `client_max_body_size` 与应用上传限制 |
| 429 | 命中请求限速 | 查看限流键、阈值与代理之后的客户端地址 |
| 502 | 连接被拒绝、上游过早关闭、响应头无效 | 直连后端并核对端口、协议、进程状态 |
| 504 | 等待上游连接或数据超时 | 结合错误日志位置与后端耗时定位原因 |
| 500 且有 cycle | 内部跳转重复触发 | 检查 rewrite、try_files 与错误页回退 |

这些是定位入口，并非状态码与原因的一一对应。例如上游自身也可能返回 502、504，日志中的 upstream_status 与 error.log 可以帮助分清是谁生成的响应。

## 用两个可控故障练习

先用 Node.js 启动一个延迟 2.5 秒才响应的后端，保持终端运行：

```bash
node --input-type=module -e '
import http from "node:http";
http.createServer((req, res) => {
  setTimeout(() => res.end("delayed response\n"), 2500);
}).listen(9005, "127.0.0.1");
'
```

把下面的站点配置放进主配置的 `http` 中，并保留上文定义的 `diagnostic` 日志格式。`/bad/` 指向未监听的本机端口；`/slow/` 指向上面的后端，但只允许等待 1 秒上游数据：

```nginx
server {
    listen 127.0.0.1:8080;
    server_name localhost;
    access_log logs/diagnostic.log diagnostic;
    error_log logs/error.log notice;

    location /bad/ {
        proxy_pass http://127.0.0.1:19009;
    }

    location /slow/ {
        proxy_pass http://127.0.0.1:9005;
        proxy_read_timeout 1s;
    }
}
```

检查配置并重载后发送请求：

```bash
curl -i http://127.0.0.1:8080/bad/
curl -i http://127.0.0.1:8080/slow/
```

确认 19009 没有其他程序监听、9005 的后端已运行时，前者应得到 502，后者得到 504。对照错误日志中的连接失败与读取超时，再看 diagnostic.log 的状态和耗时。示例故障端点只监听本机，不应直接复制到生产入口。

修复后还要重发同一种请求确认：既要检查状态码，也要检查返回的是正确内容。把超时从 1 秒改成 60 秒虽然可能隐藏现象，却不会让卡住的应用自行恢复。

## 日志也需要轮转与明确的有效范围

日志文件改名后，Nginx 可能仍持有旧文件描述符。自定义实例可以使用同样的前缀与配置执行 `-s reopen`；生产软件包通常已经安排 logrotate，先检查现有配置，避免两套轮转互相干扰。

访问日志通常在请求结束后记录，长时间不结束的实时连接不会立即生成完整访问记录；排查实时连接还要结合[握手与消息测试](../realtime/)。临时启用 debug 日志需相应构建支持，并限制范围和持续时间，完成诊断后恢复普通级别。
