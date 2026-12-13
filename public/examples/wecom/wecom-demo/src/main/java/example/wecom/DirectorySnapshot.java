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
