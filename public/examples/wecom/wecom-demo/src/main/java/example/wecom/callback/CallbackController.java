package example.wecom.callback;

import example.wecom.WeComProperties;
import jakarta.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@Profile("web & callback")
public class CallbackController {
    private final CallbackCrypto crypto;
    private final CallbackInbox inbox;
    private final WeComProperties properties;
    public CallbackController(CallbackCrypto crypto, CallbackInbox inbox, WeComProperties properties) {
        this.crypto = crypto;
        this.inbox = inbox;
        this.properties = properties;
    }

    @GetMapping(value = "/wecom/callback", produces = MediaType.TEXT_PLAIN_VALUE)
    String verify(@RequestParam String msg_signature, @RequestParam String timestamp,
                  @RequestParam String nonce, @RequestParam String echostr) {
        try { return crypto.verifyAndDecrypt(echostr, msg_signature, timestamp, nonce); }
        catch (IllegalArgumentException exception) { throw rejected(); }
    }

    @PostMapping(value = "/wecom/callback", produces = MediaType.TEXT_PLAIN_VALUE)
    String receive(HttpServletRequest request, @RequestParam String msg_signature,
                   @RequestParam String timestamp, @RequestParam String nonce) throws IOException {
        byte[] bytes = request.getInputStream().readNBytes(1_048_577);
        if (bytes.length > 1_048_576) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        String plain;
        String key;
        try {
            var envelope = SafeXml.parse(new String(bytes, StandardCharsets.UTF_8));
            plain = crypto.verifyAndDecrypt(SafeXml.field(envelope, "Encrypt"), msg_signature, timestamp, nonce);
            var message = SafeXml.parse(plain);
            if (!properties.corpId().equals(SafeXml.field(message, "ToUserName"))
                    || !Long.toString(properties.agentId()).equals(SafeXml.field(message, "AgentID"))) throw rejected();
            String id = SafeXml.field(message, "MsgId");
            String identity = id.isBlank() ? "event:" + plain : "message:" + id;
            key = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(
                    (properties.corpId() + ":" + properties.agentId() + ":" + identity).getBytes(StandardCharsets.UTF_8)));
        } catch (IllegalArgumentException exception) { throw rejected(); }
        catch (java.security.NoSuchAlgorithmException exception) { throw new IllegalStateException("缺少 SHA-256"); }
        try { inbox.accept(key, plain); }
        catch (java.sql.SQLException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "回调暂未保存，请稍后重试");
        }
        return "success";
    }

    private static ResponseStatusException rejected() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, "回调校验失败");
    }
}
