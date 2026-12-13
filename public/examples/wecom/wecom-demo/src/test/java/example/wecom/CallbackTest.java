package example.wecom;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import example.wecom.callback.*;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class CallbackTest {
    @TempDir Path directory;
    private JsonNode fixtures;
    private CallbackCrypto crypto;
    private CallbackInbox inbox;
    private MockMvc mvc;
    private String jdbc;
    @BeforeEach void setup() throws Exception {
        try (var input = getClass().getResourceAsStream("/callback-fixtures.json")) {
            fixtures = new ObjectMapper().readTree(input);
        }
        crypto = new CallbackCrypto(value("token"), value("aesKey"), value("corp"),
                Clock.fixed(Instant.ofEpochSecond(Long.parseLong(value("timestamp"))), ZoneOffset.UTC));
        jdbc = "jdbc:h2:mem:inbox_" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
        inbox = new CallbackInbox(jdbc);
        mvc = MockMvcBuilders.standaloneSetup(new CallbackController(crypto, inbox,
                new WeComProperties("demo-corp", "demo-secret", 1000002))).build();
    }

    @Test void decryptsIndependentNodeFixture() {
        assertThat(decrypt("valid")).isEqualTo(value("message"));
    }

    @ParameterizedTest @ValueSource(strings = {"wrongReceiver", "badPadding", "badLength"})
    void rejectsStructurallyInvalidSignedCiphertext(String fixture) {
        assertThatThrownBy(() -> decrypt(fixture)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test void rejectsBadSignatureAndOldTimestamp() {
        var valid = fixtures.path("valid");
        assertThatThrownBy(() -> crypto.verifyAndDecrypt(valid.path("encrypted").asText(), "0".repeat(40),
                value("timestamp"), value("nonce"))).hasMessageContaining("校验失败");
        assertThatThrownBy(() -> crypto.verifyAndDecrypt(valid.path("encrypted").asText(), valid.path("signature").asText(),
                Long.toString(Long.parseLong(value("timestamp")) - 301), value("nonce"))).hasMessageContaining("校验失败");
    }

    @Test void returnsExactPlainEchoWithoutJsonWrapper() throws Exception {
        var echo = fixtures.path("echo");
        mvc.perform(get("/wecom/callback").param("msg_signature", echo.path("signature").asText())
                .param("timestamp", value("timestamp")).param("nonce", value("nonce"))
                .param("echostr", echo.path("encrypted").asText()))
                .andExpect(status().isOk()).andExpect(content().string("echo-response-demo"));
    }

    @Test void persistsBeforeAcknowledgingAndDeduplicatesRepeatedDelivery() throws Exception {
        mvc.perform(postRequest("valid")).andExpect(status().isOk()).andExpect(content().string("success"));
        mvc.perform(postRequest("valid")).andExpect(status().isOk()).andExpect(content().string("success"));
        assertThat(inbox.pendingCount()).isEqualTo(1);
    }

    @Test void doesNotAcknowledgeWhenDatabaseWriteFails() throws Exception {
        try (var connection = DriverManager.getConnection(jdbc, "sa", ""); var statement = connection.createStatement()) {
            statement.execute("DROP TABLE callback_inbox");
        }
        mvc.perform(postRequest("valid")).andExpect(status().isServiceUnavailable());
    }

    @Test void boundsRequestSizeAndRejectsDoctype() throws Exception {
        mvc.perform(post("/wecom/callback").param("msg_signature", "0".repeat(40)).param("timestamp", value("timestamp"))
                .param("nonce", value("nonce")).content(new byte[1_048_577])).andExpect(status().isPayloadTooLarge());
        assertThatThrownBy(() -> SafeXml.parse("<!DOCTYPE xml [<!ENTITY leak SYSTEM 'file:///does-not-exist'>]><xml>&leak;</xml>"))
                .hasMessageContaining("XML 无效");
        assertThatThrownBy(() -> SafeXml.field(SafeXml.parse("<xml><Encrypt>a</Encrypt><Encrypt>b</Encrypt></xml>"), "Encrypt"))
                .hasMessageContaining("重复字段");
    }

    @Test void rejectsMessageForAnotherAgent() throws Exception {
        // 同一个企业的消息也必须校验目标应用。
        var other = MockMvcBuilders.standaloneSetup(new CallbackController(crypto, inbox,
                new WeComProperties("demo-corp", "demo-secret", 999))).build();
        other.perform(postRequest("valid")).andExpect(status().isForbidden());
        assertThat(inbox.pendingCount()).isZero();
    }

    @Test void fileInboxSurvivesOpeningANewInstance() throws Exception {
        String fileUrl = "jdbc:h2:file:" + directory.resolve("persistent-inbox").toAbsolutePath().toString().replace('\\', '/');
        var original = new CallbackInbox(fileUrl);
        assertThat(original.accept("1".repeat(64), "<xml>test-only</xml>")).isTrue();
        var reopened = new CallbackInbox(fileUrl);
        assertThat(reopened.pendingCount()).isEqualTo(1);
        assertThat(reopened.accept("1".repeat(64), "<xml>test-only</xml>")).isFalse();
    }

    private String decrypt(String fixture) {
        var entry = fixtures.path(fixture);
        return crypto.verifyAndDecrypt(entry.path("encrypted").asText(), entry.path("signature").asText(), value("timestamp"), value("nonce"));
    }
    private String value(String field) { return fixtures.path(field).asText(); }
    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder postRequest(String fixture) {
        var entry = fixtures.path(fixture);
        return post("/wecom/callback").contentType(MediaType.APPLICATION_XML)
                .param("msg_signature", entry.path("signature").asText()).param("timestamp", value("timestamp"))
                .param("nonce", value("nonce")).content("<xml><Encrypt><![CDATA[" + entry.path("encrypted").asText() + "]]></Encrypt></xml>");
    }
}
