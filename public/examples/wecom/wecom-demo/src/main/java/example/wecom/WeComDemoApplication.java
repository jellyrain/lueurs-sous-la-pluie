package example.wecom;

import com.fasterxml.jackson.databind.JsonNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.context.WebServerApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@SpringBootApplication
public class WeComDemoApplication {
    public static void main(String[] args) {
        var context = SpringApplication.run(WeComDemoApplication.class, args);
        if (!(context instanceof WebServerApplicationContext)) context.close();
    }

    @Configuration(proxyBeanMethods = false)
    @Profile("!bot")
    @EnableConfigurationProperties(WeComProperties.class)
    static class ApplicationCredentials { }

    @Bean
    @Profile("!bot")
    WeComClient weComClient(WeComProperties properties) {
        var jdk = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        var factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofSeconds(30));
        RestClient http = RestClient.builder().baseUrl("https://qyapi.weixin.qq.com")
                .requestFactory(factory).build();
        return new WeComClient(http, properties, Clock.systemUTC());
    }

    @Bean
    @Profile("!bot")
    Notifications notifications(WeComClient client, WeComProperties properties) {
        return new Notifications(client, properties.agentId());
    }

    @Bean
    @Profile("!web & !bot")
    ApplicationRunner demo(WeComClient client, Notifications notifications, WeComProperties properties, Environment env) {
        return args -> {
            String action = env.getProperty("demo.action", "check");
            if ("directory".equals(action)) {
                long root = Long.parseLong(env.getRequiredProperty("demo.department-id"));
                var snapshot = new DirectorySnapshot(client, properties.corpId(), Clock.systemUTC())
                        .save(root, Path.of(env.getProperty("demo.snapshot", "./data/directory.json")));
                System.out.printf("快照完成：%d 个部门，%d 位成员%n", snapshot.departments().size(), snapshot.members().size());
                return;
            }
            if ("check".equals(action)) {
                JsonNode application = client.application();
                System.out.printf("应用可调用：%s（agentid=%d）%n",
                        application.path("name").asText(), application.path("agentid").asLong());
                return;
            }
            String users = env.getProperty("demo.to-user", "");
            JsonNode result = switch (action) {
                case "text" -> notifications.text(users, env.getProperty("demo.text", "日报已生成，请查收附件。"));
                case "card" -> notifications.card(users, "日报已生成", "请进入业务系统查看今日报表。",
                        URI.create(env.getRequiredProperty("demo.url")));
                case "file" -> notifications.file(users, Path.of(env.getRequiredProperty("demo.file")));
                case "image" -> notifications.image(users, Path.of(env.getRequiredProperty("demo.image")));
                default -> throw new IllegalArgumentException("demo.action 可选 check、text、card、file、image、directory");
            };
            System.out.println("接口已接受请求；msgid=" + result.path("msgid").asText("未返回"));
            checkRecipients(result);
        };
    }

    static void checkRecipients(JsonNode result) {
        for (String field : new String[]{"invaliduser", "invalidparty", "invalidtag", "unlicenseduser"}) {
            if (!result.path(field).asText("").isBlank()) {
                throw new IllegalStateException("存在未被接受的接收对象：" + field + "=" + result.path(field).asText());
            }
        }
    }
}
