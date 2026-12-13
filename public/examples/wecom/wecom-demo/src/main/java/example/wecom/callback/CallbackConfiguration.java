package example.wecom.callback;

import example.wecom.WeComProperties;
import java.sql.SQLException;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Profile("web & callback")
@EnableConfigurationProperties(CallbackSettings.class)
public class CallbackConfiguration {
    @Bean
    CallbackCrypto callbackCrypto(CallbackSettings settings, WeComProperties properties) {
        return new CallbackCrypto(settings.token(), settings.aesKey(), properties.corpId(), Clock.systemUTC());
    }

    @Bean
    CallbackInbox callbackInbox(CallbackSettings settings) throws SQLException {
        return new CallbackInbox(settings.jdbcUrl());
    }
}
