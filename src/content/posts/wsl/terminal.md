---
title: WSL：设置 Windows Terminal 与默认用户
image: ./images/terminal-cover.webp
published: 2026-12-29
description: 分别设置终端配置文件、起始目录和 Linux 登录账户，处理启动后落在 C 盘或进入 root 的情况。
tags: [WSL, Windows, Ubuntu]
category: WSL
slug: wsl/terminal
series: WSL 安装、开发与维护
seriesOrder: 5
showLicense: false
---

希望每次打开 Windows Terminal 就看到 `lin` 用户的 `/home/lin`，实际却进了 PowerShell，或者已经进了 Ubuntu，目录还在 `/mnt/c/Users/Lin`。这里有三个独立选择，分别由终端、发行版和启动目录控制。

[按问题查阅 WSL 系列](../../../wsl/)

## 先查清楚账户和目录

在 **PowerShell** 明确指定要打开的发行版。下面的命令让 Bash 查自己的账户信息，避开起始目录对结果的干扰。

```powershell
wsl.exe -l -v
wsl.exe -d Ubuntu-24.04 --exec whoami
wsl.exe -d Ubuntu-24.04 --exec getent passwd lin
```

最后一行要求 Ubuntu 查询名为 `lin` 的账户。如果你创建了其他用户名，换成自己的名字。示例结果如下。

```text
lin:x:1000:1000:Lin:/home/lin:/bin/bash
```

倒数第二项是该用户的主目录，最后一项是登录 Shell。记下实际值。若没有返回记录，先确认发行版选对了，再检查用户名。把不存在的名字设成默认用户会导致后续登录失败。

## 让新标签页进入 Ubuntu

按 `Ctrl+,` 打开 Windows Terminal 设置。

1. 在“启动”页，把“默认配置文件”改为目标 Ubuntu，保存。用新建标签页的加号验证，原有标签不会改变。
2. 在左侧“配置文件”里找到同一个 Ubuntu，进入“常规”，把“起始目录”填成 `//wsl.localhost/Ubuntu-24.04/home/lin`。
3. 再开一个新标签页，在 **Ubuntu Bash** 中执行 `whoami` 和 `pwd`。

预期依次显示下面两行。

```text
lin
/home/lin
```

若设置中没有这一项，先用 `wsl.exe -l -v` 确认注册名并完全退出、重开 Terminal。也可以在“添加新配置文件”中新建空配置，把“命令行”设为 `wsl.exe -d Ubuntu-24.04 --cd ~`。这种写法让 WSL 根据实际用户选择主目录，切换用户时更方便。不要同时给这个配置填一个指向其他用户的固定起始目录。

### 用 JSON 修改已有配置

习惯改 `settings.json` 时，在 `profiles.list` 中找到对应配置对象，合并下面的属性。保留原来的 `guid`、`source` 和其他设置，不要用这个小片段覆盖整个文件。

```json
{
  "startingDirectory": "\\\\wsl$\\Ubuntu-24.04\\home\\lin"
}
```

JSON 中的两个反斜杠解码后才是一个。若使用图形界面，直接填前面的正斜杠路径即可。两种格式见 [Windows Terminal 起始目录说明](https://learn.microsoft.com/en-us/windows/terminal/customize-settings/profile-general#starting-directory)。

## 修正导入后默认进入 root 的情况

导入的发行版可能以 `root` 登录。先在 **PowerShell** 临时指定普通账户，确认它能用。

```powershell
wsl.exe -d Ubuntu-24.04 -u lin --cd '~'
```

在 **Ubuntu Bash** 执行 `id` 和 `sudo -v`，确认账户与管理权限符合预期，再输入 `exit`。若一套新导入的 Ubuntu 只有 root，先从 PowerShell 用 `wsl.exe -d Ubuntu-24.04 -u root` 进入，在 **Ubuntu 的 root Shell** 创建自己的普通账户。已有账户就跳过创建步骤。

```bash
adduser lin
usermod -aG sudo lin
id lin
```

`sudo` 组赋予管理权限，只给自己管理的可信账户。接着在 **Ubuntu** 用 `sudoedit /etc/wsl.conf` 编辑配置。当前已经是 root 时可直接使用 `nano /etc/wsl.conf`。保留原有的 `[boot]` 等段落，在已有 `[user]` 段修改 `default`，没有才添加整段。

```ini
[user]
default=lin
```

保存文件和其他窗口的工作，退出 Ubuntu。在 **PowerShell** 停止该发行版，重新以未指定用户的方式验证。

```powershell
wsl.exe --terminate Ubuntu-24.04
wsl.exe -d Ubuntu-24.04 --cd '~' --exec whoami
wsl.exe -d Ubuntu-24.04 --cd '~' --exec pwd
```

如果两条结果已经正确，只有某个标签页仍进入 root，检查该配置的命令行是否写死了 `-u root`。若刚才拼错了账户名，显式指定 `-u root` 可以重新编辑配置。有关默认用户的读取规则，见微软的 [wsl.conf 用户设置](https://learn.microsoft.com/en-us/windows/wsl/wsl-config#user-settings)。
