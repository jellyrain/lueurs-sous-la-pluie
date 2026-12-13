---
title: 企业微信：查询并同步部门与成员
image: ./images/directory-sync-cover.webp
published: 2026-12-13
description: 在应用可见范围内读取部门和直属成员，合并跨部门账号，等整批读取成功后原子更新本地通讯录快照。
tags: [企业微信, Java, Spring Boot, 通讯录, 数据同步]
category: 企业微信
slug: wecom/directory-sync
series: 企业微信应用与消息推送
seriesOrder: 5
showLicense: false
---

要让业务人员选择日报接收人，系统通常需要一份部门与成员名单。只读取某个部门的一页结果，容易漏掉子部门；把每个部门返回的成员直接插入用户表，又容易把跨部门成员创建成多个账号。

这篇使用 **Java 17+、Spring Boot 3.5.16**，在自建应用可见范围内生成本地 JSON 快照：从指定部门开始，读取范围内的部门与直属成员，按 `userid` 合并成员，整批成功后再替换旧快照。

## 先确定凭证与同步范围

示例沿用[应用接入教程](../application/)的自建应用凭证。管理员需要授予所选部门及必要子部门的查看权限；命令明确传入一个范围根部门 ID，不默认尝试读取整个企业。

| 条件 | 对同步的影响 |
| --- | --- |
| 应用可见范围 | 决定能读取哪些部门、成员及字段 |
| 所选根部门 | 决定这次快照的业务范围 |
| 成员属于多个部门 | 同一个 `userid` 对应多条部门关系 |
| 权限或范围变化 | 旧成员可能从本次结果中消失，并不直接代表离职 |
| 中途接口失败 | 本次抓取不完整，不能据此覆盖完整快照 |

