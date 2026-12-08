# Java Web 与 PostgreSQL 的 Docker 实验

前提：Docker Linux 容器引擎、Compose 插件、Bash、OpenSSL。

在本目录执行：

```bash
cp .env.example .env
mkdir -p secrets
openssl rand -hex 32 > secrets/db-password.txt
docker compose config --quiet
docker compose up -d --build
docker compose logs --tail 30 app
curl --fail http://127.0.0.1:8080/health
curl --fail http://127.0.0.1:8080/ready
curl --fail http://127.0.0.1:8080/notes
```

预期依次包含 `ok`、`ready`、`1: first note`。

`/health` 只检查 HTTP 进程；`/ready` 验证数据库连接；`/notes` 验证数据库表和查询。
数据库首次初始化使用 `init.sql`，已有数据卷不会重新执行初始化脚本。
`POSTGRES_USER=notes` 是本地教学环境的初始化管理用户；对外部署应拆分迁移角色与受限应用角色。

普通停止与删除容器用 `docker compose down`，卷仍保留。
`docker compose down -v` 会删除本项目数据库卷，仅在明确重置实验数据时使用。
请勿提交或公开 `secrets/` 和实际 `.env` 文件。
