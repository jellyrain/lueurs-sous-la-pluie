package example.wecom.web;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("web")
public class LoginController {
    private final OAuthLogin login;
    public LoginController(OAuthLogin login) { this.login = login; }

    @GetMapping("/login/start")
    ResponseEntity<Void> start(HttpServletRequest request) {
        return ResponseEntity.status(302).location(login.start(request.getSession()))
                .cacheControl(CacheControl.noStore()).build();
    }

    @GetMapping("/login/callback")
    ResponseEntity<Void> callback(HttpServletRequest request, @RequestParam String state, @RequestParam String code) {
        login.finish(request, state, code);
        return ResponseEntity.status(303).location(URI.create("/sdk-demo.html"))
                .cacheControl(CacheControl.noStore()).build();
    }

    @GetMapping("/api/me")
    ResponseEntity<OAuthLogin.MemberSession> me(HttpServletRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(OAuthLogin.requireMember(request));
    }

    @GetMapping("/healthz")
    String health() { return "ok"; }
}
