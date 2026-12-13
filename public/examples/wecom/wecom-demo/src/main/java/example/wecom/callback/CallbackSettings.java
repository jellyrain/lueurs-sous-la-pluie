package example.wecom.callback;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("demo.callback")
public record CallbackSettings(String token, String aesKey, String jdbcUrl) {
    @Override public String toString() { return "CallbackSettings[credentials=REDACTED]"; }
}
