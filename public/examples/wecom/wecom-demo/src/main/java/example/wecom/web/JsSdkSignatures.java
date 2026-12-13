package example.wecom.web;

import example.wecom.WeComClient;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

public final class JsSdkSignatures {
    public record Signature(long timestamp, String nonceStr, String signature) { }
    private final WeComClient client;
    private final WebSettings settings;
    private final Clock clock;
    private String ticket;
    private Instant refreshAt = Instant.MIN;

    public JsSdkSignatures(WeComClient client, WebSettings settings, Clock clock) {
        this.client = client;
        this.settings = settings;
        this.clock = clock;
    }

    public Signature sign(String submittedUrl) {
        if (submittedUrl == null || submittedUrl.length() > 4096) throw new IllegalArgumentException("页面 URL 无效");
        String url = submittedUrl.split("#", 2)[0];
        URI target = URI.create(url);
        URI origin = settings.publicOrigin();
        if (!"https".equalsIgnoreCase(target.getScheme()) || target.getHost() == null
                || !target.getHost().equalsIgnoreCase(origin.getHost()) || port(target) != port(origin)
                || target.getUserInfo() != null || !"/sdk-demo.html".equals(target.getRawPath())) {
            throw new IllegalArgumentException("只为本站 /sdk-demo.html 签名");
        }
        String nonce = UUID.randomUUID().toString().replace("-", "");
        return calculate(getTicket(), nonce, clock.instant().getEpochSecond(), url);
    }

    private synchronized String getTicket() {
        Instant started = clock.instant();
        if (ticket != null && started.isBefore(refreshAt)) return ticket;
        var body = client.corpTicket();
        String fresh = body.path("ticket").asText("");
        long ttl = body.path("expires_in").asLong(0);
        if (fresh.isBlank() || ttl <= 0) throw new IllegalStateException("jsapi_ticket 响应无效");
        ticket = fresh;
        refreshAt = started.plusSeconds(ttl - Math.min(60, ttl / 10));
        return ticket;
    }

    public static Signature calculate(String ticket, String nonce, long timestamp, String url) {
        String canonical = "jsapi_ticket=" + ticket + "&noncestr=" + nonce
                + "&timestamp=" + timestamp + "&url=" + url;
        try {
            byte[] hash = MessageDigest.getInstance("SHA-1").digest(canonical.getBytes(StandardCharsets.UTF_8));
            return new Signature(timestamp, nonce, HexFormat.of().formatHex(hash));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("运行环境缺少 SHA-1");
        }
    }

    private static int port(URI uri) { return uri.getPort() == -1 ? 443 : uri.getPort(); }
}
