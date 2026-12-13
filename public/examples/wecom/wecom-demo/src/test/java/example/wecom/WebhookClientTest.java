package example.wecom;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import example.wecom.bot.WebhookClient;
import java.nio.file.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class WebhookClientTest {
    @TempDir Path directory;
    private MockRestServiceServer server;
    private WebhookClient bot;
    @BeforeEach void setup() {
        var builder = RestClient.builder().baseUrl("https://qyapi.weixin.qq.com");
        server = MockRestServiceServer.bindTo(builder).build();
        bot = new WebhookClient(builder.build(), "bot-key-test-only");
    }
    @Test void sendsMarkdownWithWebhookKeyAndWithoutApplicationFields() {
        server.expect(requestTo("https://qyapi.weixin.qq.com/cgi-bin/webhook/send?key=bot-key-test-only"))
                .andExpect(content().json("{\"msgtype\":\"markdown\",\"markdown\":{\"content\":\"## 日报\"}}", true))
                .andRespond(withSuccess("{\"errcode\":0}", MediaType.APPLICATION_JSON));
        bot.markdown("## 日报"); server.verify();
    }
    @Test void uploadsForThisWebhookThenSendsFile() throws Exception {
        Path file = directory.resolve("report.pdf"); Files.writeString(file, "%PDF-1.4 demo bytes");
        server.expect(requestTo("https://qyapi.weixin.qq.com/cgi-bin/webhook/upload_media?key=bot-key-test-only&type=file"))
                .andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
                .andRespond(withSuccess("{\"errcode\":0,\"media_id\":\"bot-media\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("https://qyapi.weixin.qq.com/cgi-bin/webhook/send?key=bot-key-test-only"))
                .andExpect(content().json("{\"msgtype\":\"file\",\"file\":{\"media_id\":\"bot-media\"}}", true))
                .andRespond(withSuccess("{\"errcode\":0}", MediaType.APPLICATION_JSON));
        bot.file(file); server.verify();
    }
    @Test void reportsRateLimitWithoutRetryingOrExposingKey() {
        server.expect(queryParam("key", "bot-key-test-only"))
                .andRespond(withSuccess("{\"errcode\":45009,\"errmsg\":\"test\"}", MediaType.APPLICATION_JSON));
        assertThatThrownBy(() -> bot.text("日报")).hasMessageContaining("45009").hasMessageNotContaining("bot-key-test-only");
        server.verify();
    }
    @Test void rejectsOversizedUtf8PayloadBeforeNetwork() {
        assertThatThrownBy(() -> bot.markdown("汉".repeat(1366))).isInstanceOf(IllegalArgumentException.class);
        server.verify();
    }
}
