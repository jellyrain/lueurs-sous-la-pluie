package example.wecom.web;

import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("demo.web")
public record WebSettings(URI publicOrigin, String memberId) {
    public WebSettings {
        if (publicOrigin == null || !"https".equalsIgnoreCase(publicOrigin.getScheme())
                || publicOrigin.getHost() == null || publicOrigin.getUserInfo() != null
                || publicOrigin.getRawQuery() != null || publicOrigin.getRawFragment() != null
                || !(publicOrigin.getRawPath().isEmpty() || "/".equals(publicOrigin.getRawPath()))) {
            throw new IllegalArgumentException("WECOM_PUBLIC_ORIGIN 必须是无路径、查询和凭证的 HTTPS 来源");
        }
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("请设置作为本地演示账号的 WECOM_LOGIN_USER");
        }
    }

    public URI callback() { return publicOrigin.resolve("/login/callback"); }
}
