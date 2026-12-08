export const nginxGuideSeries = "Nginx 部署与查阅";

export const nginxGuideTopics = [
	{
		id: "nginx/getting-started",
		question: "怎样安装、检查配置并让修改生效？",
		keywords: ["nginx -t", "reload", "配置层级"],
	},
	{
		id: "nginx/request-routing",
		question: "请求匹配哪个站点，最终读取哪个文件？",
		keywords: ["server_name", "location", "root", "alias"],
	},
	{
		id: "nginx/static-sites",
		question: "怎样部署网页，解决前端路由刷新后的 404？",
		keywords: ["try_files", "SPA", "错误页"],
	},
	{
		id: "nginx/rewrites",
		question: "旧地址怎样跳转，查询参数怎样保留？",
		keywords: ["return", "rewrite", "301 / 308", "map"],
	},
	{
		id: "nginx/reverse-proxy",
		question: "API 怎样代理，路径末尾的斜杠有什么区别？",
		keywords: ["proxy_pass", "请求头", "客户端 IP", "超时"],
	},
	{
		id: "nginx/load-balancing",
		question: "怎样分配多个后端，并在连接失败时切换？",
		keywords: ["upstream", "weight", "least_conn", "重试"],
	},
	{
		id: "nginx/https",
		question: "怎样启用 HTTPS，检查证书与自动续期？",
		keywords: ["TLS", "证书链", "SNI", "HTTP/2"],
	},
	{
		id: "nginx/realtime",
		question: "聊天连接为什么断开，实时消息为什么成批出现？",
		keywords: ["WebSocket", "SSE", "buffering", "心跳"],
	},
	{
		id: "nginx/compression-cache",
		question: "怎样减少资源体积，并让浏览器正确缓存？",
		keywords: ["gzip", "Cache-Control", "304", "版本文件名"],
	},
	{
		id: "nginx/proxy-cache",
		question: "怎样缓存公共接口，避免缓存登录用户的数据？",
		keywords: ["proxy_cache", "MISS / HIT", "BYPASS", "缓存键"],
	},
	{
		id: "nginx/access-control",
		question: "怎样保护管理入口，限制突发请求？",
		keywords: ["allow / deny", "auth_basic", "limit_req", "429"],
	},
	{
		id: "nginx/troubleshooting",
		question: "403、404、502、504 应该从哪里查起？",
		keywords: ["error.log", "请求编号", "上游耗时", "diagnostic"],
	},
] as const;
