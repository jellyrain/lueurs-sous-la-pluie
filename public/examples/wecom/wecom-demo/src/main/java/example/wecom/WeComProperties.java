package example.wecom;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("wecom")
public record WeComProperties(String corpId, String secret, long agentId) {
    public WeComProperties {
        if (corpId == null || corpId.isBlank() || secret == null || secret.isBlank()
                || agentId <= 0) {
            throw new IllegalArgumentException("请设置 WECOM_CORP_ID、WECOM_SECRET 和 WECOM_AGENT_ID");
        }
    }

    @Override
    public String toString() {
        return "WeComProperties[credentials=REDACTED, agentId=" + agentId + "]";
    }
}
