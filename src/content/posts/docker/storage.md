---
title: Docker：用数据卷和目录挂载保存数据
image: ./images/storage-cover.webp
published: 2026-12-08
description: 通过删除并重建容器验证数据持久化，比较命名卷与绑定挂载，处理只读配置、目录遮蔽和文件权限。
tags: [Docker, 数据持久化]
category: Docker
slug: docker/storage
series: Docker 从入门到部署
seriesOrder: 5
showLicense: false
---

应用在容器里写入了一份笔记，停止后再启动还在；换成新容器，笔记却消失了。原因是数据写进了旧容器的可写层。想让数据跟随应用跨版本保留，需要把它放到容器生命周期之外。

[按问题查阅本系列](../../../docker/)

本文用几个临时容器验证这一点。前提是本机 Linux 容器引擎可用，命令使用 Bash。

## 先选数据卷还是目录挂载

| 方式 | 数据由谁定位 | 适用场景 |
| --- | --- | --- |
| 容器可写层 | 当前容器 | 临时文件，删除容器即可丢弃的数据 |
| 命名卷 Volume | Docker 管理的卷名 | 数据库文件、上传附件等持久数据 |
| 绑定挂载 Bind mount | 宿主机明确的目录或文件 | 本地源码、网站文件、配置文件 |
| tmpfs | 内存中的临时挂载 | 不需要持久化的临时运行数据 |

“Docker 管理”不表示有自动备份。磁盘损坏、误删卷、应用写坏数据都可能影响命名卷，仍需要独立备份。

## 创建卷，用两个容器读写同一份文件

```bash
docker volume create notes-data
docker run --rm --mount type=volume,src=notes-data,dst=/data alpine:3.22 sh -c 'printf "first note\n" > /data/notes.txt'
docker run --rm --mount type=volume,src=notes-data,dst=/data,readonly alpine:3.22 cat /data/notes.txt
```

第二个容器输出：

```text
first note
```

两个容器都带 `--rm`，运行结束后已经删除，但 `notes-data` 仍在。数据保存在卷中，新容器只要挂到同一个卷名就能继续读取。

查看卷信息：

```bash
docker volume inspect notes-data
```

在 Desktop 或远程 context 下，卷所在位置属于引擎环境，不一定是你正在操作的电脑上的普通目录。日常使用通过 Docker 挂载访问，不要直接编辑引擎内部的数据目录。

## 把宿主目录挂成网站内容

创建一个独立实验目录：

```bash
mkdir -p docker-storage/site
cd docker-storage
printf '<h1>Notes site</h1>\n' > site/index.html
docker run -d --name storage-web -p 127.0.0.1:8080:80 --mount "type=bind,src=$(pwd)/site,dst=/usr/share/nginx/html,readonly" nginx:1.28-alpine
curl http://127.0.0.1:8080
```

结果应包含 `<h1>Notes site</h1>`。修改宿主文件后再次请求，容器会读取修改后的内容，不需要重建镜像。

`src` 使用宿主绝对路径，`dst` 是容器中的路径。`readonly` 让容器不能通过这个挂载写回宿主，适合只读配置和静态文件。宿主上的编辑器仍然可以修改该目录。

`--mount type=bind` 在来源目录不存在时通常报错；这有助于发现拼写错误。`-v` 的部分用法会自动创建宿主目录，文件路径写错时可能因此变成一个目录。

## 挂载会遮住镜像中的原文件

把空的宿主目录挂到 `/usr/share/nginx/html` 后，镜像原有欢迎页被挂载遮住，通常会看到找不到页面或目录访问错误。原文件没有从镜像删除，只是在该容器的这个路径上不可见。

命名卷还存在首次填充行为：空卷挂到镜像中已有文件的目录时，Docker 默认可能把目录中的文件复制进卷。不要依靠这个机制做应用升级或数据库迁移；应用初始化和迁移应有明确步骤。

## 普通用户写不了卷时检查什么

Linux 容器看到的是数字 UID/GID。宿主上的用户名和容器内同名用户，不一定拥有相同的数字身份。

先查看实际身份与目录权限：

```bash
docker run --rm --mount type=volume,src=notes-data,dst=/data alpine:3.22 sh -c 'id; ls -ldn /data; ls -ln /data'
```

如果应用准备以 UID/GID `10001:10001` 运行，可以在确认这是本例专用卷后初始化归属：

```bash
docker run --rm --mount type=volume,src=notes-data,dst=/data alpine:3.22 chown -R 10001:10001 /data
docker run --rm --user 10001:10001 --mount type=volume,src=notes-data,dst=/data alpine:3.22 sh -c 'printf "second note\n" >> /data/notes.txt'
```

不要直接把数据目录改成所有人可写来绕过问题。绑定挂载还要检查宿主 ACL、Desktop 文件共享设置，以及 SELinux 等访问控制。

## 清理时区分容器和数据

```bash
docker stop storage-web
docker rm storage-web
```

上面的命令保留 `notes-data` 和宿主 `site` 目录。只有确认本例数据不再需要，才执行：

```bash
docker volume rm notes-data
```

Compose 的普通 `down` 与 `down -v` 对卷的处理也不同，不能把后者当作日常重启命令。数据库备份要考虑一致性，见[备份与升级](../backup-upgrade/)。挂载语义可查阅[数据卷](https://docs.docker.com/engine/storage/volumes/)与[绑定挂载](https://docs.docker.com/engine/storage/bind-mounts/)。
