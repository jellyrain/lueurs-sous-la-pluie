package example.wecom.web;

import example.wecom.WeComProperties;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("web")
public class JsSdkController {
    private final JsSdkSignatures signatures;
    private final WeComProperties properties;
    public JsSdkController(JsSdkSignatures signatures, WeComProperties properties) {
        this.signatures = signatures;
        this.properties = properties;
    }

    @GetMapping("/api/jssdk/config")
    ResponseEntity<Map<String, Object>> config(HttpServletRequest request) {
        OAuthLogin.requireMember(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(Map.of("corpId", properties.corpId(), "agentId", properties.agentId()));
    }

    @GetMapping("/api/jssdk/signature")
    ResponseEntity<JsSdkSignatures.Signature> sign(HttpServletRequest request, @RequestParam String url) {
        OAuthLogin.requireMember(request);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(signatures.sign(url));
    }
}
