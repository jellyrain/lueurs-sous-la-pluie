package example.wecom;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

public final class WeComClient {
    private final RestClient http;
    private final WeComProperties properties;
    private final Clock clock;
    private String cachedToken;
    private Instant refreshAt = Instant.MIN;

    public WeComClient(RestClient http, WeComProperties properties, Clock clock) {
        this.http = http;
        this.properties = properties;
        this.clock = clock;
    }

    private synchronized String accessToken() {
        Instant started = clock.instant();
        if (cachedToken != null && started.isBefore(refreshAt)) {
            return cachedToken;
        }
        JsonNode body = request(() -> http.get().uri(uri -> uri.path("/cgi-bin/gettoken")
                .queryParam("corpid", "{corpId}").queryParam("corpsecret", "{secret}")
                .build(properties.corpId(), properties.secret())).retrieve().body(JsonNode.class));
        checkApiError(body);
        String token = requiredText(body, "access_token");
        long ttl = body.path("expires_in").asLong(0);
        if (ttl <= 0) {
            throw new IllegalStateException("凭证响应缺少有效的 expires_in");
        }
        cachedToken = token;
        refreshAt = started.plusSeconds(ttl - Math.min(60, ttl / 10));
        return token;
    }

    private synchronized void invalidateIfSame(String rejectedToken) {
        if (rejectedToken.equals(cachedToken)) {
            cachedToken = null;
            refreshAt = Instant.MIN;
        }
    }

    private JsonNode authenticated(Function<String, JsonNode> operation) {
        for (int attempt = 0; attempt < 2; attempt++) {
            String token = accessToken();
            JsonNode body = request(() -> operation.apply(token));
            int code = body.path("errcode").asInt(0);
            if ((code == 40014 || code == 42001) && attempt == 0) {
                invalidateIfSame(token);
                continue;
            }
            checkApiError(body);
            return body;
        }
        throw new IllegalStateException("凭证刷新后调用仍未成功");
    }

    public JsonNode application() {
        JsonNode body = authenticated(token -> http.get().uri(uri -> uri.path("/cgi-bin/agent/get")
                .queryParam("access_token", "{token}").queryParam("agentid", properties.agentId())
                .build(token)).retrieve().body(JsonNode.class));
        requireSuccessCode(body);
        requiredText(body, "name");
        return body;
    }

    public JsonNode send(Map<String, Object> message) {
        JsonNode body = authenticated(token -> http.post().uri(uri -> uri.path("/cgi-bin/message/send")
                .queryParam("access_token", "{token}").build(token))
                .contentType(MediaType.APPLICATION_JSON).body(message).retrieve().body(JsonNode.class));
        requireSuccessCode(body);
        return body;
    }

    public JsonNode identity(String code) {
        return get("/cgi-bin/auth/getuserinfo", Map.of("code", code));
    }

    public JsonNode corpTicket() {
        return get("/cgi-bin/get_jsapi_ticket", Map.of());
    }

    public JsonNode departments(long root) {
        return get("/cgi-bin/department/list", Map.of("id", Long.toString(root)));
    }

    public JsonNode members(long department) {
        return get("/cgi-bin/user/simplelist", Map.of("department_id", Long.toString(department)));
    }

    private JsonNode get(String path, Map<String, String> parameters) {
        JsonNode body = authenticated(token -> http.get().uri(uri -> {
            uri.path(path).queryParam("access_token", "{token}");
            var values = new java.util.ArrayList<Object>();
            values.add(token);
            for (var entry : parameters.entrySet()) {
                uri.queryParam(entry.getKey(), "{" + entry.getKey() + "}");
                values.add(entry.getValue());
            }
            return uri.build(values.toArray());
        }).retrieve().body(JsonNode.class));
        requireSuccessCode(body);
        return body;
    }

    public String upload(Path file, String type) throws IOException {
        boolean image = "image".equals(type);
        if (!image && !"file".equals(type)) {
            throw new IllegalArgumentException("示例仅上传 file 或 image");
        }
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) {
            throw new IllegalArgumentException("上传路径必须是可读的普通文件");
        }
        long size = Files.size(file);
        long limit = image ? 2_000_000L : 20_000_000L;
        if (size <= 5 || size > limit) {
            throw new IllegalArgumentException("文件需大于 5 字节且不超过 " + limit + " 字节");
        }
        String filename = file.getFileName().toString();
        String lower = filename.toLowerCase(Locale.ROOT);
        if (image && !(lower.endsWith(".png") || lower.endsWith(".jpg") || lower.endsWith(".jpeg"))) {
            throw new IllegalArgumentException("图片示例仅接受 PNG 或 JPEG，内容也必须是真实图片");
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.formData().name("media").filename(filename).build());
        headers.set(HttpHeaders.CONTENT_DISPOSITION,
                headers.getFirst(HttpHeaders.CONTENT_DISPOSITION) + "; filelength=" + size);
        headers.setContentLength(size);
        headers.setContentType(image
                ? (lower.endsWith(".png") ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG)
                : MediaType.APPLICATION_OCTET_STREAM);
        var parts = new LinkedMultiValueMap<String, Object>();
        parts.add("media", new HttpEntity<>(new FileSystemResource(file), headers));
        JsonNode body = authenticated(token -> http.post().uri(uri -> uri.path("/cgi-bin/media/upload")
                .queryParam("access_token", "{token}").queryParam("type", type).build(token))
                .contentType(MediaType.MULTIPART_FORM_DATA).body(parts).retrieve().body(JsonNode.class));
        return requiredText(body, "media_id");
    }

    private static JsonNode request(Supplier<JsonNode> operation) {
        try {
            JsonNode body = operation.get();
            if (body == null || !body.isObject()) {
                throw new IllegalStateException("企业微信响应必须是 JSON 对象");
            }
            return body;
        } catch (RestClientException exception) {
            // RestClient 异常可能包含带凭证的 URL，不保留其 message 或 cause。
            throw new IllegalStateException("企业微信 HTTP 请求失败，请检查网络、超时和 HTTP 状态");
        }
    }

    private static void checkApiError(JsonNode body) {
        if (body.has("errcode") && body.path("errcode").asInt(-1) != 0) {
            // 不原样输出 errmsg；部分平台错误信息可能携带请求上下文。
            throw new IllegalStateException("企业微信业务错误，errcode=" + body.path("errcode").asInt(-1));
        }
    }

    private static void requireSuccessCode(JsonNode body) {
        if (!body.has("errcode") || body.path("errcode").asInt(-1) != 0) {
            throw new IllegalStateException("企业微信响应缺少成功状态");
        }
    }

    private static String requiredText(JsonNode body, String name) {
        JsonNode value = body.path(name);
        if (!value.isTextual() || value.textValue().isBlank()) {
            throw new IllegalStateException("企业微信响应缺少 " + name);
        }
        return value.textValue();
    }
}
