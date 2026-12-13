package example.wecom.web;

import example.wecom.WeComClient;
import example.wecom.WeComProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

public final class OAuthLogin {
    public record MemberSession(String corpId, String userid) { }
    private record Pending(String state, Instant createdAt) { }
    private static final String PENDING = OAuthLogin.class.getName() + ".pending";
    private static final String MEMBER = OAuthLogin.class.getName() + ".member";
    private final WeComClient client;
    private final WeComProperties properties;
    private final WebSettings settings;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    public OAuthLogin(WeComClient client, WeComProperties properties, WebSettings settings, Clock clock) {
        this.client = client;
        this.properties = properties;
        this.settings = settings;
        this.clock = clock;
    }

    public URI start(HttpSession session) {
        byte[] bytes = new byte[24];
        random.nextBytes(bytes);
        String state = HexFormat.of().formatHex(bytes);
        session.setAttribute(PENDING, new Pending(state, clock.instant()));
        return UriComponentsBuilder.fromUriString("https://open.weixin.qq.com/connect/oauth2/authorize")
                .queryParam("appid", "{corpId}").queryParam("redirect_uri", "{callback}")
                .queryParam("response_type", "code").queryParam("scope", "snsapi_base")
                .queryParam("state", state).queryParam("agentid", properties.agentId())
                .fragment("wechat_redirect").encode().buildAndExpand(properties.corpId(), settings.callback()).toUri();
    }

    public MemberSession finish(HttpServletRequest request, String state, String code) {
        HttpSession session = request.getSession(false);
        if (session == null || state == null || code == null || code.isBlank() || code.length() > 512) {
            throw rejected();
        }
        Pending pending;
        synchronized (session) {
            pending = (Pending) session.getAttribute(PENDING);
            session.removeAttribute(PENDING); // 消费一次，即便后续换票失败也需重新授权。
        }
        if (pending == null || clock.instant().isAfter(pending.createdAt().plusSeconds(300))
                || clock.instant().isBefore(pending.createdAt())
                || !MessageDigest.isEqual(pending.state().getBytes(StandardCharsets.US_ASCII),
                                         state.getBytes(StandardCharsets.US_ASCII))) throw rejected();
        String userid = client.identity(code).path("userid").asText("");
        // 明确映射到一个本地演示账号；企业身份验证成功并不自动拥有业务权限。
        if (!settings.memberId().equalsIgnoreCase(userid)) throw rejected();
        var member = new MemberSession(properties.corpId(), userid);
        request.changeSessionId();
        session.setAttribute(MEMBER, member);
        return member;
    }

    public static MemberSession requireMember(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute(MEMBER) instanceof MemberSession member)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "请先从企业微信完成登录");
        }
        return member;
    }

    private static ResponseStatusException rejected() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "登录校验失败，请重新发起授权");
    }
}
