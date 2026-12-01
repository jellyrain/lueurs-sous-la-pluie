---
title: "Linux：区分监听端口、防火墙与访问控制"
image: "./images/firewall-cover.webp"
published: 2026-12-01
description: "把监听地址、防火墙规则和文件访问策略分开检查，按工具调整必要规则。"
tags: ["Linux"]
category: "Linux"
slug: "linux/firewall"
series: "Linux 网络、服务与软件"
seriesOrder: 5
showLicense: false
sourceLink: "https://jellyrain.github.io/learn/Linux%26Shell/Linux/Linux%E7%BD%91%E7%BB%9C%E9%85%8D%E7%BD%AE%E5%92%8C%E7%B3%BB%E7%BB%9F%E9%85%8D%E7%BD%AE/"
---

服务端口访问失败时，“打开端口”不是一个独立动作。程序监听、主机防火墙、上游网络和应用权限分别负责不同层面，必须先确认请求停在哪一层。

## 先确认监听是否存在

安装了 iproute2 的 Linux 环境中：

```bash
ss -lntp 'sport = :8000'
```

没有监听记录时，先检查程序状态与日志。有监听时，再核对是否只绑定在 `127.0.0.1`，以及客户端访问的 IP、端口和协议是否一致。TCP 与 UDP 的规则也不能互相替代。

## 识别实际防火墙管理工具

主机可能直接使用 nftables，也可能由 firewalld、UFW 或其他工具管理规则；有的环境还存在云安全组、容器转发或上游设备。先识别规则的拥有者，不能认为所有 Linux 都运行 firewalld，也不应在不理解管理关系时同时用多套工具改同一组规则。

以下示例只适用于已安装并运行 **firewalld**、且当前账户有相应管理权限的环境。

```bash
sudo firewall-cmd --state
sudo firewall-cmd --get-active-zones
sudo firewall-cmd --get-default-zone
```

zone 可以按接口或来源划分流量。默认 zone 不一定就是目标接口正在使用的 zone，要根据实际活动 zone 选择操作对象。

## 先观察，再添加运行时规则

假定已确认练习接口使用 `public` zone，服务确实需要接受 TCP 8000 端口的外部连接。先查询现状；下面的添加与撤销练习仅用于确认该端口项原本不存在的情况。若查询已经返回 yes，应保留原有规则，不把它当成本次新增项删除：

```bash
sudo firewall-cmd --zone=public --list-all
sudo firewall-cmd --zone=public --query-port=8000/tcp
sudo firewall-cmd --zone=public --add-port=8000/tcp
```

不带 `--permanent` 的常规修改作用于运行时。`--list-ports` 只列显式端口项，服务规则等也可能放行流量；不能把该列表当作最终所有允许连接的完整计算结果。

测试完成后，撤销本次临时规则：

```bash
sudo firewall-cmd --zone=public --remove-port=8000/tcp
```

这不会替你关闭程序监听，也不会修改应用认证。限制来源地址、选择服务定义或使用 rich rule 等更细策略，应按真实访问需求另行配置。

## 永久配置与运行时配置分别维护

确认需要持久保留规则后，可以在两个配置中分别添加。先分别查询两层原状态；以下练习假定永久和运行时配置都没有该端口项，已有项不纳入练习的撤销范围：

```bash
sudo firewall-cmd --permanent --zone=public --add-port=8000/tcp
sudo firewall-cmd --zone=public --add-port=8000/tcp
sudo firewall-cmd --permanent --zone=public --query-port=8000/tcp
sudo firewall-cmd --zone=public --query-port=8000/tcp
```

两次查询分别核对永久和当前配置。也可以在审核永久配置后 `--reload`，但它会按永久配置重建运行时，可能丢失尚未保存的临时修改。`--runtime-to-permanent` 则会保存整个当前运行时配置，不是只保存上一条添加命令。

结束永久练习时，只撤销本次在对应层新增、并已记录原状态的规则，保留原有项。不要通过停止并禁用防火墙来代替对单项规则的验证。

## 文件权限、强制访问控制和网络规则各自检查

| 现象或机制 | 重点查看 |
| --- | --- |
| 程序未启动 | 服务状态、启动错误、配置文件 |
| 只监听回环地址 | 应用绑定地址 |
| 请求在主机或上游被过滤 | 实际防火墙及上游策略 |
| 服务读不到文件 | 进程身份、目录权限、ACL、挂载状态 |
| 权限位看似允许仍被拒绝 | 启用的 SELinux、AppArmor 或服务隔离策略及日志 |

SELinux、AppArmor 等是访问控制机制，不能用 `chmod 777` 绕过其策略。应识别具体拒绝原因，按组件的策略规则处理，而不是把永久关闭防护写成所有机器的通用修复步骤。

参考：[firewalld 运行时与永久配置](https://firewalld.org/documentation/configuration/runtime-versus-permanent.html)、[firewall-cmd](https://firewalld.org/documentation/man-pages/firewall-cmd)、[SELinux](https://man7.org/linux/man-pages/man8/selinux.8.html)、[AppArmor 内核文档](https://docs.kernel.org/admin-guide/LSM/apparmor.html)。
