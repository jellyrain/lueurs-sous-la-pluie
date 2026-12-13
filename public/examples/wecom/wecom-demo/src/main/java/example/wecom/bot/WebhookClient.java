package example.wecom.bot;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

public final class WebhookClient {
    private final RestClient http;
    private final String key;
    public WebhookClient(RestClient http, String key) {
        if (key == null || key.isBlank()) throw new IllegalArgumentException("请设置 WECOM_BOT_KEY");
        this.http = http;
        this.key = key;
    }

    public void text(String text) { sendText("text", text, 2048); }
    public void markdown(String text) { sendText("markdown", text, 4096); }
    private void sendText(String type, String text, int maximum) {
        if (text == null || text.isBlank() || text.getBytes(StandardCharsets.UTF_8).length > maximum) {
            throw new IllegalArgumentException("消息内容为空或超过 UTF-8 字节上限");
        }
        send(Map.of("msgtype", type, type, Map.of("content", text)));
    }

    public void file(Path file) throws IOException {
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) throw new IllegalArgumentException("文件不可读");
        long size = Files.size(file);
        if (size <= 5 || size > 20_000_000L) throw new IllegalArgumentException("文件需大于 5 字节且不超过 20 MB");
        var headers = new HttpHeaders();
        headers.setContentDisposition(ContentDisposition.formData().name("media").filename(file.getFileName().toString()).build());
        headers.set(HttpHeaders.CONTENT_DISPOSITION, headers.getFirst(HttpHeaders.CONTENT_DISPOSITION) + "; filelength=" + size);
        headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
        headers.setContentLength(size);
        var parts = new LinkedMultiValueMap<String, Object>();
        parts.add("media", new HttpEntity<>(new FileSystemResource(file), headers));
        JsonNode body = request(() -> http.post().uri(uri -> uri.path("/cgi-bin/webhook/upload_media")
                .queryParam("key", "{key}").queryParam("type", "file").build(key))
                .contentType(MediaType.MULTIPART_FORM_DATA).body(parts).retrieve().body(JsonNode.class));
        String mediaId = body.path("media_id").asText("");
        if (mediaId.isBlank()) throw new IllegalStateException("上传未返回 media_id");
        send(Map.of("msgtype", "file", "file", Map.of("media_id", mediaId)));
    }

    private void send(Map<String, Object> body) {
        request(() -> http.post().uri(uri -> uri.path("/cgi-bin/webhook/send").queryParam("key", "{key}").build(key))
                .contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class));
    }

    private static JsonNode request(java.util.function.Supplier<JsonNode> call) {
        try {
            JsonNode body = call.get();
            if (body == null || !body.isObject() || body.path("errcode").asInt(-1) != 0) {
                throw new IllegalStateException("群消息接口拒绝请求，errcode=" + (body == null ? -1 : body.path("errcode").asInt(-1)));
            }
            return body;
        } catch (RestClientException exception) {
            throw new IllegalStateException("群消息 HTTP 请求失败，未自动重试；请核对发送结果");
        }
    }
}
