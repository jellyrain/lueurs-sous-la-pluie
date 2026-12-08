---
title: Docker Compose：管理配置与服务就绪
image: ./images/compose-configuration-cover.webp
published: 2026-12-08
description: 分清 .env 的变量替换与容器环境，用 PostgreSQL 实验 healthcheck、depends_on、secret 文件和多份配置的合并。
tags: [Docker, Docker Compose, PostgreSQL]
category: Docker
slug: docker/compose-configuration
series: Docker 从入门到部署
seriesOrder: 11
showLicense: false
---

数据库容器显示 Running，应用却启动失败；把账号写进 `.env`，程序又说没有收到环境变量。这两类问题分别涉及“进程已经运行”和“服务已经就绪”，以及“Compose 读到变量”和“容器收到变量”。

[按问题查阅本系列](../../../docker/)

本文在独立目录中运行 PostgreSQL 17 和一个只执行查询的客户端，需要 Docker Compose 插件、Linux 容器与 Bash。

## 准备变量与本地 secret

创建 `.env`：

```dotenv
DB_NAME=notes
DB_USER=notes
```

在终端生成本地练习密码，放在不会提交的文件中：

```bash
mkdir -p secrets
openssl rand -hex 32 > secrets/db-password.txt
```

保存 `.gitignore`：

```text
.env
secrets/
```

文件应只授权给需要运行容器的本地账户及进程。Compose 的文件型 secret 在本机仍依赖宿主文件，不等于自动加密的秘密管理系统。

## 完整配置：先等数据库就绪，再执行查询

保存 `compose.yaml`：

```yaml
name: compose-config-demo

services:
  db:
    image: postgres:17-alpine
    environment:
      POSTGRES_DB: ${DB_NAME:?set DB_NAME}
      POSTGRES_USER: ${DB_USER:?set DB_USER}
      POSTGRES_PASSWORD_FILE: /run/secrets/db_password
    secrets:
      - db_password
    volumes:
      - db-data:/var/lib/postgresql/data
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U $${POSTGRES_USER} -d $${POSTGRES_DB}"]
      interval: 5s
      timeout: 3s
      retries: 12
      start_period: 10s

  query:
    image: postgres:17-alpine
    environment:
      PGHOST: db
      PGUSER: ${DB_USER:?set DB_USER}
      PGDATABASE: ${DB_NAME:?set DB_NAME}
    secrets:
      - db_password
    depends_on:
      db:
        condition: service_healthy
    entrypoint: ["sh", "-c"]
    command:
      - 'export PGPASSWORD="$$(cat /run/secrets/db_password)"; exec psql -v ON_ERROR_STOP=1 -c "SELECT 1 AS ready"'

volumes:
  db-data:

secrets:
  db_password:
    file: ./secrets/db-password.txt
```

`db` 的健康检查使用镜像已有的 `pg_isready`。`query` 只有等数据库变成 healthy 后才创建并运行查询，成功后正常退出。

## 运行并查看结果

```bash
docker compose config --quiet
docker compose up --abort-on-container-exit --exit-code-from query
```

查询服务应输出带 `ready` 列的结果，值为 `1`，并以 0 退出。`--abort-on-container-exit` 会在查询完成后停止这一组服务，适合本篇的一次性验证；长期运行的应用应使用 `up -d`。

查看状态与日志：

```bash
docker compose ps -a
docker compose logs --tail 30 query
```

正常退出的短任务不需要一直 Running，更不需要添加无限循环维持状态。

## .env 不会自动成为容器环境

| 配置位置 | 谁读取 | 影响什么 |
| --- | --- | --- |
| `.env` 或 `--env-file` | Compose CLI | `${DB_NAME}` 等配置插值 |
| 服务的 `environment` | 容器运行环境 | 明确传给进程的变量 |
| 服务的 `env_file` | Compose 注入服务环境 | 批量设置容器环境变量 |
| `secrets` | 文件挂载与应用读取 | 让授权服务从指定文件读取密钥 |

本例 `.env` 的 `DB_NAME` 通过 `environment: POSTGRES_DB: ${DB_NAME}` 才被映射进数据库容器。仅在 `.env` 写一个键，不会让所有服务自动获得它。

`${NAME:?message}` 在缺失或空值时让配置检查失败。Shell 环境可能覆盖插值来源，调试时可以用 `docker compose config --environment` 查看，但不要把含敏感值的配置输出发到公开日志。

## 为什么出现双美元符号

Compose 会先处理 `$` 变量。`$${POSTGRES_USER}` 中的 `$$` 把美元符号保留到容器里，再由容器的 shell 展开 `POSTGRES_USER`。

客户端命令中的 `$$(cat ...)` 同理：它应当在客户端容器里读取 secret 文件，而不是在 Compose 插值阶段求值。YAML 使用单引号并不会自动关闭 Compose 插值，因此这里仍然需要 `$$`。

## 健康检查能保证到哪一步

短形式 `depends_on: [db]` 只表达启动依赖，不保证数据库已经能够接收请求。`condition: service_healthy` 才会等待依赖的健康检查通过。

`pg_isready` 检查服务是否接受连接，不代表业务账号权限、表结构和迁移已经全部正确。本例后续的 `SELECT 1` 才实际验证客户端连接。

数据库以后故障时，Compose 不会持续替应用重连；unhealthy 也不会直接触发普通容器重启策略。应用仍需要连接超时、重试或连接池恢复机制。详见[启动顺序](https://docs.docker.com/compose/how-tos/startup-order/)。

## 用另一份配置覆盖本地设置

若只在本机调试时发布数据库端口，可以另存 `compose.debug.yaml`：

```yaml
services:
  db:
    ports:
      - "127.0.0.1:15432:5432"
```

启动与查看时保持相同文件顺序：

```bash
docker compose -f compose.yaml -f compose.debug.yaml config
docker compose -f compose.yaml -f compose.debug.yaml up -d db
```

合并并不总是简单覆盖，部分列表会追加或按字段合并；相对路径通常以第一份配置文件为基准。先看 `config` 的最终结果，再发布。

练习完成用 `docker compose down` 停止并删除容器，卷默认保留。注意 PostgreSQL 官方镜像的初始化变量主要在空数据目录首次初始化时生效，换 secret 文件不会自动修改已有数据库密码。相关说明见[变量插值](https://docs.docker.com/compose/how-tos/environment-variables/variable-interpolation/)、[运行时 secret](https://docs.docker.com/compose/how-tos/use-secrets/)和[配置合并](https://docs.docker.com/compose/how-tos/multiple-compose-files/merge/)。
