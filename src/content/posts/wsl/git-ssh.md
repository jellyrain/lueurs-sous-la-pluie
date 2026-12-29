---
title: WSL：配置 Git、SSH 与开发工具
image: ./images/git-ssh-cover.webp
published: 2026-12-29
description: 在 Ubuntu 检查工具来源，建立仓库、提交脚本，用独立 SSH 密钥验证 GitHub 连接。
tags: [WSL, Git, SSH, Ubuntu]
category: WSL
slug: wsl/git-ssh
series: WSL 安装、开发与维护
seriesOrder: 12
showLicense: false
---

Windows 里已经登录过 GitHub，进入 Ubuntu 后，Git 仍然要求填写姓名和邮箱。提交成功后再连接远程仓库，又可能看到 `Permission denied (publickey)`。这两个问题要分开处理，前一个关乎提交记录，后一个关乎远程认证。

[按问题查阅 WSL 系列](../../../wsl/)

## 确认正在调用的工具

以下操作都在 **Ubuntu Bash** 中进行。安装 Linux 版 Git、OpenSSH 客户端与基本编译工具，查看 Shell 会先找到哪个程序。

```bash
sudo apt update
sudo apt install git openssh-client build-essential
type -a git ssh cc make
git --version
ssh -V
```

系统软件包安装的程序通常位于 `/usr/bin`。如果首项是别名、函数或 `/mnt/c` 下的程序，先检查 Shell 启动文件和 PATH。仅在 Windows 安装 Git，不能保证 Linux 程序使用相同的配置、SSH 客户端或密钥。

在 Linux 主目录下建立一份新的练习仓库。以下步骤在同一个终端连续执行。

```bash
mkdir -p ~/projects
repo=$(mktemp -d "$HOME/projects/wsl-git.XXXXXX")
cd "$repo" && git init -b main
git config --local user.name "Lin"
git config --local user.email "lin@example.com"
git config --show-origin --get user.email
```

最后一条应指向 `.git/config`。使用自己的真实项目时，把示例值换成希望出现在提交记录里的姓名和邮箱。`--local` 只影响这个仓库，`--global` 通常写入当前 Linux 用户的配置。写入邮箱无法代替远程登录。

## 编译一个程序并提交构建脚本

在仓库根目录创建以下文件。用 `.gitattributes` 明确脚本采用 LF 行尾，让其他人从 Windows 检出时也有一致的规则。

```bash frame="code"
cat > hello.c <<'C'
#include <stdio.h>

int main(void) {
    puts("built in WSL");
    return 0;
}
C

cat > build.sh <<'SH'
#!/bin/sh
set -eu
cc -Wall -Wextra -o hello hello.c
./hello
SH

printf '*.sh text eol=lf\n' > .gitattributes
printf '/hello\n' > .gitignore
chmod u+x build.sh
./build.sh
```

预期看到 `built in WSL`。程序产物留在本地，提交源码和构建规则。

```bash
git add hello.c build.sh .gitattributes .gitignore
git ls-files --stage build.sh
git ls-files --eol build.sh
git commit -m "build: compile the greeting"
git log -1 --format='%an <%ae> %s'
git status --short
```

脚本的索引模式应为 `100755`，行尾检查应包含 `i/lf` 和 `w/lf`。提交摘要中会出现设定的身份，最后的短状态应为空。如果模式为 `100644`，先确认仓库位于 Linux 文件系统，再检查 `git config --get core.filemode`。跨平台规则可查 [Git 属性文档](https://git-scm.com/docs/gitattributes)。

## 为 Ubuntu 单独配置一把 SSH 密钥

只需要本地提交时，到这里就已经可以工作。以下以连接自己的 GitHub 账户为例。先检查现有密钥的文件名，保留已在使用的密钥。私钥保存在 Linux 主目录，不要提交到仓库，也不要贴到网页或聊天里。

```bash
mkdir -p ~/.ssh
chmod 700 ~/.ssh
ls -la ~/.ssh
```

若已存在 `id_ed25519_wsl` 或同名的 `.pub` 文件，先确认它们的用途。可以复用自己的现有密钥，或另选一组全新文件名并同步修改后面的命令。只有确认名字空闲后才生成新密钥，按提示设置保护口令。

```bash
ssh-keygen -t ed25519 -C "lin-wsl" -f ~/.ssh/id_ed25519_wsl
ssh-keygen -lf ~/.ssh/id_ed25519_wsl.pub
cat ~/.ssh/id_ed25519_wsl.pub
```

最后一条输出以 `ssh-ed25519` 开头的一整行公钥。进入 GitHub 的 Settings → SSH and GPG keys → New SSH key，选择认证用途，粘贴**带 .pub 后缀的公钥**。添加步骤见 [GitHub 的公钥设置说明](https://docs.github.com/en/authentication/connecting-to-github-with-ssh/adding-a-new-ssh-key-to-your-github-account)。

## 先确认连到谁，再确认用了哪把钥匙

用 `-i` 显式选择自定义文件名，`IdentitiesOnly` 让客户端按指定身份尝试连接。

```bash
ssh -T -o IdentitiesOnly=yes -i ~/.ssh/id_ed25519_wsl git@github.com
```

首次连接时终端给出的指纹属于**远端主机**。按算法与 [GitHub 官方主机指纹](https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/githubs-ssh-key-fingerprints)逐项核对，匹配后再接受。不要拿自己的公钥指纹去比较。若已有主机指纹突然变化，先停止连接并核实原因。

成功时 GitHub 会显示账户名并说明不提供交互式 Shell。这个测试即使认证成功也会以状态码 1 结束，判断方法见[官方连接测试](https://docs.github.com/en/authentication/connecting-to-github-with-ssh/testing-your-ssh-connection)。

想让后续 Git 操作继续使用同一把密钥，可以在 `~/.ssh/config` 中添加独立别名。若已配置通用的 `Host *`，把具体条目放在它前面。

```text
Host github-wsl
    HostName github.com
    User git
    IdentityFile ~/.ssh/id_ed25519_wsl
    IdentitiesOnly yes
```

保存后执行 `chmod 600 ~/.ssh/config`，再用 `ssh -T github-wsl` 复测。仓库地址也要使用这个别名，例如 `git@github-wsl:OWNER/REPO.git`。把所有者和仓库名换成自己有权限读取的项目，就能在不推送任何内容的情况下检查访问。

```bash
git ls-remote git@github-wsl:OWNER/REPO.git HEAD
```

已有提交的仓库通常返回一行提交 ID 和 `HEAD`。若认证成功却读不到仓库，检查路径、账户权限和组织授权。若 `git remote -v` 显示的是 HTTPS 地址，该远程连接不会使用刚才的 SSH 别名。更多本地提交和分支操作见 [Git 系列](../../../git/)。
