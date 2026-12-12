package example.wecom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class WeComClientTest {
    private MockRestServiceServer server;
    private WeComClient client;
    private Notifications notifications;
    private MutableClock clock;
    @TempDir Path directory;

    @BeforeEach
    void setup() {
        var builder = RestClient.builder().baseUrl("https://qyapi.weixin.qq.com");
        server = MockRestServiceServer.bindTo(builder).build();
        clock = new MutableClock();
        client = new WeComClient(builder.build(), new WeComProperties("demo-corp", "demo-secret", 1000002), clock);
        notifications = new Notifications(client, 1000002);
    }

    @Test
    void cachesTokenAcrossCalls() {
        token("token-a");
        application("token-a", 2);
        assertThat(client.application().path("name").asText()).isEqualTo("业务通知");
        client.application();
        server.verify();
    }

    @Test
    void refreshesBeforeExpiresIn() {
        token("token-a");
        application("token-a", 1);
        token("token-b");
        application("token-b", 1);
        client.application();
        clock.now = clock.now.plusSeconds(7141);
        client.application();
        server.verify();
    }

    @Test
    void refreshesEarlyRejectedTokenOnce() {
        token("token-a");
        server.expect(queryParam("access_token", "token-a"))
                .andRespond(withSuccess("{\"errcode\":42001}", MediaType.APPLICATION_JSON));
        token("token-b");
        application("token-b", 1);
        assertThat(client.application().path("name").asText()).isEqualTo("业务通知");
        server.verify();
    }

    @Test
    void stopsAfterSecondTokenRejection() {
        token("token-a");
        server.expect(queryParam("access_token", "token-a"))
                .andRespond(withSuccess("{\"errcode\":40014}", MediaType.APPLICATION_JSON));
        token("token-b");
        server.expect(queryParam("access_token", "token-b"))
                .andRespond(withSuccess("{\"errcode\":40014}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(client::application).hasMessageContaining("errcode=40014");
        server.verify();
    }

    @Test
    void uploadsBinaryFileThenUsesMediaId() throws IOException {
        byte[] bytes = "%PDF-1.4\nfixture-binary-\u0000\u0001\n".getBytes(StandardCharsets.ISO_8859_1);
        Path file = directory.resolve("日报.pdf");
        Files.write(file, bytes);
        token("token-a");
        server.expect(requestTo("https://qyapi.weixin.qq.com/cgi-bin/media/upload?access_token=token-a&type=file"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(request -> {
                    assertThat(request.getHeaders().getContentType().getParameter("boundary")).isNotBlank();
                    String body = new String(((MockClientHttpRequest) request).getBodyAsBytes(), StandardCharsets.UTF_8);
                    assertThat(body).contains("name=\"media\"", "filename=\"日报.pdf\"", "filelength=" + bytes.length);
                    assertThat(body).contains("Content-Type: application/octet-stream");
                    String binary = new String(((MockClientHttpRequest) request).getBodyAsBytes(), StandardCharsets.ISO_8859_1);
                    assertThat(binary).contains(new String(bytes, StandardCharsets.ISO_8859_1));
                }).andRespond(withSuccess("{\"type\":\"file\",\"media_id\":\"media-file\",\"created_at\":\"1797033600\"}", MediaType.APPLICATION_JSON));
        sendExpectation("{\"touser\":\"reader\",\"agentid\":1000002,\"msgtype\":\"file\",\"file\":{\"media_id\":\"media-file\"},\"enable_duplicate_check\":1,\"duplicate_check_interval\":1800}",
                "{\"errcode\":0,\"msgid\":\"msg-file\"}");
        assertThat(notifications.file("reader", file).path("msgid").asText()).isEqualTo("msg-file");
        server.verify();
    }

    @Test
    void usesImageTypeForImageMessage() throws IOException {
        Path image = directory.resolve("chart.png");
        Files.write(image, new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10});
        token("token-a");
        server.expect(queryParam("type", "image"))
                .andRespond(withSuccess("{\"media_id\":\"media-image\"}", MediaType.APPLICATION_JSON));
        sendExpectation("{\"touser\":\"reader\",\"agentid\":1000002,\"msgtype\":\"image\",\"image\":{\"media_id\":\"media-image\"},\"enable_duplicate_check\":1,\"duplicate_check_interval\":1800}", "{\"errcode\":0}");
        notifications.image("reader", image);
        server.verify();
    }

    @Test
    void sendsTextAndPreservesPartialFailures() {
        token("token-a");
        sendExpectation("{\"touser\":\"reader|missing\",\"agentid\":1000002,\"msgtype\":\"text\",\"text\":{\"content\":\"日报已生成\"},\"enable_duplicate_check\":1,\"duplicate_check_interval\":1800}",
                "{\"errcode\":0,\"msgid\":\"msg-text\",\"invaliduser\":\"missing\"}");
        JsonNode result = notifications.text("reader|missing", "日报已生成");
        assertThatThrownBy(() -> WeComDemoApplication.checkRecipients(result))
                .hasMessageContaining("invaliduser=missing");
        server.verify();
    }

    @Test
    void sendsCardWithExplicitLink() {
        token("token-a");
        sendExpectation("{\"touser\":\"reader\",\"agentid\":1000002,\"msgtype\":\"textcard\",\"textcard\":{\"title\":\"日报\",\"description\":\"查看报表\",\"url\":\"https://example.com/reports/42\",\"btntxt\":\"查看报表\"},\"enable_duplicate_check\":1,\"duplicate_check_interval\":1800}", "{\"errcode\":0}");
        notifications.card("reader", "日报", "查看报表", java.net.URI.create("https://example.com/reports/42"));
        server.verify();
    }

    @Test
    void rejectsOversizedUtf8TextAndBroadRecipientsBeforeCallingApi() {
        assertThatThrownBy(() -> notifications.text("reader", "汉".repeat(683)))
                .hasMessageContaining("2048");
        assertThatThrownBy(() -> notifications.text("@all", "日报"))
                .hasMessageContaining("成员 ID");
        assertThatThrownBy(() -> notifications.text("reader||other", "日报"))
                .hasMessageContaining("成员 ID");
        token("token-a");
        sendExpectation("{\"touser\":\"reader@example\",\"agentid\":1000002,\"msgtype\":\"text\",\"text\":{\"content\":\"日报\"},\"enable_duplicate_check\":1,\"duplicate_check_interval\":1800}", "{\"errcode\":0}");
        notifications.text("reader@example", "日报");
        server.verify();
    }

    @Test
    void rejectsTinyOversizedAndWrongImageFilesBeforeNetwork() throws IOException {
        Path tiny = directory.resolve("tiny.pdf");
        Files.write(tiny, new byte[5]);
        assertThatThrownBy(() -> notifications.file("reader", tiny)).hasMessageContaining("大于 5");
        Path large = directory.resolve("large.pdf");
        try (var stream = new java.io.RandomAccessFile(large.toFile(), "rw")) {
            stream.setLength(20_000_001L);
        }
        assertThatThrownBy(() -> notifications.file("reader", large)).hasMessageContaining("20000000");
        Path wrong = directory.resolve("wrong.pdf");
        Files.writeString(wrong, "not an image");
        assertThatThrownBy(() -> notifications.image("reader", wrong)).hasMessageContaining("PNG 或 JPEG");
        server.verify();
    }

    @Test
    void networkFailureDoesNotRetryOrExposeCredentials() {
        token("token-a");
        server.expect(queryParam("access_token", "token-a"))
                .andRespond(withException(new IOException("https://example.com?access_token=token-a")));
        assertThatThrownBy(() -> notifications.text("reader", "日报"))
                .hasMessageContaining("HTTP 请求失败").hasMessageNotContaining("token-a").hasNoCause();
        server.verify();
    }

    @Test
    void httpFailureDoesNotRetry() {
        token("token-a");
        server.expect(queryParam("access_token", "token-a")).andRespond(withServerError());
        assertThatThrownBy(() -> notifications.text("reader", "日报")).hasMessageContaining("HTTP 请求失败");
        server.verify();
    }

    @Test
    void uploadFailureDoesNotSendMessage() throws IOException {
        Path file = directory.resolve("report.pdf");
        Files.writeString(file, "demo report");
        token("token-a");
        server.expect(queryParam("type", "file"))
                .andRespond(withSuccess("{\"errcode\":40005}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> notifications.file("reader", file)).hasMessageContaining("errcode=40005");
        server.verify();
    }

    @Test
    void missingSuccessFieldsAreNotAccepted() {
        server.expect(queryParam("corpid", "demo-corp"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(client::application).hasMessageContaining("access_token");
        server.verify();
    }

    @Test
    void propertiesDoNotPrintSecret() {
        assertThat(new WeComProperties("demo-corp", "demo-secret", 1000002).toString())
                .doesNotContain("demo-secret").contains("REDACTED");
    }

    private void token(String value) {
        server.expect(requestTo("https://qyapi.weixin.qq.com/cgi-bin/gettoken?corpid=demo-corp&corpsecret=demo-secret"))
                .andRespond(withSuccess("{\"errcode\":0,\"access_token\":\"" + value + "\",\"expires_in\":7200}", MediaType.APPLICATION_JSON));
    }

    private void application(String token, int count) {
        server.expect(times(count), queryParam("access_token", token))
                .andExpect(queryParam("agentid", "1000002"))
                .andRespond(withSuccess("{\"errcode\":0,\"agentid\":1000002,\"name\":\"业务通知\"}", MediaType.APPLICATION_JSON));
    }

    private void sendExpectation(String json, String response) {
        server.expect(requestTo("https://qyapi.weixin.qq.com/cgi-bin/message/send?access_token=token-a"))
                .andExpect(method(HttpMethod.POST)).andExpect(content().json(json))
                .andRespond(withSuccess(response, MediaType.APPLICATION_JSON));
    }

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-12T00:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }
}
