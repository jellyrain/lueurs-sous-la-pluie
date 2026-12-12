package example.wecom;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Notifications {
    private final WeComClient client;
    private final long agentId;

    public Notifications(WeComClient client, long agentId) {
        this.client = client;
        this.agentId = agentId;
    }

    public JsonNode text(String users, String content) {
        checkBytes(content, 2048, "文本内容");
        return client.send(message(users, "text", Map.of("content", content)));
    }

    public JsonNode card(String users, String title, String description, URI url) {
        checkBytes(title, 128, "卡片标题");
        checkBytes(description, 512, "卡片描述");
        checkBytes(url.toString(), 2048, "卡片链接");
        if (!"https".equalsIgnoreCase(url.getScheme()) || url.getHost() == null
                || url.getUserInfo() != null) {
            throw new IllegalArgumentException("示例卡片链接需为不含凭证的绝对 HTTPS URL");
        }
        return client.send(message(users, "textcard", Map.of(
                "title", title, "description", description, "url", url.toString(), "btntxt", "查看报表")));
    }

    public JsonNode file(String users, Path file) throws IOException {
        checkUsers(users);
        String mediaId = client.upload(file, "file");
        return client.send(message(users, "file", Map.of("media_id", mediaId)));
    }

    public JsonNode image(String users, Path image) throws IOException {
        checkUsers(users);
        String mediaId = client.upload(image, "image");
        return client.send(message(users, "image", Map.of("media_id", mediaId)));
    }

    private Map<String, Object> message(String users, String type, Object content) {
        checkUsers(users);
        var message = new LinkedHashMap<String, Object>();
        message.put("touser", users);
        message.put("agentid", agentId);
        message.put("msgtype", type);
        message.put(type, content);
        message.put("enable_duplicate_check", 1);
        message.put("duplicate_check_interval", 1800);
        return message;
    }

    private static void checkUsers(String users) {
        if (users == null || users.isBlank()) {
            throw new IllegalArgumentException("请设置 WECOM_TO_USER");
        }
        String[] ids = users.split("\\|", -1);
        if (ids.length > 1000) {
            throw new IllegalArgumentException("单次最多指定 1000 个成员 ID");
        }
        for (String id : ids) {
            if (id.isBlank() || "@all".equalsIgnoreCase(id) || id.chars().anyMatch(Character::isWhitespace)) {
                throw new IllegalArgumentException("请使用明确的成员 ID，用 | 分隔；示例不接受 @all");
            }
        }
    }

    private static void checkBytes(String value, int limit, String name) {
        if (value == null || value.isBlank() || value.getBytes(StandardCharsets.UTF_8).length > limit) {
            throw new IllegalArgumentException(name + "不能为空，且 UTF-8 长度不能超过 " + limit + " 字节");
        }
    }
}
