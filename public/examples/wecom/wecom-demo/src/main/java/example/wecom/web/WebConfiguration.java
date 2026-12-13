package example.wecom.web;

import example.wecom.WeComClient;
import example.wecom.WeComProperties;
import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration(proxyBeanMethods = false)
@Profile("web")
@EnableConfigurationProperties(WebSettings.class)
public class WebConfiguration {
    @Bean
    OAuthLogin oauthLogin(WeComClient client, WeComProperties properties, WebSettings settings) {
        return new OAuthLogin(client, properties, settings, Clock.systemUTC());
    }

    @Bean
    JsSdkSignatures jsSdkSignatures(WeComClient client, WebSettings settings) {
        return new JsSdkSignatures(client, settings, Clock.systemUTC());
    }
}
