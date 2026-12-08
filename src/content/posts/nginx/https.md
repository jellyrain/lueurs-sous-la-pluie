---
title: Nginx：为网站配置 HTTPS
image: ./images/https-cover.webp
published: 2026-12-07
description: 先用本地证书验证 TLS，再配置真实站点的证书链、HTTP 跳转与 HTTP/2，检查域名、SNI 和证书续期。
tags: [Nginx, HTTPS, TLS]
category: Nginx
slug: nginx/https
series: Nginx 部署与查阅
seriesOrder: 7
showLicense: false
---

HTTPS 除了加密，还要让客户端确认连接的是目标域名。证书文件存在、443 端口能打开，并不意味着域名、证书链和续期流程都正确。本篇先做本机实验，再给出使用真实证书的配置。

[按问题查阅本系列](../../../nginx/)

## 本机实验：生成短期自签证书

实验使用 OpenSSL、支持 SSL 模块的 Nginx，以及第一篇建立的 `/tmp/nginx-lab` 目录：

```bash
mkdir -p /tmp/nginx-lab/certs
openssl req -x509 -newkey rsa:2048 -sha256 -nodes -days 7 \
  -keyout /tmp/nginx-lab/certs/localhost.key \
  -out /tmp/nginx-lab/certs/localhost.crt \
  -subj '/CN=localhost' -addext 'subjectAltName=DNS:localhost'
chmod 600 /tmp/nginx-lab/certs/localhost.key
```

自签证书只用于实验，不会自动获得浏览器信任。私钥不得放在网站根目录或提交到仓库；它需要被 Nginx master 读取。Linux 上若使用非 root 的 master，文件所有者也要与运行方式匹配。

将以下完整站点保存为 `conf/sites/demo.conf`：

```nginx
server {
    listen 127.0.0.1:8443 ssl;
    server_name localhost;
    ssl_certificate /tmp/nginx-lab/certs/localhost.crt;
    ssl_certificate_key /tmp/nginx-lab/certs/localhost.key;
    ssl_protocols TLSv1.2 TLSv1.3;

    location / {
        default_type text/plain;
        return 200 "TLS works\n";
    }
}
```

检查并重载，再使用指定的证书作为本次请求的信任来源：

```bash
curl --cacert /tmp/nginx-lab/certs/localhost.crt \
  --resolve localhost:8443:127.0.0.1 https://localhost:8443/
```

预期得到 `TLS works`。URL 使用 localhost，与证书的 SAN 相符；直接请求 `https://127.0.0.1:8443` 会出现名字不匹配。这里不需要用 `-k` 跳过证书验证。

## 真实站点需要域名和可信证书

下面假设你拥有 `notes.example.com`，DNS 已指向入口服务器，HTTP 与 HTTPS 端口按部署需要可访问，证书签发工具也已准备好。示例域名必须替换成自己的域名，不能直接向它申请证书。

使用 Certbot 的 webroot 方式时，先在 HTTP 站点中提供挑战目录：

```nginx
server {
    listen 80;
    server_name notes.example.com;

    location ^~ /.well-known/acme-challenge/ {
        root /var/www/acme;
    }

    location / {
        return 308 https://notes.example.com$request_uri;
    }
}
```

```bash
sudo mkdir -p /var/www/acme
sudo certbot certonly --webroot -w /var/www/acme -d notes.example.com
```

这要求签发机构能从公网访问对应 HTTP 挑战文件。尚未获得证书时，只启用上面的 HTTP 站点；不要先加载引用不存在证书的 HTTPS 配置。无法使用 HTTP 挑战时，按证书工具支持的方式选择 DNS 验证。

## 加载完整证书链与私钥

成功签发后，在同一套 `http` 配置下加入：

```nginx
server {
    listen 443 ssl;
    server_name notes.example.com;
    ssl_certificate /etc/letsencrypt/live/notes.example.com/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/notes.example.com/privkey.pem;
    ssl_protocols TLSv1.2 TLSv1.3;

    root /srv/notes;
    index index.html;
    location / {
        try_files $uri $uri/ =404;
    }
}
```

证书链文件通常按“站点证书 → 中间证书”的顺序组织，不能只放一个站点证书就假定所有客户端都能补全链。证书、私钥和链的说明见 [Configuring HTTPS servers](https://nginx.org/en/docs/http/configuring_https_servers.html)。

Nginx 根据 TLS 握手中的 SNI 选择证书。只给 `curl` 增加一个 HTTP `Host` 头，不能替代正确的 TLS 域名；需要连接指定 IP 时使用 `--resolve`。

```bash
curl -I http://notes.example.com/a?x=1
curl -I https://notes.example.com/
openssl s_client -connect notes.example.com:443 \
  -servername notes.example.com -verify_return_error </dev/null
```

检查跳转目标保留了路径与参数，HTTPS 验证成功，证书覆盖目标域名，并确认到期时间。`nginx -t` 不会替你完成所有客户端的信任验证。

## HTTP/2 与 HSTS 按条件启用

支持 `http2` 指令的版本（1.25.1 起）且编译了对应模块时，可以在 HTTPS 的 `server` 中加入：

```nginx
http2 on;
```

旧版语法不同，应按安装版本查看 [HTTP/2 模块文档](https://nginx.org/en/docs/http/ngx_http_v2_module.html)。启用后用支持 HTTP/2 的 `curl --http2 -I URL` 或浏览器网络面板确认协商结果。

HSTS 会让浏览器在一段时间内坚持使用 HTTPS。确认所有相关入口、证书和续期都正常后，才考虑从较短有效期开始；不要未经确认就启用覆盖所有子域的长期策略。

## 续期后还要让运行实例重新加载

```bash
sudo certbot renew --dry-run
```

这检查续期流程，实际续期仍由 timer 或计划任务运行。可以在 Certbot 的 deploy hook 中执行 `nginx -t`，成功后再重载对应的生产服务。文件更新不等于 worker 已加载新证书，续期完成后还应从外部检查实际返回的证书。自动续期与 hook 规则见 [Certbot 用户指南](https://eff-certbot.readthedocs.io/en/stable/using.html#renewing-certificates)。