这里使用自建应用读取接口，不能直接换成“通讯录同步”功能的 Secret。后者的一些接口受新增 IP 和接口调整影响，需要按对应文档选择成员 ID、部门 ID 等接口。限制可核对[获取部门成员](https://s.apifox.cn/apidoc/docs-site/406014/api-10061204)与[获取部门列表](https://s.apifox.cn/apidoc/docs-site/406014/api-10061216)文档副本。

## 部门树与成员关系分开保存

用下面的组织关系举例：

```text
2 测试组
└── 3 报表组

shared 同时属于 2 和 3
reader 属于 3
```

结果应该是两个部门、两位成员。`shared` 的部门关系为 `[2, 3]`，不能因为在两个列表里出现，就生成两个不同的业务用户。

平台部门 ID 负责标识部门，`userid` 负责标识成员。名称用于显示，部门改名或成员同名都不应改变本地关联键。多企业业务还要把企业 ID 纳入关联范围。

## 按部门读取直属成员

本例先调用部门列表接口取得指定根及其可见子部门，再逐个读取直属成员：

```http
GET /cgi-bin/department/list?access_token=ACCESS_TOKEN&id=ROOT_ID
GET /cgi-bin/user/simplelist?access_token=ACCESS_TOKEN&department_id=DEPARTMENT_ID
```

当前成员接口按部门读取；要覆盖子部门，应先枚举子部门，再分别读取。不要照搬旧文章里的 `fetch_child=1`，然后假定结果已经包括所有层级。

示例用部门列表接口保持小范围实验直观。该接口的文档建议较大组织改用“获取子部门 ID 列表 + 获取单个部门详情”；替换读取方式时，后面的范围校验、合并与提交规则仍然适用。

这里的两个接口不是通用分页接口。切换到带游标的成员 ID 列表等接口时，应按该接口持续读取 `next_cursor` 至结束，不能把第一页当作全量。

## 下载并运行完整示例

下载[完整项目](/lueurs-sous-la-pluie/examples/wecom/wecom-demo.zip)，配置 `WECOM_CORP_ID`、`WECOM_AGENT_ID`、`WECOM_SECRET`，然后在项目目录执行：

```bash
mvn clean verify
java -jar target/wecom-demo-1.0.0.jar --demo.action=directory --demo.department-id=2 --demo.snapshot=./data/directory.json
```

`2` 是示例 ID，运行时换成自己有权读取的测试部门。输出类似：

```text
快照完成：2 个部门，2 位成员
```

数量取决于实际可见数据。成功后打开 `data/directory.json`，可以看到企业、范围根、抓取时间、部门清单和去重后的成员清单。一个成员的结构类似：

```json
{
  "userid": "shared",
  "name": "同事甲",
  "scopedDepartments": [2, 3]
}
```

`scopedDepartments` 只表示本次已获授权、实际读取的部门关系，不承诺成员在整个企业里的全部任职关系。

## 完整的快照实现

<!-- example:start src/main/java/example/wecom/DirectorySnapshot.java -->

```java title="DirectorySnapshot.java"
package example.wecom;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

public final class DirectorySnapshot {
    public record Department(long id, long parentId, String name) { }
    public record Member(String userid, String name, List<Long> scopedDepartments) { }
    public record Snapshot(String corpId, long scopeRoot, String capturedAt,
                           List<Department> departments, List<Member> members) { }
    private final WeComClient client;
    private final String corpId;
    private final Clock clock;

    public DirectorySnapshot(WeComClient client, String corpId, Clock clock) {
        this.client = client;
        this.corpId = corpId;
        this.clock = clock;
    }

    public Snapshot collect(long root) {
        if (root <= 0) throw new IllegalArgumentException("需要明确的可见部门 ID");
        JsonNode list = client.departments(root).path("department");
        if (!list.isArray()) throw new IllegalStateException("部门响应缺少 department 数组");
        Map<Long, Department> departments = new LinkedHashMap<>();
        for (JsonNode node : list) {
            long id = node.path("id").asLong();
            if (id <= 0 || departments.putIfAbsent(id,
                    new Department(id, node.path("parentid").asLong(), node.path("name").asText(""))) != null) {
                throw new IllegalStateException("部门响应包含无效或重复 ID");
            }
        }
        if (!departments.containsKey(root)) throw new IllegalStateException("响应未包含所选范围根部门");
        // 仅保留所选根及其后代，不因平台返回额外数据而扩大同步范围。
        var scope = new java.util.LinkedHashSet<Long>();
        scope.add(root);
        boolean changed;
        do {
            changed = false;
            for (Department department : departments.values()) {
                if (scope.contains(department.parentId()) && scope.add(department.id())) changed = true;
            }
        } while (changed);
        Map<String, String> names = new LinkedHashMap<>();
        Map<String, TreeSet<Long>> membership = new LinkedHashMap<>();
        for (long id : scope) {
            JsonNode users = client.members(id).path("userlist");
            if (!users.isArray()) throw new IllegalStateException("成员响应缺少 userlist 数组");
            for (JsonNode user : users) {
                String userid = user.path("userid").asText("");
                if (userid.isBlank()) throw new IllegalStateException("成员缺少 userid");
                names.put(userid, user.path("name").asText(""));
                membership.computeIfAbsent(userid, ignored -> new TreeSet<>()).add(id);
            }
        }
        var members = new ArrayList<Member>();
        membership.forEach((id, ids) -> members.add(new Member(id, names.get(id), List.copyOf(ids))));
        return new Snapshot(corpId, root, clock.instant().toString(),
                scope.stream().map(departments::get).toList(), List.copyOf(members));
    }

    public Snapshot save(long root, Path output) throws IOException {
        Snapshot result = collect(root); // 所有远端读取成功，才开始替换本地快照。
        Path absolute = output.toAbsolutePath();
        Files.createDirectories(absolute.getParent());
        Path temporary = Files.createTempFile(absolute.getParent(), ".directory-", ".json");
        try {
            Files.write(temporary, new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsBytes(result));
            try (var channel = java.nio.channels.FileChannel.open(temporary, java.nio.file.StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            Files.move(temporary, absolute, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temporary);
        }
        return result;
    }
}
```

<!-- example:end -->

实现按顺序做了以下工作：

1. 检查指定根部门存在，拒绝缺失、无效或重复的部门 ID。
2. 从根部门构造后代集合，即使响应额外含有无关部门，也不扩大业务同步范围。
3. 对每个范围内部门调用直属成员接口，按 `userid` 合并，并记录当前部门关系。
4. 任一请求失败或缺少预期数组，就终止收集。
5. 全部读取完成后写临时文件，再在同目录原子替换最终快照。

原子替换用于避免读者看见半个 JSON；它不是平台与本地之间的跨系统事务。示例要求文件系统支持同目录原子移动，不支持时应报告失败，而不是悄悄降级为边写边覆盖。生产也可以把最终提交放在数据库事务中。

## 本地数据更新按什么规则进行

如果要把快照导入业务表，可以用以下方式解释变化：

| 比较结果 | 可采取的动作 |
| --- | --- |
| 新增 userid | 在同一企业下建立成员关联，再按业务流程授予权限 |
| 相同 userid、名称变化 | 更新显示字段，保留本地账号身份 |
| 相同 userid、部门关系变化 | 更新范围内的成员与部门关联 |
| 旧 userid 本次未出现 | 标记为“本次范围未见”，先核对权限和范围变化 |
| 接口失败或抓取不完整 | 保留旧快照，不执行缺失成员处理 |

把“本次没看到”直接转换成删除本地账号，可能在管理员缩小可见范围时误删正常用户。是否停用账号，应依据明确的账号状态、授权范围和业务规则判断。

较大的企业还应记录同步任务 ID、范围、开始结束时间、部门与成员数量及失败位置。用任务锁避免多个定时任务同时替换同一个文件；单次快照程序没有实现跨进程调度协调。

## 字段缺失与权限失败怎样处理

新应用不应假定成员详情总会返回手机、邮箱或头像等信息。这些字段可能需要对应权限及成员授权，基础名单同步只使用必要的 ID、名称和范围内部门关系。授权规则可对照[成员信息与敏感字段说明](https://vip.kingdee.com/article/680485919694117632)。

| 现象 | 检查点 |
| --- | --- |
| 只出现父部门成员 | 是否逐个读取了子部门，而不是依赖旧递归参数 |
| 同一个人出现多次 | 是否以 `userid` 合并，部门关系是否独立保存 |
| 查询成功但缺少选定根 | 所选范围、应用权限或返回结构是否符合预期；本例会终止 |
| 同步人数突然降低 | 对比可见范围、任务范围、错误记录和上一次成功数量 |
| 更新时报文件错误 | 目录权限、文件系统原子移动能力和是否有其他进程占用 |

下载项目的模拟测试覆盖范围过滤、跨部门成员合并、根部门缺失，以及中途失败后旧快照仍完整保留。真实接口的可见范围、字段返回和组织规模，需要在自己的测试企业里验证。
