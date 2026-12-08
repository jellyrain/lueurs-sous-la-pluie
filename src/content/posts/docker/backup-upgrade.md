---
title: Docker：备份数据并完成版本升级
image: ./images/backup-upgrade-cover.webp
published: 2026-12-08
description: 用 PostgreSQL 逻辑备份和独立恢复演练检查数据，再固定应用版本进行升级与回滚，区分镜像回退和数据库恢复。
tags: [Docker, PostgreSQL, 备份]
category: Docker
slug: docker/backup-upgrade
series: Docker 从入门到部署
seriesOrder: 14
showLicense: false
---

新镜像部署失败，可以切回旧镜像；数据库已经被新版本修改，却不一定能靠旧镜像恢复。升级之前，要分别准备应用版本和数据恢复路径。

[按问题查阅本系列](../../../docker/)

本文沿用一个独立的 Compose 项目：应用服务叫 `app`，PostgreSQL 17 服务叫 `db`，数据库和用户均为 `notes`，表为 `notes(id, body)`。完整配置与源码见[Java 部署实战](../java-web/)，也可以把命令中的名字替换为自己的项目。命令使用 Bash。

## 先区分要保存的对象

| 对象 | 保存方法 | 能恢复什么 |
| --- | --- | --- |
| 应用镜像 | 版本标签与完整摘要，存于仓库 | 应用程序与镜像内文件 |
| Compose 与运行配置 | 受版本管理的配置及部署记录 | 端口、卷、网络和环境约定 |
| 凭据 | 独立秘密管理与受控备份 | 账号访问，不应混进普通源码仓库 |
| 数据库 | 数据库支持的一致性备份 | 数据与备份范围内的数据库对象 |
| 上传附件等文件 | 停写后的文件备份或一致性快照 | 应用文件数据 |

`docker image save` 不保存数据卷，`docker commit` 也不会把挂载卷里的数据库变成可靠备份。数据库运行时直接打包其数据目录，可能得到不一致文件；应使用数据库支持的逻辑或物理备份方法。

## 为 PostgreSQL 生成逻辑备份

确认数据库与表可查询：

```bash
docker compose exec -T db psql -U notes -d notes -v ON_ERROR_STOP=1 -c 'SELECT count(*) FROM notes;'
```

在宿主保存自定义格式归档：

```bash
mkdir -p backups
backup_file="backups/notes-$(date +%Y%m%d-%H%M%S).dump"
if docker compose exec -T db pg_dump -U notes -d notes -Fc > "$backup_file"; then
  test -s "$backup_file"
  printf 'saved: %s\n' "$backup_file"
else
  printf 'backup failed; keep the previous valid backup\n' >&2
  exit 1
fi
```

`-T` 禁用伪终端，避免把二进制归档经过终端处理。Bash 的 `>` 在宿主写文件；不要直接把这条二进制重定向搬到具有不同输出编码行为的旧版 PowerShell。

`pg_dump` 为单个数据库生成一致性逻辑备份，但不包含整个实例的角色等全部全局对象。账号、权限和多个数据库的完整恢复要另行规划。详见 [pg_dump](https://www.postgresql.org/docs/17/app-pgdump.html)。

## 在独立数据库验证恢复

文件非空只能说明写出了字节。恢复前先读取归档目录：

```bash
docker compose exec -T db pg_restore --list < "$backup_file"
```

创建一个**新的临时数据库**，避免覆盖正在使用的数据：

```bash
restore_db="notes_restore_$(date +%Y%m%d_%H%M%S)"
docker compose exec -T db createdb -U notes "$restore_db"
docker compose exec -T db pg_restore -U notes -d "$restore_db" --exit-on-error --no-owner --no-privileges < "$backup_file"
docker compose exec -T db psql -U notes -d "$restore_db" -v ON_ERROR_STOP=1 -c 'SELECT id, body FROM notes ORDER BY id LIMIT 10;'
```

确认行数和关键数据符合预期。这里为了使用同一个本地演示角色，恢复时省略原所有者与权限；生产恢复应按目标角色设计决定是否保留这些信息。

演练成功并保存记录后，可以删除本次新建的临时库：

```bash
docker compose exec -T db dropdb -U notes "$restore_db"
```

只对自己刚创建并确认的临时库执行删除。正式备份应有受控权限、校验、保留周期以及不同故障域的副本，不能只放在同一台宿主磁盘。

## 发布前记录旧版本

在 Java 示例目录记录当前运行镜像：

```bash
docker compose images
docker inspect "$(docker compose ps -q app)" --format 'image={{.Config.Image}} id={{.Image}}'
curl --fail http://127.0.0.1:8080/ready
```

真实发布还应记录仓库摘要和对应源码提交。保留旧镜像及旧配置，先完成备份恢复演练和结构兼容性检查，再更新应用。

## 用新标签替换应用容器

Java 示例使用 `APP_VERSION` 选择镜像标签和显示版本。修改源码后，在项目目录构建并更新：

```bash
APP_VERSION=1.1 docker compose build app
APP_VERSION=1.1 docker compose up -d --no-deps app
docker compose logs --tail 50 app
curl --fail http://127.0.0.1:8080/
curl --fail http://127.0.0.1:8080/ready
curl --fail http://127.0.0.1:8080/notes
```

应用主页应显示 `notes-web 1.1`，数据库数据仍在。`--no-deps` 避免本次更新应用时顺带启动依赖，但前提是数据库已运行且可用。单实例重建期间可能有短暂停机，不能把 Compose 的这一步称为零停机滚动发布。

确认新版本后，把 `.env` 的 `APP_VERSION` 同步为 `1.1`，防止下次普通 `up` 又使用旧值。

部署使用远程镜像时，应在部署配置中去掉 `build`，先用同一版本变量执行 `docker compose pull app`，再执行 `up`。不要在目标机重新构建一个内容不同但名称相同的发布版本。

## 回滚应用前先看数据兼容性

如果 1.1 没有做破坏性数据变更，且旧版 `notes-web:1.0` 仍在本机，可执行：

```bash
APP_VERSION=1.0 docker compose up -d --no-deps --no-build --pull never app
curl --fail http://127.0.0.1:8080/notes
```

同时把 `.env` 改回 `1.0`。若旧镜像不在本机，应从可信仓库按已记录版本或摘要拉取，不能临时从当前源码重建来冒充旧版本。

应用回滚不会撤销数据库迁移。先采用兼容的新旧结构、分阶段切换，再删除旧字段，可以减少回退难度。确需恢复数据时，还要处理备份之后的新写入，避免把用户已经提交的内容无声丢弃。

PostgreSQL **大版本升级**是另一项工作，不能只改 `postgres:17` 为另一个主版本并挂回旧数据目录。需要依据目标版本规划逻辑迁移或 `pg_upgrade`，并验证镜像数据目录约定。恢复工具语义见 [pg_restore](https://www.postgresql.org/docs/17/app-pgrestore.html)。
