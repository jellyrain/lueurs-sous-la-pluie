package example.wecom.bot;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
@Profile("bot & !web")
public class BotConfiguration {
    @Bean
    ApplicationRunner bot(Environment env) {
        return args -> {
            var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
            factory.setReadTimeout(Duration.ofSeconds(30));
            var client = new WebhookClient(RestClient.builder().baseUrl("https://qyapi.weixin.qq.com")
                    .requestFactory(factory).build(), env.getProperty("demo.bot.key", ""));
            switch (env.getProperty("demo.action", "bot-text")) {
                case "bot-text" -> client.text(env.getProperty("demo.text", "测试环境：日报已生成。"));
                case "bot-markdown" -> client.markdown("## 日报已生成\n请查收本群的文件消息。");
                case "bot-file" -> client.file(Path.of(env.getProperty("demo.file", "./samples/report.xlsx")));
                default -> throw new IllegalArgumentException("bot 模式可选 bot-text、bot-markdown、bot-file");
            }
            System.out.println("群消息接口已接受请求；不代表群成员已读。");
        };
    }
}
