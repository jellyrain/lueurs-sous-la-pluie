package example.wecom;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import example.wecom.web.*;
import java.net.URI;
import java.time.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

class WebFeaturesTest {
    private MockRestServiceServer server;
    private WeComClient client;
    private OAuthLogin login;
    private MutableClock clock;
    private final WebSettings settings = new WebSettings(URI.create("https://reports.example.com"), "reader");

    @BeforeEach void setup() {
        var builder = RestClient.builder().baseUrl("https://qyapi.weixin.qq.com");
        server = MockRestServiceServer.bindTo(builder).build();
        clock = new MutableClock();
        client = new WeComClient(builder.build(), new WeComProperties("demo-corp", "demo-secret", 1000002), clock);
        login = new OAuthLogin(client, new WeComProperties("demo-corp", "demo-secret", 1000002), settings, clock);
    }

    @Test void bindsOneTimeStateAndRotatesSessionAfterMemberMapping() {
        var session = new MockHttpSession();
        URI authorization = login.start(session);
        var query = UriComponentsBuilder.fromUri(authorization).build().getQueryParams();
        assertThat(authorization.getHost()).isEqualTo("open.weixin.qq.com");
        assertThat(query.getFirst("scope")).isEqualTo("snsapi_base");
        assertThat(query.getFirst("agentid")).isEqualTo("1000002");
        assertThat(java.net.URLDecoder.decode(query.getFirst("redirect_uri"), java.nio.charset.StandardCharsets.UTF_8))
                .isEqualTo("https://reports.example.com/login/callback");
        token(); identity("{\"errcode\":0,\"userid\":\"reader\"}");
        var request = new MockHttpServletRequest(); request.setSession(session);
        String oldId = session.getId();
        var member = login.finish(request, query.getFirst("state"), "one-time-code");
        assertThat(member.userid()).isEqualTo("reader");
        assertThat(request.getSession().getId()).isNotEqualTo(oldId);
        assertThat(OAuthLogin.requireMember(request)).isEqualTo(member);
        assertThatThrownBy(() -> login.finish(request, query.getFirst("state"), "one-time-code"))
                .hasMessageContaining("403");
        server.verify();
    }

    @Test void rejectsWrongStateAndExpiredStateBeforeExchangingCode() {
        var request = new MockHttpServletRequest();
        var session = new MockHttpSession(); request.setSession(session);
        login.start(session);
        assertThatThrownBy(() -> login.finish(request, "wrong-state", "one-time-code")).hasMessageContaining("403");
        String state = state(login.start(session));
        clock.now = clock.now.plusSeconds(301);
        assertThatThrownBy(() -> login.finish(request, state, "one-time-code")).hasMessageContaining("403");
        server.verify();
    }

    @Test void rejectsNonMemberAndUnmappedMember() {
        var request = new MockHttpServletRequest(); request.setSession(new MockHttpSession());
        String state = state(login.start(request.getSession()));
        token(); identity("{\"errcode\":0,\"openid\":\"visitor\"}");
        identity("{\"errcode\":0,\"userid\":\"another-member\"}");
        assertThatThrownBy(() -> login.finish(request, state, "one-time-code")).hasMessageContaining("403");
        String otherState = state(login.start(request.getSession()));
        assertThatThrownBy(() -> login.finish(request, otherState, "one-time-code")).hasMessageContaining("403");
        assertThatThrownBy(() -> OAuthLogin.requireMember(request)).hasMessageContaining("401");
        server.verify();
    }

    @Test void protectsIdentityAndSigningEndpointsWithoutSession() throws Exception {
        var signatures = new JsSdkSignatures(client, settings, clock);
        var mvc = MockMvcBuilders.standaloneSetup(new LoginController(login),
                new JsSdkController(signatures, new WeComProperties("demo-corp", "demo-secret", 1000002))).build();
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/jssdk/config")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/jssdk/signature").param("url", "https://reports.example.com/sdk-demo.html"))
                .andExpect(status().isUnauthorized());
        server.verify();
    }

    @Test void cachesTicketAndKeepsQueryWhileRemovingFragment() {
        token();
        server.expect(requestTo("https://qyapi.weixin.qq.com/cgi-bin/get_jsapi_ticket?access_token=token-demo"))
                .andRespond(withSuccess("{\"errcode\":0,\"ticket\":\"ticket-demo\",\"expires_in\":7200}", MediaType.APPLICATION_JSON));
        var signatures = new JsSdkSignatures(client, settings, clock);
        var one = signatures.sign("https://reports.example.com/sdk-demo.html?report=42#details");
        assertThat(one.signature()).isEqualTo(JsSdkSignatures.calculate("ticket-demo", one.nonceStr(), one.timestamp(),
                "https://reports.example.com/sdk-demo.html?report=42").signature());
        signatures.sign("https://reports.example.com/sdk-demo.html");
        server.verify();
    }

    @Test void matchesIndependentNodeSignatureVector() {
        assertThat(JsSdkSignatures.calculate("ticket-demo", "nonce-demo", 1797120000L,
                "https://reports.example.com/sdk-demo.html?report=42").signature())
                .isEqualTo("ef939af76a7290e71f5db9a76ca1685e3bab41d7");
    }

    @Test void rejectsOtherOriginsPortsCredentialsAndPathsBeforeFetchingTicket() {
        var signatures = new JsSdkSignatures(client, settings, clock);
        for (String url : new String[]{"https://attacker.example/sdk-demo.html", "https://reports.example.com:444/sdk-demo.html",
                "http://reports.example.com/sdk-demo.html", "https://name:password@reports.example.com/sdk-demo.html",
                "https://reports.example.com/admin"}) {
            assertThatThrownBy(() -> signatures.sign(url)).isInstanceOf(IllegalArgumentException.class);
        }
        server.verify();
    }

    private void token() {
        server.expect(queryParam("corpsecret", "demo-secret"))
                .andRespond(withSuccess("{\"errcode\":0,\"access_token\":\"token-demo\",\"expires_in\":7200}", MediaType.APPLICATION_JSON));
    }
    private void identity(String response) {
        server.expect(requestTo("https://qyapi.weixin.qq.com/cgi-bin/auth/getuserinfo?access_token=token-demo&code=one-time-code"))
                .andRespond(withSuccess(response, MediaType.APPLICATION_JSON));
    }
    private static String state(URI uri) { return UriComponentsBuilder.fromUri(uri).build().getQueryParams().getFirst("state"); }
    private static final class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }
}
